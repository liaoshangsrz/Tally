package com.iooi.ledger.entity;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 分类预算：一本账 + 一个一级分类 -> 每月预算。
 */
@Data
public class CatBudget {

    private Long id;


    /** 数据归属的用户，由 Mapper 从登录态自动填，不信任前端传值 */

    private Long userId;
    private Long ledgerId;
    private String catKey;
    private BigDecimal amount;
}
