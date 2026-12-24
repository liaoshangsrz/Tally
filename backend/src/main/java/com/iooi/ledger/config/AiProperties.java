package com.iooi.ledger.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 解析的开关与方舟连接参数。
 * provider=rule 时完全离线，provider=llm 走大模型，失败自动回落到规则。
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    /** rule | llm */
    private String provider = "rule";

    private Ark ark = new Ark();

    @Data
    public static class Ark {
        private String apiKey = "";
        /** 带日期后缀的模型调用名，不是产品名 */
        private String model = "doubao-seed-2-1-pro-260915";
        private String baseUrl = "https://ark.cn-beijing.volces.com/api/v3";
        /** 超过这个时间就放弃，交给规则表 */
        private int timeoutMs = 10000;
    }
}
