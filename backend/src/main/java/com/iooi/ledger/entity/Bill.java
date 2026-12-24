package com.iooi.ledger.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class Bill {

    private Long id;


    /** 数据归属的用户，由 Mapper 从登录态自动填，不信任前端传值 */

    private Long userId;

    /** 所属账本，默认 1 */
    private Long ledgerId;

    /** 发生日期 */
    private LocalDate billDate;

    /** 发生时间，HH:mm */
    private String billTime;

    /** 一级分类 key，对应图标文件名 */
    private String catKey;

    private String catName;

    /** 二级分类 key */
    private String subKey;

    private String subName;

    private String note;

    /** 正数收入、负数支出 */
    private BigDecimal amount;

    private String account;

    /** 1 计入预算，0 不计入 */
    private Integer inBudget;

    /** 配图，dataURL（前端已压缩），可为空 */
    private String picture;

    /** 标签，可空 */
    private String tag;

    /** 1 可报销 */
    private Integer reimb;

    /** 1 计入收支，0 不计入 */
    private Integer countFlow;

    private LocalDateTime createdAt;
}
