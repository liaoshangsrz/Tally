package com.iooi.ledger.service;

import com.iooi.ledger.common.BizException;
import com.iooi.ledger.entity.CatBudget;
import com.iooi.ledger.entity.CatBudgetRow;
import com.iooi.ledger.entity.CatUsage;
import com.iooi.ledger.mapper.BudgetMapper;
import com.iooi.ledger.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 预算：账本月预算 + 一级分类预算，都是按月生效、按账本隔离。
 */
@Service
@RequiredArgsConstructor
public class BudgetService {

    private final BudgetMapper budgetMapper;
    private final CategoryMapper categoryMapper;

    @Transactional(readOnly = true)
    public Map<String, Object> overview(Long ledgerId, int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        String from = ym.atDay(1).toString();
        String to = ym.atEndOfMonth().toString();

        BigDecimal budget = budgetMapper.selectLedgerBudget(ledgerId);
        if (budget == null) budget = BigDecimal.ZERO;

        /* 分类预算表 -> map */
        Map<String, BigDecimal> catBudget = new HashMap<>();
        for (CatBudget c : budgetMapper.selectCats(ledgerId)) {
            catBudget.put(c.getCatKey(), c.getAmount() == null ? BigDecimal.ZERO : c.getAmount());
        }

        /* 本月各一级分类的已用 */
        Map<String, BigDecimal> used = new HashMap<>();
        for (CatUsage row : budgetMapper.sumByCat(ledgerId, from, to)) {
            used.put(row.getCatKey(), row.getUsed() == null ? BigDecimal.ZERO : row.getUsed());
        }

        /* 一级分类清单（按 sort_no 第一条排），顺带把已用金额摊上去 */
        List<Map<String, Object>> cats = new ArrayList<>();
        BigDecimal spent = BigDecimal.ZERO;
        BigDecimal classified = BigDecimal.ZERO;
        BigDecimal usedOfClassified = BigDecimal.ZERO;
        for (CatBudgetRow g : categoryMapper.selectGroups("pay")) {
            String key = g.getCatKey();
            BigDecimal b = catBudget.getOrDefault(key, BigDecimal.ZERO);
            BigDecimal u = used.getOrDefault(key, BigDecimal.ZERO);
            spent = spent.add(u);
            if (b.signum() > 0) {
                classified = classified.add(b);
                usedOfClassified = usedOfClassified.add(u);
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("catKey", key);
            row.put("catName", g.getCatName());
            row.put("budget", scale(b));
            row.put("used", scale(u));
            cats.add(row);
        }

        BigDecimal left = budget.subtract(spent);
        BigDecimal unclassified = budget.subtract(classified);
        if (unclassified.signum() < 0) unclassified = BigDecimal.ZERO;

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ledgerId", ledgerId);
        out.put("year", year);
        out.put("month", month);
        out.put("budget", scale(budget));
        out.put("spent", scale(spent));
        out.put("left", scale(left));
        out.put("pct", budget.signum() > 0
                ? spent.multiply(BigDecimal.valueOf(100)).divide(budget, 1, RoundingMode.HALF_UP).doubleValue()
                : 0d);
        out.put("classified", scale(classified));
        out.put("cats", cats);
        out.put("unclassifiedBudget", scale(unclassified));
        out.put("unclassifiedUsed", scale(spent.subtract(usedOfClassified)));
        return out;
    }

    @Transactional
    public void saveLedger(Long ledgerId, BigDecimal amount) {
        if (amount == null || amount.signum() < 0) throw new BizException("预算不能是负数");
        budgetMapper.updateLedgerBudget(ledgerId, scale(amount));
    }

    @Transactional
    public void saveCat(Long ledgerId, String catKey, BigDecimal amount) {
        String key = catKey == null ? "" : catKey.trim();
        if (key.isEmpty()) throw new BizException("先选一个分类");
        if (amount == null || amount.signum() < 0) throw new BizException("预算不能是负数");
        BigDecimal v = scale(amount);
        if (v.signum() == 0) {
            budgetMapper.deleteCat(ledgerId, key);
            return;
        }
        if (budgetMapper.updateCat(ledgerId, key, v) == 0) {
            CatBudget b = new CatBudget();
            b.setLedgerId(ledgerId);
            b.setCatKey(key);
            b.setAmount(v);
            budgetMapper.insertCat(b);
        }
    }

    private BigDecimal toDecimal(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal) return (BigDecimal) o;
        return new BigDecimal(String.valueOf(o));
    }

    private BigDecimal scale(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP);
    }
}
