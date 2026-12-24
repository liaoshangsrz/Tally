package com.iooi.ledger.service;

import com.iooi.ledger.common.BizException;
import com.iooi.ledger.entity.Account;
import com.iooi.ledger.mapper.AccountMapper;
import com.iooi.ledger.mapper.BillMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountMapper accountMapper;
    private final BillMapper billMapper;
    private final LedgerService ledgerService;

    /** 账户列表：实时余额 = 初始余额 + 该账户全部流水；负债账户单独合计 */
    public Map<String, Object> list(Long ledgerId) {
        long ledger = ledgerService.normalize(ledgerId);
        List<Account> rows = accountMapper.selectAll();
        BigDecimal assets = BigDecimal.ZERO;
        BigDecimal liabilities = BigDecimal.ZERO;
        BigDecimal openTotal = BigDecimal.ZERO;
        for (Account a : rows) {
            BigDecimal flow = accountMapper.sumFlow(a.getName(), ledger);
            a.setBalance(scale(a.getOpenBalance().add(flow)));
            if (isLiability(a)) liabilities = liabilities.add(a.getBalance());
            else assets = assets.add(a.getBalance());
            openTotal = openTotal.add(a.getOpenBalance());
        }
        BigDecimal net = assets.subtract(liabilities);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("accounts", rows);
        result.put("assets", scale(assets));
        result.put("liabilities", scale(liabilities));
        result.put("net", scale(net));
        result.put("total", scale(net));
        result.put("openTotal", scale(openTotal));
        return result;
    }

    @Transactional
    public Account create(Account form) {
        String name = trim(form.getName());
        if (name.isEmpty()) throw new BizException("账户名不能为空");
        Account a = new Account();
        a.setName(name);
        a.setType(type(form.getType()));
        a.setCategory(category(form.getCategory(), form.getIcon()));
        a.setIcon(icon(form.getIcon(), a.getCategory()));
        a.setCardType(blankToNull(form.getCardType()));
        a.setLiability((isLiability(form) || autoLiability(a.getCategory(), a.getIcon())) ? 1 : 0);
        a.setStarred(form.getStarred() != null && form.getStarred() == 1 ? 1 : 0);
        a.setOpenBalance(scale(form.getOpenBalance() == null ? BigDecimal.ZERO : form.getOpenBalance()));
        a.setSortNo(form.getSortNo() == null ? 99 : form.getSortNo());
        accountMapper.insert(a);
        a.setBalance(a.getOpenBalance());
        return a;
    }

    @Transactional
    public Account update(Long id, Account form) {
        Account old = accountMapper.selectById(id);
        if (old == null) throw new BizException("账户不存在或已删除");
        String name = trim(form.getName());
        if (name.isEmpty()) throw new BizException("账户名不能为空");
        /* 账户名是账单上的外键，改名时把历史账单一起改掉 */
        if (!name.equals(old.getName())) billMapper.renameAccount(old.getName(), name);
        Account a = new Account();
        a.setId(id);
        a.setName(name);
        a.setType(type(form.getType() == null ? old.getType() : form.getType()));
        a.setCategory(category(form.getCategory() == null ? old.getCategory() : form.getCategory(),
                form.getIcon() == null ? old.getIcon() : form.getIcon()));
        a.setIcon(icon(form.getIcon() == null ? old.getIcon() : form.getIcon(), a.getCategory()));
        a.setCardType(form.getCardType() == null ? old.getCardType() : blankToNull(form.getCardType()));
        a.setLiability(form.getLiability() == null
                ? (autoLiability(a.getCategory(), a.getIcon()) ? 1 : 0)
                : (isLiability(form) ? 1 : 0));
        a.setStarred(form.getStarred() == null ? old.getStarred() : (form.getStarred() == 1 ? 1 : 0));
        a.setOpenBalance(scale(form.getOpenBalance() == null ? old.getOpenBalance() : form.getOpenBalance()));
        a.setSortNo(form.getSortNo() == null ? old.getSortNo() : form.getSortNo());
        accountMapper.update(a);
        a.setBalance(a.getOpenBalance());
        return a;
    }

    @Transactional
    public void remove(Long id) {
        Account old = accountMapper.selectById(id);
        if (old == null) throw new BizException("账户不存在或已删除");
        int used = billMapper.countByAccount(old.getName());
        if (used > 0) throw new BizException("这个账户下还有 " + used + " 笔账，先改账户再删");
        accountMapper.deleteById(id);
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private String type(String t) {
        if (t == null) return "other";
        switch (t) {
            case "wechat":
            case "alipay":
            case "bank":
            case "cash":
                return t;
            default:
                return "other";
        }
    }

    private boolean isLiability(Account a) {
        return a.getLiability() != null && a.getLiability() == 1;
    }

    private String category(String c, String iconKey) {
        if (c != null) {
            switch (c) {
                case "fund":
                case "credit":
                case "prepaid":
                case "invest":
                case "lend":
                    return c;
                default:
                    break;
            }
        }
        return categoryOfIcon(iconKey);
    }

    /** 图标决定归类：信用卡归信用、饭卡归充值、股票归理财、借入借出归借贷 */
    private String categoryOfIcon(String key) {
        if (key == null) return "fund";
        switch (key) {
            case "creditcard":
            case "huabei":
            case "jd":
            case "jiebei":
                return "credit";
            case "bus":
            case "meal":
                return "prepaid";
            case "stock":
            case "fund":
            case "yuebao":
            case "lingqian":
            case "deposit":
                return "invest";
            case "lend_out":
            case "lend_in":
                return "lend";
            default:
                return "fund";
        }
    }

    private String icon(String key, String category) {
        if (key != null && !key.trim().isEmpty()) return key.trim();
        switch (category) {
            case "credit":
                return "creditcard";
            case "prepaid":
                return "bus";
            case "invest":
                return "stock";
            case "lend":
                return "lend_out";
            default:
                return "savings";
        }
    }

    private String blankToNull(String s) {
        String t = trim(s);
        return t.isEmpty() ? null : t;
    }

    /** 信用账户和「借入」天生是负债，不用用户再勾 */
    private boolean autoLiability(String category, String icon) {
        return "credit".equals(category) || "lend_in".equals(icon);
    }

    private BigDecimal scale(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v.setScale(2, RoundingMode.HALF_UP);
    }
}
