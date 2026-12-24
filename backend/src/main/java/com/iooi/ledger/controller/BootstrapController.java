package com.iooi.ledger.controller;

import com.iooi.ledger.common.R;
import com.iooi.ledger.entity.Ledger;
import com.iooi.ledger.service.AccountService;
import com.iooi.ledger.service.BillService;
import com.iooi.ledger.service.BudgetService;
import com.iooi.ledger.service.LedgerService;
import com.iooi.ledger.service.SettingService;
import com.iooi.ledger.service.TagService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 首屏聚合接口：把首页渲染需要的数据一次返回，减少接口往返。
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BootstrapController {

    private final LedgerService ledgerService;
    private final BillService billService;
    private final BudgetService budgetService;
    private final SettingService settingService;
    private final AccountService accountService;
    private final TagService tagService;

    @GetMapping("/bootstrap")
    public R<Map<String, Object>> bootstrap(@RequestParam(required = false) Long ledger,
                                            @RequestParam(defaultValue = "0") int year,
                                            @RequestParam(defaultValue = "0") int month) {
        int y = year > 0 ? year : java.time.LocalDate.now().getYear();
        int m = month >= 1 && month <= 12 ? month : java.time.LocalDate.now().getMonthValue();

        List<Ledger> ledgers = ledgerService.list();
        long ledgerId = ledgerService.normalize(ledger);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ledgerId", ledgerId);
        out.put("ledgers", ledgers);
        out.put("bills", billService.list(y, m, ledgerId));
        out.put("summary", billService.summary(y, m, ledgerId));
        out.put("budgetInfo", budgetService.overview(ledgerId, y, m));
        out.put("months", billService.months(ledgerId));
        out.put("categories", billService.categories(ledgerId));
        out.put("settings", settingService.all());
        out.put("accounts", accountService.list(ledgerId));
        out.put("tags", tagService.list());
        return R.ok(out);
    }
}