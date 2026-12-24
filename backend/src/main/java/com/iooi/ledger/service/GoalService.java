package com.iooi.ledger.service;

import com.iooi.ledger.common.BizException;
import com.iooi.ledger.entity.Goal;
import com.iooi.ledger.mapper.GoalMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GoalService {

    private final GoalMapper goalMapper;

    public List<Goal> list() {
        return goalMapper.selectAll();
    }

    @Transactional
    public Goal create(Goal form) {
        String name = trim(form.getName());
        if (name.isEmpty()) throw new BizException("目标名字不能为空");
        if (form.getTarget() == null || form.getTarget().signum() <= 0) throw new BizException("目标金额要大于 0");
        Goal g = new Goal();
        g.setName(name);
        g.setTarget(scale(form.getTarget()));
        g.setSaved(scale(form.getSaved() == null ? BigDecimal.ZERO : form.getSaved()));
        g.setDeadline(form.getDeadline());
        goalMapper.insert(g);
        return g;
    }

    @Transactional
    public Goal update(Long id, Goal form) {
        Goal old = require(id);
        String name = trim(form.getName());
        if (name.isEmpty()) throw new BizException("目标名字不能为空");
        if (form.getTarget() == null || form.getTarget().signum() <= 0) throw new BizException("目标金额要大于 0");
        Goal g = new Goal();
        g.setId(id);
        g.setName(name);
        g.setTarget(scale(form.getTarget()));
        g.setSaved(scale(form.getSaved() == null ? old.getSaved() : form.getSaved()));
        g.setDeadline(form.getDeadline());
        goalMapper.update(g);
        return g;
    }

    /** 存入一笔（负数就是取出），累到 saved 上 */
    @Transactional
    public Goal deposit(Long id, BigDecimal amount) {
        Goal old = require(id);
        if (amount == null || amount.signum() == 0) throw new BizException("存入金额不能为 0");
        BigDecimal next = old.getSaved().add(amount);
        if (next.signum() < 0) next = BigDecimal.ZERO;
        goalMapper.updateSaved(id, scale(next));
        old.setSaved(scale(next));
        return old;
    }

    @Transactional
    public void remove(Long id) {
        require(id);
        goalMapper.deleteById(id);
    }

    private Goal require(Long id) {
        Goal g = goalMapper.selectById(id);
        if (g == null) throw new BizException("攒钱目标不存在或已删除");
        return g;
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private BigDecimal scale(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v.setScale(2, RoundingMode.HALF_UP);
    }
}
