package com.iooi.ledger.service;

import com.iooi.ledger.common.BizException;
import com.iooi.ledger.dto.BillForm;
import com.iooi.ledger.dto.CatGroup;
import com.iooi.ledger.dto.MonthSummary;
import com.iooi.ledger.entity.Bill;
import com.iooi.ledger.entity.Category;
import com.iooi.ledger.entity.Ledger;
import com.iooi.ledger.mapper.AccountMapper;
import com.iooi.ledger.mapper.BillMapper;
import com.iooi.ledger.mapper.BudgetMapper;
import com.iooi.ledger.mapper.CategoryMapper;
import com.iooi.ledger.mapper.LedgerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BillService {

    private final BillMapper billMapper;
    private final CategoryMapper categoryMapper;
    private final AccountMapper accountMapper;
    private final LedgerService ledgerService;
    private final LedgerMapper ledgerMapper;
    private final AiParseRouter aiParseRouter;
    private final SettingService settingService;
    private final BudgetMapper budgetMapper;
    private final TagService tagService;
    private final JdbcTemplate jdbc;

    public List<Bill> list(int year, int month, Long ledgerId) {
        return billMapper.selectByMonth(year, month, ledgerService.normalize(ledgerId));
    }

    /** 统计页用：日期区间内的全部账单，from / to 都是 yyyy-MM-dd */
    public List<Bill> range(String from, String to, Long ledgerId) {
        if (from == null || from.isEmpty()) {
            from = java.time.LocalDate.now().withDayOfMonth(1).toString();
        }
        if (to == null || to.isEmpty()) {
            to = java.time.LocalDate.now().toString();
        }
        if (from.compareTo(to) > 0) {
            String swap = from;
            from = to;
            to = swap;
        }
        return billMapper.selectByRange(from, to, ledgerService.normalize(ledgerId));
    }

    public MonthSummary summary(int year, int month, Long ledgerId) {
        long ledger = ledgerService.normalize(ledgerId);
        // 预算跟着账本走：每本账有自己的月预算，没设过才退回全局 setting
        BigDecimal budget = budgetMapper.selectLedgerBudget(ledger);
        if (budget == null || budget.signum() <= 0) budget = settingService.budget();
        BigDecimal income = billMapper.sumIncome(year, month, ledger);
        BigDecimal expense = billMapper.sumExpense(year, month, ledger);
        BigDecimal budgetExpense = billMapper.sumBudgetExpense(year, month, ledger);
        int count = billMapper.countByMonth(year, month, ledger);

        MonthSummary s = new MonthSummary();
        s.setYear(year);
        s.setMonth(month);
        s.setIncome(scale(income));
        s.setExpense(scale(expense));
        s.setNet(scale(income.subtract(expense)));
        s.setCount(count);
        s.setBudget(budget);
        // 预算只看「计入预算」的那部分支出，不计入的仍然出现在账单里
        s.setBudgetLeft(scale(budget.subtract(budgetExpense)));

        LocalDate today = LocalDate.now();
        int days = (year == today.getYear() && month == today.getMonthValue())
                ? today.getDayOfMonth()
                : java.time.YearMonth.of(year, month).lengthOfMonth();
        s.setDaysPassed(days);
        s.setDailyAvg(days == 0 ? BigDecimal.ZERO
                : expense.divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP));
        return s;
    }

    public List<Map<String, Object>> catStat(int year, int month, Long ledgerId) {
        return billMapper.expenseByCat(year, month, ledgerService.normalize(ledgerId));
    }

    public List<String> months(Long ledgerId) {
        return billMapper.selectDates(ledgerService.normalize(ledgerId)).stream()
                .map(d -> String.format("%04d-%02d", d.getYear(), d.getMonthValue()))
                .distinct()
                .collect(java.util.stream.Collectors.toList());
    }

    @Transactional
    public Bill create(BillForm form) {
        Bill bill = toBill(form);
        billMapper.insert(bill);
        return bill;
    }

    @Transactional
    public Bill update(Long id, BillForm form) {
        Bill exists = billMapper.selectById(id);
        if (exists == null) {
            throw new BizException("账单不存在或已删除");
        }
        Bill bill = toBill(form);
        bill.setId(id);
        billMapper.update(bill);
        return billMapper.selectById(id);
    }

    @Transactional
    public void delete(Long id) {
        if (billMapper.deleteById(id) == 0) {
            throw new BizException("账单不存在或已删除");
        }
    }

    /** 分类树：支出、收入两组；传了账本就只给它绑定的支出分类（没绑 = 全部） */
    public Map<String, List<CatGroup>> categories(Long ledgerId) {
        List<String> only = ledgerId == null ? null : ledgerMapper.selectCats(ledgerId);
        Map<String, List<CatGroup>> result = new LinkedHashMap<>();
        result.put("pay", group(pick(categoryMapper.selectByKind("pay"), only)));
        // 收入分类不跟着账本走：一本账记哪些花销由用户挑，收入口径保持一致
        result.put("inc", group(categoryMapper.selectByKind("inc")));
        return result;
    }

    private List<Category> pick(List<Category> rows, List<String> only) {
        if (only == null || only.isEmpty()) {
            return rows;
        }
        List<Category> out = new ArrayList<>();
        for (Category row : rows) {
            if (only.contains(row.getCatKey())) {
                out.add(row);
            }
        }
        return out;
    }

    private List<CatGroup> group(List<Category> rows) {
        Map<String, CatGroup> map = new LinkedHashMap<>();
        for (Category row : rows) {
            CatGroup g = map.computeIfAbsent(row.getCatKey(), k -> {
                CatGroup item = new CatGroup();
                item.setKey(row.getCatKey());
                item.setName(row.getCatName());
                return item;
            });
            g.getSubs().add(new CatGroup.Sub(row.getSubKey(), row.getSubName()));
        }
        return new ArrayList<>(map.values());
    }

    /**
     * 一句话解析：交给 AiParseRouter，配置 ai.provider=rule|llm。
     * 返回结构见 AiParseService，前端只认这套字段。
     */
    public Map<String, Object> parse(String text) {
        return aiParseRouter.parse(text);
    }

    /** 导出 CSV：带上 BOM，Excel 打开不乱码 */
    public String exportCsv(int year, int month, Long ledgerId) {
        List<Bill> rows = list(year, month, ledgerId);
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("日期,时间,收支,一级分类,二级分类,备注,金额,账户,标签,计入预算\n");
        for (Bill b : rows) {
            sb.append(csv(b.getBillDate() == null ? "" : b.getBillDate().toString())).append(',')
                    .append(csv(b.getBillTime())).append(',')
                    .append(b.getAmount() != null && b.getAmount().signum() > 0 ? "收入" : "支出").append(',')
                    .append(csv(b.getCatName())).append(',')
                    .append(csv(b.getSubName())).append(',')
                    .append(csv(b.getNote())).append(',')
                    .append(b.getAmount() == null ? "0" : b.getAmount().abs().toPlainString()).append(',')
                    .append(csv(b.getAccount())).append(',')
                    .append(csv(b.getTag())).append(',')
                    .append(b.getInBudget() != null && b.getInBudget() == 1 ? "是" : "否")
                    .append('\n');
        }
        return sb.toString();
    }

    /** 导入：逐条校验，一条坏的不影响其它条，最后回到成功/失败条数 */
    @Transactional
    public Map<String, Object> importBills(List<Map<String, Object>> rows, Long ledgerId) {
        int ok = 0;
        int unmatched = 0;
        int unmatchedLedger = 0;
        int tagsCreated = 0;
        boolean importedExplicitId = false;
        List<String> errors = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            throw new BizException("文件里没有可导入的账单");
        }
        /* 目标账本先校验一次：不存在就直接整批拒掉，不要一条条报错 */
        long fallbackLid = ledgerId == null ? ledgerService.normalize(null) : ledgerService.require(ledgerId);
        List<Ledger> ledgers = ledgerService.list();
        Map<Long, Long> ledgerById = new LinkedHashMap<>();
        Map<String, Long> ledgerByName = new LinkedHashMap<>();
        for (Ledger one : ledgers) {
            ledgerById.put(one.getId(), one.getId());
            if (one.getName() != null) ledgerByName.putIfAbsent(one.getName().trim(), one.getId());
        }
        Set<Long> seenIds = new HashSet<>();
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            try {
                Object rawLedgerId = row.get("ledgerId");
                Object rawLedgerName = row.get("ledgerName");
                Object legacyLedger = row.get("ledger");
                if (rawLedgerId == null && legacyLedger != null) {
                    String lv = str(legacyLedger);
                    if (!lv.isEmpty()) {
                        if (lv.matches("-?\\d+")) rawLedgerId = lv;
                        else if (rawLedgerName == null) rawLedgerName = lv;
                    }
                }
                boolean hasLedgerHint = !str(rawLedgerId).isEmpty() || !str(rawLedgerName).isEmpty();
                Long targetLedger = resolveLedger(rawLedgerId, rawLedgerName, ledgerById, ledgerByName);
                if (targetLedger == null) {
                    if (hasLedgerHint) unmatchedLedger++;
                    targetLedger = fallbackLid;
                }
                BillForm form = toForm(row, targetLedger);
                /* 账户名对不上账户表：不报错，按「不关联已有账户」存，单独计数给前端提示 */
                if (!str(row.get("account")).isEmpty() && form.getAccount() == null) unmatched++;
                Bill bill = toBill(form);
                Long billId = parseBillId(row.get("id"));
                if (billId != null) {
                    if (!seenIds.add(billId)) throw new BizException("账单 ID 重复：" + billId);
                    if (billMapper.selectById(billId) != null) throw new BizException("账单 ID 已存在：" + billId);
                    bill.setId(billId);
                }
                bill.setCreatedAt(parseCreatedAt(row.get("createdAt")));
                billMapper.insertImported(bill);
                if (billId != null) importedExplicitId = true;
                if (bill.getTag() != null && !bill.getTag().isEmpty()) {
                    tagsCreated += tagService.ensureFromBillTags(bill.getTag());
                }
                ok++;
            } catch (Exception e) {
                String msg = e.getMessage() == null ? "格式不对" : e.getMessage();
                errors.add("第 " + (i + 1) + " 条：" + msg);
                if (errors.size() >= 20) {
                    errors.add("……失败太多，先修前几条再导");
                    break;
                }
            }
        }
        if (importedExplicitId) syncBillIdentity();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", ok);
        result.put("fail", rows.size() - ok);
        result.put("unmatched", unmatched);
        result.put("unmatchedLedger", unmatchedLedger);
        result.put("tagsCreated", tagsCreated);
        result.put("errors", errors);
        return result;
    }

    private Long resolveLedger(Object rawId, Object rawName,
                               Map<Long, Long> byId, Map<String, Long> byName) {
        String sid = str(rawId);
        if (!sid.isEmpty()) {
            try {
                long id = new BigDecimal(sid).longValueExact();
                Long hit = byId.get(id);
                if (hit != null) return hit;
            } catch (Exception ignored) {
                // id 不是数字就当没匹配上，再看名称
            }
        }
        String name = str(rawName);
        if (!name.isEmpty()) return byName.get(name);
        return null;
    }

    private Long parseBillId(Object raw) {
        String s = str(raw);
        if (s.isEmpty()) return null;
        try {
            long id = new BigDecimal(s).longValueExact();
            if (id <= 0) throw new NumberFormatException();
            return id;
        } catch (Exception e) {
            throw new BizException("账单 ID 格式不对");
        }
    }

    private LocalDateTime parseCreatedAt(Object raw) {
        String s = str(raw);
        if (s.isEmpty()) return null;
        try {
            return LocalDateTime.parse(s);
        } catch (Exception ignored) {
            // 再试常见写法
        }
        try {
            return LocalDateTime.parse(s.replace(' ', 'T'));
        } catch (Exception ignored) {
            // 再试带时区或纯日期
        }
        try {
            return OffsetDateTime.parse(s).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        } catch (Exception ignored) {
            // 再试纯日期
        }
        try {
            return LocalDate.parse(s).atStartOfDay();
        } catch (Exception e) {
            throw new BizException("创建时间格式不对");
        }
    }

    /** 导入保留旧 id 后把自增序列推到 max(id)+1，避免 H2 里下一次正常记账撞号 */
    private void syncBillIdentity() {
        try {
            Long max = jdbc.queryForObject("SELECT COALESCE(MAX(id), 0) FROM bill", Long.class);
            long next = (max == null ? 0L : max) + 1;
            try (Connection conn = jdbc.getDataSource().getConnection()) {
                String db = String.valueOf(conn.getMetaData().getDatabaseProductName()).toLowerCase();
                if (db.contains("h2")) {
                    jdbc.execute("ALTER TABLE bill ALTER COLUMN id RESTART WITH " + next);
                } else if (db.contains("mysql")) {
                    jdbc.execute("ALTER TABLE bill AUTO_INCREMENT = " + next);
                }
            }
        } catch (Exception ignored) {
            // 序列推进失败不影响已导入数据，最坏情况只是之后自动 id 需要重试
        }
    }

    private BillForm toForm(Map<String, Object> row, long ledgerId) {
        BillForm f = new BillForm();
        String date = str(row.get("billDate"));
        if (date.isEmpty()) throw new BizException("缺日期");
        f.setBillDate(java.time.LocalDate.parse(date.length() > 10 ? date.substring(0, 10) : date));
        String time = str(row.get("billTime"));
        f.setBillTime(time.length() >= 5 ? time.substring(0, 5) : "12:00");
        String catKey = str(row.get("catKey"));
        if (catKey.isEmpty()) throw new BizException("缺一级分类");
        f.setCatKey(catKey);
        f.setCatName(str(row.get("catName")));
        f.setSubKey(str(row.get("subKey")));
        f.setSubName(str(row.get("subName")));
        f.setNote(str(row.get("note")));
        f.setAccount(verifiedAccount(str(row.get("account"))));
        f.setTag(normalizeTags(row.get("tag")));
        f.setPicture(str(row.get("picture")));
        BigDecimal amount;
        try {
            amount = new BigDecimal(str(row.get("amount")));
        } catch (NumberFormatException e) {
            throw new BizException("金额不是数字");
        }
        f.setAmount(amount.abs());
        /* 兼容两种写法：显式 expense 字段，或金额正负号 */
        Object exp = row.get("expense");
        boolean expense = exp != null ? Boolean.parseBoolean(String.valueOf(exp)) : amount.signum() <= 0;
        f.setExpense(expense);
        f.setInBudget(flag(row.get("inBudget"), true));
        f.setCountFlow(flag(row.get("countFlow"), true));
        f.setLedgerId(ledgerId);
        return f;
    }

    private boolean flag(Object raw, boolean def) {
        if (raw == null) return def;
        String s = String.valueOf(raw).trim();
        if (s.isEmpty()) return def;
        return !("false".equalsIgnoreCase(s) || "0".equals(s) || "否".equals(s));
    }

    private String normalizeTags(Object raw) {
        Set<String> set = new LinkedHashSet<>();
        collectTags(raw, set);
        return String.join(",", set);
    }

    private void collectTags(Object raw, Set<String> out) {
        if (raw == null) return;
        if (raw instanceof Iterable<?>) {
            for (Object one : (Iterable<?>) raw) collectTags(one, out);
            return;
        }
        for (String part : String.valueOf(raw).split(",")) {
            String t = part.trim();
            if (!t.isEmpty()) out.add(t);
        }
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }

    private String csv(String v) {
        if (v == null) return "";
        String s = v.replace("\"", "\"\"");
        return (s.contains(",") || s.contains("\"") || s.contains("\n")) ? "\"" + s + "\"" : s;
    }

    private Bill toBill(BillForm form) {
        Bill bill = new Bill();
        bill.setBillDate(form.getBillDate());
        bill.setBillTime(form.getBillTime() == null || form.getBillTime().isEmpty()
                ? java.time.LocalTime.now().toString().substring(0, 5)
                : form.getBillTime());
        bill.setCatKey(form.getCatKey());
        bill.setCatName(form.getCatName() == null ? form.getCatKey() : form.getCatName());
        bill.setSubKey(form.getSubKey());
        bill.setSubName(form.getSubName());
        bill.setNote(form.getNote());
        bill.setAccount(verifiedAccount(form.getAccount()));
        BigDecimal amount = form.getAmount() == null ? BigDecimal.ZERO : form.getAmount();
        bill.setAmount(form.isExpense() ? amount.abs().negate() : amount.abs());
        bill.setInBudget(Boolean.FALSE.equals(form.getInBudget()) ? 0 : 1);
        bill.setPicture(form.getPicture() == null || form.getPicture().isEmpty()
                ? null : form.getPicture());
        /* 记账是写操作：账本传了就必须存在，别把一笔账落到默认账本上 */
        bill.setLedgerId(form.getLedgerId() == null
                ? ledgerService.normalize(null)
                : ledgerService.require(form.getLedgerId()));
        bill.setTag(form.getTag() == null || form.getTag().isEmpty() ? null : form.getTag());
        bill.setReimb(Boolean.TRUE.equals(form.getReimb()) ? 1 : 0);
        bill.setCountFlow(Boolean.FALSE.equals(form.getCountFlow()) ? 0 : 1);
        return bill;
    }

    private BigDecimal scale(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 账户名必须能在账户表里精确对上，对不上就和「不关联已有账户」一样存 null。
     * 账单只存名字，一旦写进陌生名字就会变成孤儿：详情能显示，但找不到账户、没图标、不进余额。
     */
    private String verifiedAccount(String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) return null;
        return accountMapper.countByName(n) > 0 ? n : null;
    }
}
