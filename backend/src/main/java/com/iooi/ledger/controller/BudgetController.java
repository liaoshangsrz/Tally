package com.iooi.ledger.controller;

import com.iooi.ledger.common.R;
import com.iooi.ledger.service.BudgetService;
import com.iooi.ledger.service.LedgerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/budgets")
@RequiredArgsConstructor
public class BudgetController {

    private final BudgetService budgetService;
    private final LedgerService ledgerService;

    /** 预算总览：账本月预算 + 每个一级分类的预算与已用 */
    @GetMapping
    public R<Map<String, Object>> overview(@RequestParam(required = false) Long ledger,
                                           @RequestParam(defaultValue = "2026") int year,
                                           @RequestParam(defaultValue = "1") int month) {
        long id = ledgerService.normalize(ledger);
        return R.ok(budgetService.overview(id, year, month));
    }

    /** 改这本账的月预算 */
    @PutMapping("/ledger")
    public R<Map<String, Object>> saveLedger(@RequestBody Map<String, Object> body) {
        long id = ledgerService.require(body.get("ledger") == null ? null : Long.valueOf(String.valueOf(body.get("ledger"))));
        budgetService.saveLedger(id, decimal(body.get("amount")));
        int y = body.get("year") == null ? 2026 : Integer.parseInt(String.valueOf(body.get("year")));
        int m = body.get("month") == null ? 1 : Integer.parseInt(String.valueOf(body.get("month")));
        return R.ok(budgetService.overview(id, y, m));
    }

    /** 改某个一级分类的预算，传 0 等于清掉 */
    @PutMapping("/cat")
    public R<Map<String, Object>> saveCat(@RequestBody Map<String, Object> body) {
        long id = ledgerService.require(body.get("ledger") == null ? null : Long.valueOf(String.valueOf(body.get("ledger"))));
        budgetService.saveCat(id, body.get("catKey") == null ? null : String.valueOf(body.get("catKey")), decimal(body.get("amount")));
        int y = body.get("year") == null ? 2026 : Integer.parseInt(String.valueOf(body.get("year")));
        int m = body.get("month") == null ? 1 : Integer.parseInt(String.valueOf(body.get("month")));
        return R.ok(budgetService.overview(id, y, m));
    }

    private BigDecimal decimal(Object v) {
        return v == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(v));
    }
}
