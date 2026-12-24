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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 接火山方舟（OpenAI 兼容 /chat/completions）。
 * 分类枚举每次从 category 表现查，加分类不用改提示词；
 * 模型只负责挑 key 和抽金额，名字由后端补，避免它自己编中文。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LlmAiParseService {

    private final CategoryMapper categoryMapper;
    private final AiProperties props;
    private final ObjectMapper json = new ObjectMapper();

    private RestTemplate rest;

    public Map<String, Object> parse(String text) {
        String raw = text == null ? "" : text.trim();
        if (raw.isEmpty()) {
            throw new IllegalArgumentException("空句子");
        }

        List<Category> all = new ArrayList<>();
        all.addAll(categoryMapper.selectByKind("pay"));
        all.addAll(categoryMapper.selectByKind("inc"));
        if (all.isEmpty()) {
            throw new IllegalStateException("分类表是空的");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", props.getArk().getModel());
        body.put("temperature", 0.1);
        body.put("messages", List.of(
                Map.of("role", "system", "content", buildPrompt(all)),
                Map.of("role", "user", "content", raw)));
        body.put("response_format", Map.of("type", "json_object"));
        // 抽字段这种活不需要思考：关掉思维链后 3.8s 降到 1.2s，结果一样
        body.put("thinking", Map.of("type", "disabled"));
        body.put("max_tokens", 200);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(props.getArk().getApiKey());

        String url = props.getArk().getBaseUrl() + "/chat/completions";
        String resp = template().postForObject(url, new HttpEntity<>(body, headers), String.class);

        JsonNode root;
        JsonNode out;
        try {
            root = json.readTree(resp == null ? "{}" : resp);
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            out = json.readTree(content.isEmpty() ? "{}" : content);
        } catch (Exception e) {
            throw new IllegalStateException("方舟返回的内容不是合法 JSON：" + e.getMessage(), e);
        }

        return normalize(out, all, raw);
    }

    /** 提示词里把可选项摆全，格式和边界一次说清 */
    private String buildPrompt(List<Category> all) {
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

        return "你是记账解析器。把用户一句话解析成一笔账，只输出 JSON 对象，不要解释、不要代码块。\n\n"
                + "支出类目（expense=true）：\n" + exp
                + "\n收入类目（expense=false）：\n" + inc
                + "\n规则：\n"
                + "1. catKey、subKey 必须从上面原样挑选，禁止自造；subKey 用二级的中文名填也可以，后端会映射。\n"
                + "2. amount 只取这一笔的实际支付金额；说“AA 后我付了 128”就取自己那份；一句话多笔只取第一笔。\n"
                + "3. 没有任何分类线索（例如只说了一个数字）时，matched=false，catKey 和 subKey 留空字符串，不要猜。\n"
                + "4. 工资、奖金、退款、报销到账、红包收入这类是收入，expense=false。\n"
                + "5. note 原样保留用户这句里最有信息量的短语，不要改写。\n"
                + "6. 输出字段：{\"catKey\":\"\",\"subKey\":\"\",\"amount\":0,\"expense\":true,\"matched\":true,\"note\":\"\"}";
    }

    /** 模型给的东西不一定合规，这里逐项对齐到真实分类 */
    private Map<String, Object> normalize(JsonNode out, List<Category> all, String raw) {
        String catKey = out.path("catKey").asText("").trim();
        String subKey = out.path("subKey").asText("").trim();
        boolean matched = out.path("matched").asBoolean(true);
        BigDecimal amount = out.path("amount").decimalValue() == null
                ? BigDecimal.ZERO : out.path("amount").decimalValue();
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            amount = amount.abs();
        }

        Map<String, Object> res = new LinkedHashMap<>();

        if (!matched || catKey.isEmpty() || amount.compareTo(BigDecimal.ZERO) == 0) {
            res.put("catName", "");
            res.put("catKey", "");
            res.put("subKey", "");
            res.put("subName", "");
            res.put("amount", amount);
            res.put("expense", out.path("expense").asBoolean(true));
            res.put("note", raw);
            res.put("matched", false);
            return res;
        }

        // 模型给的 catKey 可能是 key、也可能是一级中文名；只给二级时全表兜底找
        Category hitSub = null;
        for (Category c : all) {
            boolean sameCat = catKey.equals(c.getCatKey()) || catKey.equals(c.getCatName());
            boolean sameSub = !subKey.isEmpty()
                    && (subKey.equals(c.getSubKey()) || subKey.equals(c.getSubName()));
            if (catKey.isEmpty() && sameSub) {
                hitSub = c;
                break;
            }
            if (!sameCat) {
                continue;
            }
            if (hitSub == null) {
                hitSub = c;
            }
            if (sameSub) {
                hitSub = c;
                break;
            }
        }
        if (hitSub == null) {
            throw new IllegalStateException("模型给了不存在的分类：" + catKey + " / " + subKey);
        }

        String note = out.path("note").asText("").trim();
        res.put("catName", hitSub.getCatName());
        res.put("catKey", hitSub.getCatKey());
        res.put("subKey", hitSub.getSubKey());
        res.put("subName", hitSub.getSubName());
        res.put("amount", amount);
        res.put("expense", !isIncome(hitSub.getCatKey()));
        res.put("note", note.isEmpty() ? raw : note);
        res.put("matched", true);
        return res;
    }

    private boolean isIncome(String catKey) {
        return Set.of("zhiye", "jingying", "touzi", "ershou", "haoyun", "shenghuo", "zijin_shou", "qita_shouru")
                .contains(catKey);
    }

    /** 第一次调用时建连接池配置：读超时按配置走，别把面板卡住 */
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
