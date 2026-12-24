package com.iooi.ledger.service;

import com.iooi.ledger.common.BizException;
import com.iooi.ledger.entity.Bill;
import com.iooi.ledger.entity.Tag;
import com.iooi.ledger.mapper.BillMapper;
import com.iooi.ledger.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TagService {

    private final TagMapper tagMapper;
    private final BillMapper billMapper;

    public List<Tag> list() {
        return tagMapper.selectAll();
    }

    @Transactional
    public Tag create(Tag form) {
        String name = trim(form.getName());
        if (name.isEmpty()) throw new BizException("标签名不能为空");
        if (name.contains(",")) throw new BizException("标签名不能包含英文逗号");
        if (name.length() > 8) throw new BizException("标签名最多 8 个字");
        if (tagMapper.selectByName(name) != null) throw new BizException("已经有同名标签了");
        Tag tag = new Tag();
        tag.setName(name);
        tag.setColor(color(form.getColor()));
        tagMapper.insert(tag);
        return tag;
    }

    /** 导入账单时补建不存在的标签；超过长度限制的仍保留在账单文本里，不建管理项 */
    @Transactional
    public int ensureFromBillTags(String raw) {
        if (raw == null || raw.trim().isEmpty()) return 0;
        int created = 0;
        for (String item : raw.split(",")) {
            String name = item.trim();
            if (name.isEmpty() || name.length() > 8) continue;
            if (tagMapper.selectByName(name) != null) continue;
            Tag tag = new Tag();
            tag.setName(name);
            tag.setColor("#7B6CF6");
            tagMapper.insert(tag);
            created++;
        }
        return created;
    }

    @Transactional
    public Tag update(Long id, Tag form) {
        Tag old = require(id);
        String name = trim(form.getName());
        if (name.isEmpty()) throw new BizException("标签名不能为空");
        if (name.contains(",")) throw new BizException("标签名不能包含英文逗号");
        if (name.length() > 8) throw new BizException("标签名最多 8 个字");
        Tag same = tagMapper.selectByName(name);
        if (same != null && !same.getId().equals(id)) throw new BizException("已经有同名标签了");
        if (!name.equals(old.getName())) renameTagInBills(old.getName(), name);
        Tag tag = new Tag();
        tag.setId(id);
        tag.setName(name);
        tag.setColor(color(form.getColor()));
        tagMapper.update(tag);
        return tag;
    }

    @Transactional
    public void remove(Long id) {
        Tag old = require(id);
        /* 账单上的引用一起清掉，免得留下点不出来的标签 */
        clearTagInBills(old.getName());
        tagMapper.deleteById(id);
    }

    private void renameTagInBills(String from, String to) {
        for (Bill bill : billMapper.selectByTag(from)) {
            List<String> next = new ArrayList<>();
            for (String t : splitTags(bill.getTag())) {
                String v = t.equals(from) ? to : t;
                if (!next.contains(v)) next.add(v);
            }
            billMapper.updateTagById(bill.getId(), String.join(",", next));
        }
    }

    private void clearTagInBills(String name) {
        for (Bill bill : billMapper.selectByTag(name)) {
            List<String> next = new ArrayList<>();
            for (String t : splitTags(bill.getTag())) {
                if (!t.equals(name)) next.add(t);
            }
            billMapper.updateTagById(bill.getId(), next.isEmpty() ? null : String.join(",", next));
        }
    }

    private List<String> splitTags(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null) return out;
        for (String s : raw.split(",")) {
            String t = s.trim();
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    private Tag require(Long id) {
        Tag tag = tagMapper.selectAll().stream()
                .filter(t -> t.getId().equals(id))
                .findFirst()
                .orElse(null);
        if (tag == null) throw new BizException("标签不存在或已删除");
        return tag;
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private String color(String c) {
        return c == null || c.trim().isEmpty() ? "#7B6CF6" : c.trim();
    }
}
