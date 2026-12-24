package com.iooi.ledger.entity;

import lombok.Data;

@Data
public class Tag {

    private Long id;


    /** 数据归属的用户，由 Mapper 从登录态自动填，不信任前端传值 */

    private Long userId;
    private String name;
    private String color;
    /** 使用这个标签的账单笔数，查的时候顺带算，不落库 */
    private Integer count;
}
