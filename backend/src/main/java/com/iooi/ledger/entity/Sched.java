package com.iooi.ledger.entity;

import lombok.Data;

import java.math.BigDecimal;

/** 定时记账规则：每月 day_of_month 号自动生成一笔 */
@Data
public class Sched {

    private Long id;


    /** 数据归属的用户，由 Mapper 从登录态自动填，不信任前端传值 */

    private Long userId;
    private String name;
    private String catKey;
    private String catName;
    private String subKey;
    private String subName;
    private BigDecimal amount;
    /** 1 支出 / 0 收入 */
    private Integer expense;
    private String account;
    private Integer dayOfMonth;
    private Integer enabled;
    private Long ledgerId;
    /** 最后自动生成的月份 yyyy-MM */
    private String lastRun;
}
