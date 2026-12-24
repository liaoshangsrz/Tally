package com.iooi.ledger.controller;

import com.iooi.ledger.auth.UserContext;
import com.iooi.ledger.common.R;
import com.iooi.ledger.service.DataService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 删除数据。两个都是不可撤销的操作，前端各自带一次确认。
 */
@RestController
@RequestMapping("/api/data")
@RequiredArgsConstructor
public class DataController {

    private final DataService dataService;

    /** 清空所有账本里的记录，账本与分类保留 */
    @PostMapping("/clear-bills")
    public R<Void> clearBills() {
        dataService.clearBills(UserContext.uid());
        return R.ok();
    }

    /** 配置全清，回到新用户引导 */
    @PostMapping("/reset")
    public R<Void> reset() {
        dataService.reset(UserContext.uid());
        return R.ok();
    }
}