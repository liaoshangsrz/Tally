package com.iooi.ledger.service;

import com.iooi.ledger.auth.UserContext;
import com.iooi.ledger.common.BizException;
import com.iooi.ledger.dto.BillForm;
import com.iooi.ledger.entity.Account;
import com.iooi.ledger.entity.Bill;
import com.iooi.ledger.entity.Sched;
import com.iooi.ledger.mapper.AccountMapper;
import com.iooi.ledger.mapper.BillMapper;
import com.iooi.ledger.mapper.SchedMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ScheduleService {

    private static final Logger log = LoggerFactory.getLogger(ScheduleService.class);
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private final SchedMapper schedMapper;
    private final BillService billService;
    private final AccountMapper accountMapper;

    public List<Sched> list() {
        List<Sched> list = schedMapper.selectAll();
        Set<String> names = accountMapper.selectAll().stream()
                .map(Account::getName)
                .collect(Collectors.toSet());
        for (Sched s : list) {
            if (s.getAccount() != null && !names.contains(s.getAccount())) {
                s.setAccount(null);
            }
        }
        return list;
    }

    @Transactional
    public Sched create(Sched form) {
        validate(form);
        Sched s = new Sched();
        copy(form, s);
        s.setLastRun(null);
        schedMapper.insert(s);
        return s;
    }

    @Transactional
    public Sched update(Long id, Sched form) {
        Sched old = schedMapper.selectById(id);
        if (old == null) throw new BizException("规则不存在或已删除");
        validate(form);
        Sched s = new Sched();
        s.setId(id);
        copy(form, s);
        schedMapper.update(s);
        return schedMapper.selectById(id);
    }

    @Transactional
    public void remove(Long id) {
        if (schedMapper.deleteById(id) == 0) throw new BizException("规则不存在或已删除");
    }

    /** 立即执行一次：不管日期到没到，先记一笔再说 */
    @Transactional
    public Bill runOnce(Long id) {
        Sched s = schedMapper.selectById(id);
        if (s == null) throw new BizException("规则不存在或已删除");
        Bill bill = write(s);
        schedMapper.markRun(id, LocalDate.now().toString().substring(0, 7));
        return bill;
    }

    /**
     * 每天 00:05 跑一次：把所有用户当天到期的规则都跑一遍，同一月份不重复生成。
     * 任务自己是没有登录态的，所以每条规则都按它自己的 user_id 切一次身份，
     * 否则写出来的账单没有归属，或者落到别人账上。
     */
    @Scheduled(cron = "0 5 0 * * *")
    public void daily() {
        String month = LocalDate.now().toString().substring(0, 7);
        int day = LocalDate.now().getDayOfMonth();
        for (Sched s : schedMapper.selectEnabledAll()) {
            if (s.getDayOfMonth() == null || s.getDayOfMonth() != day) continue;
            if (month.equals(s.getLastRun())) continue;
            if (s.getUserId() == null) continue;
            try {
                UserContext.runAs(s.getUserId(), () -> {
                    write(s);
                    schedMapper.markRun(s.getId(), month);
                });
                log.info("定时记账已生成：用户 {} / {} {} 元", s.getUserId(), s.getName(), s.getAmount());
            } catch (Exception e) {
                log.warn("定时记账失败：{} - {}", s.getName(), e.getMessage());
            }
        }
    }

    private Bill write(Sched s) {
        BillForm form = new BillForm();
        form.setBillDate(LocalDate.now());
        form.setBillTime(LocalTime.now().format(HM));
        form.setCatKey(s.getCatKey());
        form.setCatName(s.getCatName());
        form.setSubKey(s.getSubKey());
        form.setSubName(s.getSubName());
        form.setNote(s.getName() == null ? s.getSubName() : s.getName());
        form.setAmount(s.getAmount() == null ? BigDecimal.ZERO : s.getAmount());
        form.setExpense(s.getExpense() == null || s.getExpense() == 1);
        form.setAccount(s.getAccount());
        form.setLedgerId(s.getLedgerId());
        return billService.create(form);
    }

    private void validate(Sched form) {
        if (form.getCatKey() == null || form.getCatKey().trim().isEmpty()) throw new BizException("先选一个分类");
        if (form.getAmount() == null || form.getAmount().signum() <= 0) throw new BizException("金额要大于 0");
        Integer d = form.getDayOfMonth();
        if (d == null || d < 1 || d > 28) throw new BizException("每月几号只能填 1–28");
    }

    private void copy(Sched from, Sched to) {
        to.setName(from.getName() == null || from.getName().trim().isEmpty()
                ? (from.getSubName() == null ? from.getCatName() : from.getSubName())
                : from.getName().trim());
        to.setCatKey(from.getCatKey());
        to.setCatName(from.getCatName() == null ? from.getCatKey() : from.getCatName());
        to.setSubKey(from.getSubKey());
        to.setSubName(from.getSubName());
        to.setAmount(from.getAmount().setScale(2, RoundingMode.HALF_UP));
        to.setExpense(from.getExpense() == null || from.getExpense() == 1 ? 1 : 0);
        to.setAccount(from.getAccount() == null || from.getAccount().trim().isEmpty() ? "微信" : from.getAccount().trim());
        to.setDayOfMonth(from.getDayOfMonth());
        to.setEnabled(from.getEnabled() == null ? 1 : (from.getEnabled() == 0 ? 0 : 1));
        to.setLedgerId(from.getLedgerId() == null ? 1L : from.getLedgerId());
    }
}
