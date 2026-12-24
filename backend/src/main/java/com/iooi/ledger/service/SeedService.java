package com.iooi.ledger.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Random;

/**
 * 开号时给用户铺初始数据。
 * 真实注册只铺「总账本 + 一份分类模板」，剩下全靠自己记；
 * 演示账号多铺几本账、几个账户和三个月的流水，点进去就能看到图表有东西。
 */
@Service
public class SeedService {

    private final JdbcTemplate jdbc;

    public SeedService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 新用户：一本总账本，再按模板复制一份分类，之后各改各的 */
    @Transactional
    public long initUser(long uid) {
        jdbc.update("INSERT INTO ledger(user_id, name, budget, icon) VALUES(?,?,?,?)",
                uid, "总账本", new BigDecimal("3000"), "bk_main");
        Long ledgerId = jdbc.queryForObject(
                "SELECT MAX(id) FROM ledger WHERE user_id = ?", Long.class, uid);
        jdbc.update("INSERT INTO category(user_id, cat_key, cat_name, sub_key, sub_name, kind, sort_no) "
                + "SELECT ?, cat_key, cat_name, sub_key, sub_name, kind, sort_no FROM category_seed", uid);
        jdbc.update("INSERT INTO user_setting(user_id, k, v) VALUES(?,?,?)", uid, "budget", "3000");
        return ledgerId == null ? 0L : ledgerId;
    }

