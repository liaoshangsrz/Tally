package com.iooi.ledger.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.iooi.ledger.config.AiProperties;
import com.iooi.ledger.entity.Category;
import com.iooi.ledger.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 面板的唯一出口：一句话进来，模型自己判断要干什么（记账 / 反问 / 查哪块账 / 闲聊），
 * 再按这个判断给出回答。数字仍然由前端本地算好塞进快照，模型只负责引用。
 * 失败一律返回 null，调用方兜底，不让面板卡住。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LlmChatService {

    private final CategoryMapper categoryMapper;
    private final AiProperties props;
    private final ObjectMapper json = new ObjectMapper();

    private RestTemplate rest;

    public Map<String, Object> ask(String text, Object snapshot) {
        String q = text == null ? "" : text.trim();
        if (q.isEmpty()) {
            return null;
        }
        try {
            String snap = json.writeValueAsString(snapshot == null ? Map.of() : snapshot);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", props.getArk().getModel());
            body.put("temperature", 0.6);
            body.put("messages", List.of(
                    Map.of("role", "system", "content", buildPrompt() + "\n\n账本快照：\n" + snap),
                    Map.of("role", "user", "content", q)));
            body.put("response_format", Map.of("type", "json_object"));
            body.put("thinking", Map.of("type", "disabled"));
            body.put("max_tokens", 400);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(props.getArk().getApiKey());

            String url = props.getArk().getBaseUrl() + "/chat/completions";
            String resp = template().postForObject(url, new HttpEntity<>(body, headers), String.class);

            JsonNode root = json.readTree(resp == null ? "{}" : resp);
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            JsonNode out = json.readTree(content.isEmpty() ? "{}" : content);

            String intent = out.path("intent").asText("chat").trim();
            if (intent.isEmpty()) {
                intent = "chat";
            }

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("intent", intent);
            res.put("text", out.path("text").asText("").trim());
            res.put("category", out.path("category").asText("").trim());

            List<String> chips = new ArrayList<>();
            for (JsonNode c : out.path("chips")) {
                String s = c.asText("").trim();
                if (!s.isEmpty() && chips.size() < 2) {
                    chips.add(s);
                }
            }
            res.put("chips", chips);

            if ("record".equals(intent) || "clarify".equals(intent)) {
                Map<String, Object> rec = new LinkedHashMap<>();
                rec.put("catKey", out.path("catKey").asText("").trim());
                rec.put("subKey", out.path("subKey").asText("").trim());
                rec.put("amount", out.path("amount").decimalValue() == null
                        ? 0 : out.path("amount").decimalValue().abs());
                rec.put("expense", out.path("expense").asBoolean(true));
                rec.put("note", out.path("note").asText("").trim());
                res.put("rec", rec);
            }
            return res;
        } catch (Exception e) {
            log.warn("AI 回答失败，前端走兜底：{}", e.getMessage());
            return null;
        }
    }

    /** 提示词：先判意图，再按意图回答；分类表每回都现查，加分类不用改这里 */
    private String buildPrompt() {
        List<Category> all = new ArrayList<>();
        try {
            all.addAll(categoryMapper.selectByKind("pay"));
            all.addAll(categoryMapper.selectByKind("inc"));
        } catch (Exception e) {
            log.warn("分类表没查到，记账意图只能靠金额：{}", e.getMessage());
        }

        StringBuilder exp = new StringBuilder();
        StringBuilder inc = new StringBuilder();
        Map<String, String> catNameOf = new LinkedHashMap<>();
        Map<String, Set<String>> subsOf = new LinkedHashMap<>();
        for (Category c : all) {
            catNameOf.putIfAbsent(c.getCatKey(), c.getCatName());
            subsOf.computeIfAbsent(c.getCatKey(), k -> new LinkedHashSet<>()).add(c.getSubName());
        }
        for (Map.Entry<String, Set<String>> e : subsOf.entrySet()) {
            String name = catNameOf.get(e.getKey());
            String line = "- " + name + " " + e.getKey() + "：" + String.join(" / ", e.getValue()) + "\n";
            if (isIncome(e.getKey())) {
                inc.append(line);
            } else {
                exp.append(line);
            }
        }

        return String.join("\n",
                "你是记账 App「AI 记账」面板里的财务助手。用户说了一句话，你先判断他要干什么，再照着做。这一步是理解，不是照关键词套。",
                "",
                "intent 只能取下面之一：",
                "record：在报一笔支出或收入（有金额，可能没说分类）",
                "clarify：只报了金额、完全看不出花在什么上（比如只说了「123」），需要反问一句",
                "expense_total：问本月花了多少、支出明细、钱花在哪了",
                "budget：问预算还剩多少、会不会超、预算怎么样",
                "flow：问收入、支出、结余、储蓄率、收支情况",
                "week：问本周、这周、上周花了多少",
                "month_prev：问上个月、上月怎么样",
                "top：问最大的一笔、大额消费、哪笔最贵",
                "category：问某一类（餐饮、住房、交通…）花了多少，category 填一级中文名",
                "chat：以上都不是，只是打招呼、测试、问怎么用、闲聊",
                "",
                "回答规则：",
                "1. text 用 1–2 句自然中文，总长不超过 80 字；可以换行分段。像朋友说话，不要报表腔。",
                "2. 只能引用快照里已有的数字，禁止自己加减乘除；金额是格式化好的字符串，原样照抄并在前面加 ¥。",
                "3. 快照里没有的就直说没有，不要编。用户问的是别的事，就照他问的答，不要硬扯账本。",
                "4. 不要 emoji、不要 markdown、不要引号、不要「共…笔」这种句式。",
                "5. intent=record 时：amount 必填，catKey 从下面表里挑。用户说清了具体是什么（星巴克→咖啡、打车→打车租车）才填 subKey；像「午饭」「晚饭」「早餐」「夜宵」「买菜」「买了点东西」这种笼统说法，subKey 必须留空字符串，让界面去追问，绝对不许替他选一个（不许把午饭塞成快餐）。text 留空——界面会先让用户确认，别写「记下了」。",
                "6. intent=clarify 时：amount 填听出来的金额。",
                "7. 其它 intent 的 text 要直接回答用户那句话；快照里有 week、topBills、catList 就照着答，别再说「没有数据」。",
                "8. chips 给 2 条用户可能接着问的短句，每条不超过 12 字，必须能靠快照答出来。",
                "",
                "支出类目（record 用，expense=true）：",
                exp.toString(),
                "收入类目（record 用，expense=false）：",
                inc.toString(),
                "",
                "只输出 JSON：{\"intent\":\"\",\"text\":\"\",\"chips\":[\"\",\"\"],\"category\":\"\",\"amount\":0,\"catKey\":\"\",\"subKey\":\"\",\"expense\":true,\"note\":\"\"}");
    }

    private boolean isIncome(String catKey) {
        return Set.of("zhiye", "jingying", "touzi", "ershou", "haoyun", "shenghuo", "zijin_shou", "qita_shouru")
                .contains(catKey);
    }

    private RestTemplate template() {
        if (rest == null) {
            SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
            f.setConnectTimeout(Math.min(3000, props.getArk().getTimeoutMs()));
            f.setReadTimeout(props.getArk().getTimeoutMs());
            rest = new RestTemplate(f);
        }
        return rest;
    }
}
