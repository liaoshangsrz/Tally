package com.iooi.ledger.controller;

import com.iooi.ledger.common.R;
import com.iooi.ledger.dto.LedgerForm;
import com.iooi.ledger.entity.Ledger;
import com.iooi.ledger.service.LedgerService;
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
@RequestMapping("/api/ledgers")
@RequiredArgsConstructor
public class LedgerController {

    private final LedgerService ledgerService;

    @GetMapping
    public R<List<Ledger>> list() {
        return R.ok(ledgerService.list());
    }

    @PostMapping
    public R<Ledger> create(@RequestBody LedgerForm form) {
        return R.ok(ledgerService.create(form));
    }

    @PutMapping("/{id}")
    public R<Ledger> update(@PathVariable Long id, @RequestBody LedgerForm form) {
        return R.ok(ledgerService.update(id, form));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        ledgerService.delete(id);
        return R.ok();
    }
}