    /** 演示账号：两本账、三个账户、三个标签、近三个月的日常流水 */
    @Transactional
    public long seedDemo(long uid) {
        long main = initUser(uid);

        jdbc.update("INSERT INTO ledger(user_id, name, budget, icon) VALUES(?,?,?,?)",
                uid, "旅行账本", new BigDecimal("2000"), "bk_travel");
        Long travel = jdbc.queryForObject("SELECT MAX(id) FROM ledger WHERE user_id = ?", Long.class, uid);
        LocalDate today = LocalDate.now();

        /* 演示账本的分类预算，首页预算卡和预算管理页读的都是这三条 */
        jdbc.update("INSERT INTO budget_cat(user_id, ledger_id, cat_key, amount) VALUES(?,?,?,?)",
                uid, main, "canyin", new BigDecimal("800.00"));
        jdbc.update("INSERT INTO budget_cat(user_id, ledger_id, cat_key, amount) VALUES(?,?,?,?)",
                uid, main, "gouwu", new BigDecimal("500.00"));
        jdbc.update("INSERT INTO budget_cat(user_id, ledger_id, cat_key, amount) VALUES(?,?,?,?)",
                uid, main, "jiaotong", new BigDecimal("300.00"));

        jdbc.update("INSERT INTO account(user_id, name, type, category, icon, liability, starred, open_balance, sort_no) "
                + "VALUES(?,?,?,?,?,?,?,?,?)", uid, "微信零钱", "wechat", "fund", "wechat", 0, 1, new BigDecimal("1860.50"), 1);
        jdbc.update("INSERT INTO account(user_id, name, type, category, icon, liability, starred, open_balance, sort_no) "
                + "VALUES(?,?,?,?,?,?,?,?,?)", uid, "招商银行", "bank", "fund", "cmb", 0, 1, new BigDecimal("12480.00"), 2);
        jdbc.update("INSERT INTO account(user_id, name, type, category, icon, liability, starred, open_balance, sort_no) "
                + "VALUES(?,?,?,?,?,?,?,?,?)", uid, "支付宝", "alipay", "fund", "alipay", 0, 0, new BigDecimal("320.00"), 3);

        jdbc.update("INSERT INTO tag(user_id, name, color) VALUES(?,?,?)", uid, "可报销", "#F0A93B");
        jdbc.update("INSERT INTO tag(user_id, name, color) VALUES(?,?,?)", uid, "必要支出", "#7B6CF6");
        jdbc.update("INSERT INTO tag(user_id, name, color) VALUES(?,?,?)", uid, "冲动消费", "#E5687A");

        jdbc.update("INSERT INTO goal(user_id, name, target, saved, deadline) VALUES(?,?,?,?,?)",
                uid, "寒假回家机票", new BigDecimal("1500"), new BigDecimal("520"),
                java.sql.Date.valueOf(today.plusDays(25)));
        jdbc.update("INSERT INTO goal(user_id, name, target, saved, deadline) VALUES(?,?,?,?,?)",
                uid, "换台显示器", new BigDecimal("1200"), new BigDecimal("240"),
                java.sql.Date.valueOf(today.plusDays(70)));

        jdbc.update("INSERT INTO sched(user_id, name, cat_key, cat_name, sub_key, sub_name, amount, expense, account, "
                + "day_of_month, enabled, ledger_id, last_run) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",
                uid, "房租", "zhufang", "住房", "zhufang_zufang", "房租房贷", new BigDecimal("1200"),
                1, "招商银行", 5, 1, main, null);

        List<String> pay = jdbc.query(
                "SELECT sub_key FROM category WHERE user_id = ? AND kind = 'pay' ORDER BY sort_no",
                (rs, i) -> rs.getString(1), uid);
        List<String[]> payInfo = jdbc.query(
                "SELECT cat_key, cat_name, sub_key, sub_name FROM category WHERE user_id = ? AND kind = 'pay' ORDER BY sort_no",
                (rs, i) -> new String[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)}, uid);
        List<String[]> incInfo = jdbc.query(
                "SELECT cat_key, cat_name, sub_key, sub_name FROM category WHERE user_id = ? AND kind = 'inc' ORDER BY sort_no",
                (rs, i) -> new String[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)}, uid);
        if (payInfo.isEmpty()) {
            return main;
        }

        Random rnd = new Random(20261214L);
        String[] accounts = {"微信零钱", "支付宝", "招商银行"};

        /* 近 90 天的日常流水：每天 0 到 2 笔，最近两天保证有记录，不会看着像停更 */
        for (int back = 89; back >= 0; back--) {
            LocalDate day = today.minusDays(back);
            int roll = rnd.nextInt(100);
            int n = roll < 22 ? 0 : (roll < 84 ? 1 : 2);
            if (back <= 1 && n == 0) n = 1;
            for (int k = 0; k < n; k++) {
                String[] sub = payInfo.get(rnd.nextInt(payInfo.size()));
                writeBill(uid, main, day, sub,
                        amountFor(sub[0], rnd).negate(),
                        accounts[rnd.nextInt(accounts.length)], 1, 0);
            }
        }

        /* 每月 10 号一笔工资，让收入曲线也有内容 */
        for (int m = 0; m < 3; m++) {
            LocalDate payday = today.withDayOfMonth(10).minusMonths(m);
            if (payday.isAfter(today)) continue;
            String[] inc = incInfo.isEmpty() ? new String[]{"gongzi", "工资", "gongzi_xin", "工资"}
                    : incInfo.get(rnd.nextInt(incInfo.size()));
            writeBill(uid, main, payday, inc, new BigDecimal("8462.50"),
                    "招商银行", 1, 0);
        }

        /* 旅行账本：几笔出行记录 */
        if (travel != null) {
            writeBill(uid, travel, today.minusDays(40), new String[]{"jiaotong", "交通", "jiaotong_huoche", "火车"},
                    new BigDecimal("-326.50"), "招商银行", 1, 0);
            writeBill(uid, travel, today.minusDays(39), new String[]{"canyin", "餐饮", "canyin_huoguo", "火锅"},
                    new BigDecimal("-178.60"), "微信零钱", 1, 0);
            writeBill(uid, travel, today.minusDays(38), new String[]{"canyin", "餐饮", "canyin_naicha", "奶茶"},
                    new BigDecimal("-23.50"), "微信零钱", 1, 0);
        }

        return main;
    }

    private void writeBill(long uid, long ledgerId, LocalDate day, String[] sub, BigDecimal amount,
                           String account, int inBudget, int reimb) {
        int hour = 8 + Math.abs(day.getDayOfMonth() * 7 % 14);
        int minute = Math.abs(day.getDayOfMonth() * 13 % 60);
        /* 今天的记录不能落到未来：按当前时刻往前推一段，保证最新一笔不晚于现在 */
        if (day.equals(LocalDate.now())) {
            LocalTime now = LocalTime.now();
            int cur = now.getHour() * 60 + now.getMinute();
            int back = 18 + Math.abs(day.getDayOfMonth() * 11) % 72;
            int t = Math.max(0, cur - back);
            hour = t / 60;
            minute = t % 60;
        }
        String time = String.format("%02d:%02d", hour, minute);
        jdbc.update("INSERT INTO bill(user_id, ledger_id, bill_date, bill_time, cat_key, cat_name, sub_key, sub_name, "
                        + "note, amount, account, in_budget, reimb, count_flow) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,0)",
                uid, ledgerId, java.sql.Date.valueOf(day), time, sub[0], sub[1], sub[2], sub[3],
                null, amount, account, inBudget, reimb);
    }

    /** 不同大类给不同价位，账单看起来才像真的 */
    private BigDecimal amountFor(String catKey, Random rnd) {
        double v;
        switch (catKey == null ? "" : catKey) {
            case "canyin":
                v = 8 + rnd.nextInt(52);
                break;
            case "jiaotong":
                v = 3 + rnd.nextInt(37);
                break;
            case "gouwu":
                v = 29 + rnd.nextInt(360);
                break;
            case "juzhu":
                v = 40 + rnd.nextInt(260);
                break;
            case "yule":
                v = 15 + rnd.nextInt(120);
                break;
            default:
                v = 10 + rnd.nextInt(180);
        }
        double cents = (1 + rnd.nextInt(99)) / 100.0;
        return BigDecimal.valueOf(v + cents).setScale(2, RoundingMode.HALF_UP);
    }
}