package com.iooi.ledger.entity;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 预算页的「分类预算」一行：一级分类 + 该分类设定的月预算。
 * 只用于接口出参，不落库。
 */
@Data
public class CatBudgetRow {
    private String catKey;
    private String catName;
    private Integer sortNo;
    private BigDecimal budget;
    private BigDecimal used;
}
