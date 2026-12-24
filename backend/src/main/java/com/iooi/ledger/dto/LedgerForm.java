package com.iooi.ledger.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 新建/编辑账本的表单：图标、名字、月预算、可用分类、分类预算。
 */
@Data
public class LedgerForm {

    private String name;

    private String icon;

    private BigDecimal budget;

    /** 一级分类 key 列表；null = 这次不动分类，空列表 = 全部分类 */
    private List<String> cats;

    /** 分类预算；null = 这次不动，空列表 = 清空 */
    private List<CatBudgetForm> catBudgets;

    @Data
    public static class CatBudgetForm {

        private String catKey;

        private BigDecimal amount;
    }
}
