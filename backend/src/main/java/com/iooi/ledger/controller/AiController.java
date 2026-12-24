package com.iooi.ledger.controller;

import com.iooi.ledger.auth.UserContext;
import com.iooi.ledger.common.BizException;
import com.iooi.ledger.common.R;
import com.iooi.ledger.service.AuthService;
import com.iooi.ledger.service.BillService;
import com.iooi.ledger.service.LlmChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 记账面板里的「AI 助手」入口。
 * 两个接口都先过一道开关：演示账号、以及自己关掉 AI 的用户在这里就被挡回去，
 * 不靠前端把按钮藏起来，直接打接口也拿不到结果。
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final BillService billService;
    private final LlmChatService llmChatService;
    private final AuthService authService;

    private void requireAi() {
        if (!authService.aiAllowed(UserContext.uid())) {
            throw new BizException("AI 功能未开启");
        }
    }

    @PostMapping("/parse")
    public R<Map<String, Object>> parse(@RequestBody Map<String, String> body) {
        requireAi();
        return R.ok(billService.parse(body.get("text")));
    }

    /** 回答类问题：前端把算好的账本快照传进来，模型只负责把话说顺 */
    @PostMapping("/ask")
    public R<Map<String, Object>> ask(@RequestBody Map<String, Object> body) {
        requireAi();
        Object text = body.get("text");
        return R.ok(llmChatService.ask(text == null ? "" : String.valueOf(text), body.get("ctx")));
    }
}