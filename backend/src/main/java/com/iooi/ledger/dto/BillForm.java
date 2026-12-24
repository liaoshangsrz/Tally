package com.iooi.ledger.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 新增 / 编辑账单的入参。
 */
@Data
public class BillForm {

    @NotNull(message = "请选择发生日期")
    private LocalDate billDate;

    /** HH:mm */
    private String billTime;

    @NotBlank(message = "请选择分类")
    private String catKey;

    private String catName;

    private String subKey;

    private String subName;

    @NotNull(message = "请填写金额")
    @DecimalMin(value = "0.01", message = "金额必须大于 0")
    private BigDecimal amount;

    /** true=支出，接口内部会转成负数存库 */
    private boolean expense = true;

    private String note;

    private String account;

    /** 这笔钱算不算进月预算，默认算 */
    private Boolean inBudget = Boolean.TRUE;

    /** 配图 dataURL，传空字符串表示清空 */
    private String picture;

    /** 记到哪个账本，不传就记到默认账本 */
    private Long ledgerId;

    /** 标签，可空 */
    private String tag;

    /** 可报销 */
    private Boolean reimb = Boolean.FALSE;

    /** 计入收支，默认计入 */
    private Boolean countFlow = Boolean.TRUE;
}
