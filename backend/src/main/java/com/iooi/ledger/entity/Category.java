package com.iooi.ledger.entity;

import lombok.Data;

@Data
public class Category {

    private Long id;


    /** 数据归属的用户，由 Mapper 从登录态自动填，不信任前端传值 */

    private Long userId;
    private String catKey;
    private String catName;
    private String subKey;
    private String subName;
    /** 支出 pay / 收入 inc */
    private String kind;
    private Integer sortNo;
}
