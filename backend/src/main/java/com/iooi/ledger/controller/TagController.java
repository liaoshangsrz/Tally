package com.iooi.ledger.controller;

import com.iooi.ledger.common.R;
import com.iooi.ledger.entity.Tag;
import com.iooi.ledger.service.TagService;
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
@RequestMapping("/api/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    @GetMapping
    public R<List<Tag>> list() {
        return R.ok(tagService.list());
    }

    @PostMapping
    public R<Tag> create(@RequestBody Tag tag) {
        return R.ok(tagService.create(tag));
    }

    @PutMapping("/{id}")
    public R<Tag> update(@PathVariable Long id, @RequestBody Tag tag) {
        return R.ok(tagService.update(id, tag));
    }

    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        tagService.remove(id);
        return R.ok();
    }
}
