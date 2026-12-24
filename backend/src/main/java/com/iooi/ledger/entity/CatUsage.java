package com.iooi.ledger.entity;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 一个一级分类在预算页里的一行：分类键、名字、本月已用。
 * 不是表，是查询聚合结果的载体（H2 会把别名转成大写，走 Map 取不到，所以才落成对象）。
 */
@Data
public class CatUsage {
    private String catKey;
    private String catName;
    private BigDecimal used;
}
