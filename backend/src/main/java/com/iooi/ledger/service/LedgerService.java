package com.iooi.ledger.service;

import com.iooi.ledger.common.BizException;
import com.iooi.ledger.dto.LedgerForm;
import com.iooi.ledger.entity.CatBudget;
import com.iooi.ledger.entity.Ledger;
import com.iooi.ledger.mapper.BudgetMapper;
import com.iooi.ledger.mapper.LedgerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LedgerService {

    private static final String DEFAULT_ICON = "bk_main";
    private static final BigDecimal DEFAULT_BUDGET = new BigDecimal("3000");

    private final LedgerMapper ledgerMapper;
    private final BudgetMapper budgetMapper;

    public List<Ledger> list() {
        List<Ledger> rows = ledgerMapper.selectAll();
        for (Ledger one : rows) {
            one.setCats(ledgerMapper.selectCats(one.getId()));
        }
        return rows;
    }

    /**
     * 默认账本兜底：没传、或者传了个不存在（或不属于自己）的 id，
     * 都落到当前用户排序最前的那本账上。
     * 这里不能写死 id=1：那是多用户之前所有人的总账本，现在 1 号账本只属于第一个用户。
     */
    public long normalize(Long id) {
        if (id != null && ledgerMapper.selectById(id) != null) {
            return id;
        }
        Long first = defaultId();
        if (first == null) {
            throw new BizException("还没有账本，先新建一本");
        }
        return first;
    }

    /** 当前用户的第一本账：注册时自动建的总账本，也是删不掉的那一本 */
    public Long defaultId() {
        List<Ledger> rows = ledgerMapper.selectAll();
        return rows.isEmpty() ? null : rows.get(0).getId();
    }

    /**
     * 写操作用：账本必须真实存在。
     * 不能像读那样兜到默认账本，否则一本账刚被删，另一处的写就把数据落到总账本上了。
     */
    public long require(Long id) {
        if (id == null || ledgerMapper.selectById(id) == null) {
            throw new BizException("账本不存在或已删除");
        }
        return id;
    }

    @Transactional
    public Ledger create(LedgerForm form) {
        Ledger l = new Ledger();
        l.setName(checkName(form.getName()));
        l.setIcon(icon(form.getIcon()));
        l.setBudget(budget(form.getBudget()));
        ledgerMapper.insert(l);
        saveCats(l.getId(), form.getCats());
        saveCatBudgets(l.getId(), form.getCatBudgets());
        return detail(l.getId());
    }

    @Transactional
    public Ledger update(Long id, LedgerForm form) {
        Ledger old = id == null ? null : ledgerMapper.selectById(id);
        if (old == null) {
            throw new BizException("账本不存在");
        }
        Ledger l = new Ledger();
        l.setId(id);
        l.setName(form.getName() == null ? old.getName() : checkName(form.getName()));
        l.setIcon(form.getIcon() == null ? icon(old.getIcon()) : icon(form.getIcon()));
        l.setBudget(form.getBudget() == null ? budget(old.getBudget()) : budget(form.getBudget()));
        ledgerMapper.update(l);
        if (form.getCats() != null) {
            saveCats(id, form.getCats());
        }
        if (form.getCatBudgets() != null) {
            saveCatBudgets(id, form.getCatBudgets());
        }
        return detail(id);
    }

    @Transactional
    public void delete(Long id) {
        Long first = defaultId();
        if (id == null || id.equals(first)) {
            throw new BizException("默认账本删不了");
        }
        if (ledgerMapper.selectById(id) == null) {
            throw new BizException("账本不存在");
        }
        if (ledgerMapper.countBills(id) > 0) {
            throw new BizException("这个账本里还有账单，先清空再删");
        }
        ledgerMapper.clearCats(id);
        budgetMapper.deleteAllCats(id);
        ledgerMapper.deleteById(id);
    }

    private Ledger detail(Long id) {
        Ledger one = ledgerMapper.selectById(id);
        if (one != null) {
            one.setCats(ledgerMapper.selectCats(id));
        }
        return one;
    }

    /** 分类：空列表表示全部可用，等价于不写关联 */
    private void saveCats(Long id, List<String> cats) {
        ledgerMapper.clearCats(id);
        if (cats == null || cats.isEmpty()) {
            return;
        }
        for (String key : cats) {
            String k = key == null ? "" : key.trim();
            if (!k.isEmpty()) {
                ledgerMapper.insertCat(id, k);
            }
        }
    }

    /** 分类预算：先清空再写，金额 0 或没填的直接不落库（等于不限） */
    private void saveCatBudgets(Long id, List<LedgerForm.CatBudgetForm> rows) {
        budgetMapper.deleteAllCats(id);
        if (rows == null || rows.isEmpty()) {
            return;
        }
        for (LedgerForm.CatBudgetForm row : rows) {
            if (row == null) continue;
            String key = row.getCatKey() == null ? "" : row.getCatKey().trim();
            BigDecimal amount = row.getAmount();
            if (key.isEmpty() || amount == null || amount.signum() <= 0) continue;
            if (key.length() > 32) throw new BizException("分类 key 太长");
            CatBudget b = new CatBudget();
            b.setLedgerId(id);
            b.setCatKey(key);
            b.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
            budgetMapper.insertCat(b);
        }
    }

    private String checkName(String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) {
            throw new BizException("给账本起个名字");
        }
        if (n.length() > 20) {
            throw new BizException("账本名最多 20 个字");
        }
        return n;
    }

    private String icon(String icon) {
        String i = icon == null ? "" : icon.trim();
        return i.isEmpty() ? DEFAULT_ICON : (i.length() > 32 ? DEFAULT_ICON : i);
    }

    private BigDecimal budget(BigDecimal budget) {
        if (budget == null || budget.compareTo(BigDecimal.ZERO) <= 0) {
            return DEFAULT_BUDGET;
        }
        return budget;
    }
}
