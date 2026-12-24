package com.iooi.ledger.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class MonthSummary {

    private int year;
    private int month;
    private BigDecimal income;
    private BigDecimal expense;
    private BigDecimal net;
    private int count;
    /** 月预算，演示固定 3000 */
    private BigDecimal budget;
    private BigDecimal budgetLeft;
    /** 已过天数 */
    private int daysPassed;
    /** 日均支出 */
    private BigDecimal dailyAvg;
}
