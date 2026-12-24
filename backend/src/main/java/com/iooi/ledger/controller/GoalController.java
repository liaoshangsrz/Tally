package com.iooi.ledger.controller;

import com.iooi.ledger.common.R;
import com.iooi.ledger.entity.Goal;
import com.iooi.ledger.service.GoalService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/goals")
@RequiredArgsConstructor
public class GoalController {

    private final GoalService goalService;

    @GetMapping
    public R<List<Goal>> list() {
        return R.ok(goalService.list());
    }

    @PostMapping
    public R<Goal> create(@RequestBody Goal goal) {
        return R.ok(goalService.create(goal));
    }

    @PutMapping("/{id}")
    public R<Goal> update(@PathVariable Long id, @RequestBody Goal goal) {
        return R.ok(goalService.update(id, goal));
    }

    /** 存入 / 取出：正数存、负数取 */
    @PostMapping("/{id}/deposit")
    public R<Goal> deposit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Object v = body == null ? null : body.get("amount");
        BigDecimal amount = v == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(v));
        return R.ok(goalService.deposit(id, amount));
    }

    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        goalService.remove(id);
        return R.ok();
    }
}
