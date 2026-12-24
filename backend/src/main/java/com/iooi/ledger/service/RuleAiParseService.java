package com.iooi.ledger.service;

import com.iooi.ledger.common.BizException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 关键词兜底：不联网也能演示。
 * 从具体到笼统排，先认二级，认不出来再落一级；一句里没有任何分类线索就不猜。
 */
@Service
public class RuleAiParseService implements AiParseService {

    private static final String[][] RULES = {
            {"奶茶|喜茶|蜜雪|珍珠奶|茶百道|古茗", "餐饮", "canyin", "canyin_naicha", "奶茶"},
            {"咖啡|拿铁|美式|瑞幸|星巴克", "餐饮", "canyin", "canyin_kafei", "咖啡"},
            {"火锅|涮锅|麻辣烫", "餐饮", "canyin", "canyin_huoguo", "火锅"},
            {"烧烤|烤串|串串", "餐饮", "canyin", "canyin_shaokao", "烧烤"},
            {"水果|西瓜|苹果|香蕉", "餐饮", "canyin", "canyin_shuiguo", "水果"},
            {"零食|薯片|饼干", "餐饮", "canyin", "canyin_lingshi", "零食"},
            {"甜品|蛋糕|面包|冰淇淋", "餐饮", "canyin", "canyin_tianpin", "甜品"},
            {"食材|买菜|菜市场|生鲜", "餐饮", "canyin", "canyin_shicai", "做饭食材"},
            {"地铁|公交|地铁卡|乘车码", "交通", "jiaotong", "jiaotong_gongjiao", "公共交通"},
            {"打车|滴滴|出租|网约车|顺风车", "交通", "jiaotong", "jiaotong_dache", "打车租车"},
            {"加油|停车|洗车|保养|车险", "交通", "jiaotong", "jiaotong_yangche", "爱车养车"},
            {"高铁|机票|火车|动车|大巴", "交通", "jiaotong", "jiaotong_chengji", "城际出行"},
            {"房租|房贷", "住房", "zhufang", "zhufang_zufang", "房租房贷"},
            {"水电|物业|燃气", "住房", "zhufang", "zhufang_wuye", "物业水电"},
            {"话费|宽带|流量", "住房", "zhufang", "zhufang_huafei", "话费网费"},
            {"装修|家具", "住房", "zhufang", "zhufang_zhuangxiu", "装修"},
            {"健身|私教|瑜伽|游泳", "休闲娱乐", "xiuxian", "xiuxian_yundong", "运动健身"},
            {"电影|游戏|会员|皮肤|订阅|KTV", "休闲娱乐", "xiuxian", "xiuxian_shuzi", "数字娱乐"},
            {"旅游|门票|酒店|民宿", "休闲娱乐", "xiuxian", "xiuxian_lvyou", "旅游度假"},
            {"药|医院|挂号|看病|门诊", "医疗健康", "yiliao", "yiliao_kanbing", "看病买药"},
            {"体检|疫苗|核酸", "医疗健康", "yiliao", "yiliao_tijian", "体检疫苗"},
            {"牙|口腔|医美|齿科", "医疗健康", "yiliao", "yiliao_yimei", "医美齿科"},
            {"书|文具|打印|资料|教材", "学习办公", "xuexi", "xuexi_tushu", "图书文具"},
            {"课程|培训|学费|网课", "学习办公", "xuexi", "xuexi_zhiye", "职业培训"},
            {"猫粮|狗粮|猫砂|狗罐", "宠物", "chongwu", "chongwu_shipin", "宠物食品"},
            {"宠物医院|兽医|驱虫|猫瘟|狗瘟", "宠物", "chongwu", "chongwu_yiliao", "宠物医疗"},
            {"退款|返现", "资金往来", "zijin_shou", "zijin_shou_tuikuan", "退款返现"},
            {"退税", "资金往来", "zijin_shou", "zijin_shou_tuishui", "退税收入"},
            {"还款|还钱|还信用卡", "资金往来", "zijin", "zijin_huankuan", "还款"},
            {"工资|薪水|发薪|月薪", "职业收入", "zhiye", "zhiye_gongzi", "基本工资"},
            {"奖金|绩效|年终", "职业收入", "zhiye", "zhiye_jiangjin", "绩效奖金"},
            {"补贴|补助|津贴", "职业收入", "zhiye", "zhiye_jintie", "津贴补助"},
            {"副业|兼职|接单", "经营收入", "jingying", "jingying_fuye", "副业兼职"},
            {"分红|利息|基金|理财收益", "保险理财", "touzi", "touzi_shouru", "投资收入"},
            {"吃饭|外卖|早餐|午餐|晚餐|午饭|晚饭|食堂|夜宵|聚餐", "餐饮", "canyin", "canyin_kuaican", "快餐"},
            {"猫|狗|宠物|铲屎", "宠物", "chongwu", "chongwu_shipin", "宠物食品"},
            {"买|购物|超市|衣服|鞋|日用品|快递|淘宝|京东", "购物", "gouwu", "gouwu_shenghuo", "生活用品"},
            {"烟|香烟", "购物", "gouwu", "gouwu_yan", "烟"}
    };

    /** 这些一级是进账 */
    private static final java.util.Set<String> INCOME_KEYS = java.util.Set.of(
            "zhiye", "jingying", "touzi", "ershou", "haoyun", "shenghuo", "zijin_shou", "qita_shouru");

    @Override
    public Map<String, Object> parse(String text) {
        String raw = text == null ? "" : text.trim();
        if (raw.isEmpty()) {
            throw new BizException("说点什么再试");
        }

        BigDecimal amount = BigDecimal.ZERO;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\d+(?:\\.\\d{1,2})?)").matcher(raw);
        if (m.find()) {
            amount = new BigDecimal(m.group(1));
        }

        for (String[] r : RULES) {
            if (raw.matches("(?s).*(" + r[0] + ").*")) {
                return build(r[1], r[2], r[3], r[4], amount, raw, true);
            }
        }
        // 没有任何分类线索就别硬塞成餐饮
        return build("餐饮", "canyin", "canyin_kuaican", "快餐", amount, raw, false);
    }

    private Map<String, Object> build(String catName, String catKey, String subKey, String subName,
                                      BigDecimal amount, String note, boolean matched) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("catName", catName);
        res.put("catKey", catKey);
        res.put("subKey", subKey);
        res.put("subName", subName);
        res.put("amount", amount);
        res.put("expense", !INCOME_KEYS.contains(catKey));
        res.put("note", note);
        res.put("matched", matched);
        return res;
    }
}
