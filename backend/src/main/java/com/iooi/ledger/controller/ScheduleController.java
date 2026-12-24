package com.iooi.ledger.controller;

import com.iooi.ledger.common.R;
import com.iooi.ledger.entity.Bill;
import com.iooi.ledger.entity.Sched;
import com.iooi.ledger.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @GetMapping
    public R<List<Sched>> list() {
        return R.ok(scheduleService.list());
    }

    @PostMapping
    public R<Sched> create(@RequestBody Sched sched) {
        return R.ok(scheduleService.create(sched));
    }

    @PutMapping("/{id}")
    public R<Sched> update(@PathVariable Long id, @RequestBody Sched sched) {
        return R.ok(scheduleService.update(id, sched));
    }

    /** 立即执行一次，用来演示「定时」这件事真的会生成账单 */
    @PostMapping("/{id}/run")
    public R<Bill> run(@PathVariable Long id) {
        return R.ok(scheduleService.runOnce(id));
    }

    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        scheduleService.remove(id);
        return R.ok();
    }
}
