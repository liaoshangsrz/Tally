package com.iooi.ledger.controller;

import com.iooi.ledger.common.R;
import com.iooi.ledger.entity.Account;
import com.iooi.ledger.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @GetMapping
    public R<Map<String, Object>> list(@RequestParam(required = false) Long ledger) {
        return R.ok(accountService.list(ledger));
    }

    @PostMapping
    public R<Account> create(@RequestBody Account account) {
        return R.ok(accountService.create(account));
    }

    @PutMapping("/{id}")
    public R<Account> update(@PathVariable Long id, @RequestBody Account account) {
        return R.ok(accountService.update(id, account));
    }

    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        accountService.remove(id);
        return R.ok();
    }
}
