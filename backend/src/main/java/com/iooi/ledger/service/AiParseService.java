package com.iooi.ledger.service;

import java.util.Map;

/**
 * 一句话解析成账单字段。
 * 返回结构固定：catName / catKey / subKey / subName / amount / expense / note / matched
 */
public interface AiParseService {

    Map<String, Object> parse(String text);
}
