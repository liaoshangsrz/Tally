package com.iooi.ledger.service;

import com.iooi.ledger.config.AiProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 解析入口：配置选大模型，出错一律回落到关键词规则。
 * 面板前面还有「记进账本」确认，所以这里不用担心模型猜错就落库。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiParseRouter implements AiParseService {

    private final RuleAiParseService rule;
    private final LlmAiParseService llm;
    private final AiProperties props;

    @Override
    public Map<String, Object> parse(String text) {
        if (!"llm".equalsIgnoreCase(props.getProvider())) {
            return rule.parse(text);
        }
        try {
            return llm.parse(text);
        } catch (Exception e) {
            log.warn("大模型解析失败，改用规则兜底：{}", e.getMessage());
            return rule.parse(text);
        }
    }
}
