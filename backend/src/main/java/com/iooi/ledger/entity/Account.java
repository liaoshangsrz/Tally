package com.iooi.ledger.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Account {

    private Long id;


    /** 数据归属的用户，由 Mapper 从登录态自动填，不信任前端传值 */

    private Long userId;
    private String name;
    /** wechat 微信 / alipay 支付宝 / bank 银行卡 / cash 现金 / other 其他 */
    private String type;
    /** fund 资金 / credit 信用 / prepaid 充值 / invest 理财 / lend 借贷 */
    private String category;
    /** 图标 key，前端 AcIcon 照着画 */
    private String icon;
    /** 储蓄卡 / 信用卡 / 饭卡 这类贴在图标角上的小标 */
    private String cardType;
    /** 1 = 负债账户（信用卡、花呗这种） */
    private Integer liability;
    /** 1 = 特别关注，单独置顶一组 */
    private Integer starred;
    private BigDecimal openBalance;
    private Integer sortNo;
    /** 初始余额 + 这个账户名下所有流水，查的时候算 */
    private BigDecimal balance;
}
