package com.iooi.ledger.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class Goal {

    private Long id;


    /** 数据归属的用户，由 Mapper 从登录态自动填，不信任前端传值 */

    private Long userId;
    private String name;
    private BigDecimal target;
    private BigDecimal saved;
    private LocalDate deadline;
}
