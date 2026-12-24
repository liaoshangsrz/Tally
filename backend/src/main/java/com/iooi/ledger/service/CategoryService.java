package com.iooi.ledger.service;

import com.iooi.ledger.common.BizException;
import com.iooi.ledger.entity.Category;
import com.iooi.ledger.mapper.BillMapper;
import com.iooi.ledger.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final BillMapper billMapper;

    /** 新建二级分类：subKey 没给就按一级 key + 时间戳拼一个，前端拿它当图标名 */
    @Transactional
    public Category addSub(Category form) {
        String catKey = trim(form.getCatKey());
        String catName = trim(form.getCatName());
        String name = trim(form.getSubName());
        if (catKey.isEmpty()) throw new BizException("先选一级分类");
        if (name.isEmpty()) throw new BizException("二级分类名不能为空");
        if (name.length() > 8) throw new BizException("名字最多 8 个字");
        String subKey = trim(form.getSubKey());
        if (subKey.isEmpty()) subKey = catKey + "_c" + (System.currentTimeMillis() % 100000);
        if (categoryMapper.selectBySubKey(subKey) != null) throw new BizException("这个二级分类已经存在了");
        String kind = "inc".equals(form.getKind()) ? "inc" : "pay";

        Category c = new Category();
        c.setCatKey(catKey);
        c.setCatName(catName.isEmpty() ? catKey : catName);
        c.setSubKey(subKey);
        c.setSubName(name);
        c.setKind(kind);
        c.setSortNo(categoryMapper.maxSort(catKey) + 1);
        categoryMapper.insert(c);
        return c;
    }

    /** 改名：分类表和历史账单一起改，明细里不会出现新旧两个名字 */
    @Transactional
    public void rename(String subKey, String subName) {
        Category c = categoryMapper.selectBySubKey(subKey);
        if (c == null) throw new BizException("分类不存在或已删除");
        String name = trim(subName);
        if (name.isEmpty()) throw new BizException("名字不能为空");
        if (name.length() > 8) throw new BizException("名字最多 8 个字");
        categoryMapper.updateName(subKey, name);
        billMapper.renameSub(subKey, name);
    }

    /** 删除：有账单在用就不让删，避免明细里出现空白分类 */
    @Transactional
    public void remove(String subKey) {
        Category c = categoryMapper.selectBySubKey(subKey);
        if (c == null) throw new BizException("分类不存在或已删除");
        int used = billMapper.countBySubKey(subKey);
        if (used > 0) throw new BizException("该分类下还有 " + used + " 笔账单，请先删除全部账单后再删除分类");
        categoryMapper.deleteBySubKey(subKey);
    }

    public List<Category> byKind(String kind) {
        return categoryMapper.selectByKind("inc".equals(kind) ? "inc" : "pay");
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
