package com.iooi.ledger.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 账本：账单挂在一个账本下，切换账本等于换一套账。
 */
@Data
public class Ledger {

    private Long id;


    /** 数据归属的用户，由 Mapper 从登录态自动填，不信任前端传值 */

    private Long userId;

    private String name;

    /** 这本账的月预算 */
    private BigDecimal budget;

    /** 图标名，前端取 /icons/books/{icon}.png */
    private String icon;

    private LocalDateTime createdAt;

    /** 这本账能用的分类（一级 key），空 = 全部可用。不落库，查询时补上 */
    private List<String> cats = new ArrayList<>();
}
