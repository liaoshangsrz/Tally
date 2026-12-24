package com.iooi.ledger.controller;

import com.iooi.ledger.common.R;
import com.iooi.ledger.dto.CatGroup;
import com.iooi.ledger.entity.Category;
import com.iooi.ledger.service.BillService;
import com.iooi.ledger.service.CategoryService;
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

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final BillService billService;
    private final CategoryService categoryService;

    @GetMapping
    public R<Map<String, List<CatGroup>>> tree(@RequestParam(required = false) Long ledger) {
        return R.ok(billService.categories(ledger));
    }

    @PostMapping
    public R<Category> add(@RequestBody Category form) {
        return R.ok(categoryService.addSub(form));
    }

    @PutMapping("/{subKey}")
    public R<Void> rename(@PathVariable String subKey, @RequestBody Map<String, String> body) {
        categoryService.rename(subKey, body.get("subName"));
        return R.ok();
    }

    @DeleteMapping("/{subKey}")
    public R<Void> remove(@PathVariable String subKey) {
        categoryService.remove(subKey);
        return R.ok();
    }
}
