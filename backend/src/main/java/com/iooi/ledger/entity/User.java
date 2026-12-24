package com.iooi.ledger.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户。口令只以 PBKDF2 摘要形式存在 password 里，序列化成 JSON 时屏蔽掉。
 */
@Data
public class User {

    private Long id;

    private String username;

    /** pbkdf2$迭代次数$盐$摘要，永远不返回给前端 */
    @JsonIgnore
    private String password;

    private String nickname;

    /** 1 = 临时演示账号，一天后自动清理 */
    private Integer isDemo;

    /** 绑定的博客账号名，绑了之后用博客的用户名密码也能登上这个账号 */
    private String haloUser;

    /** 0 = 新号，还没设过账本和预算，进站先走一遍引导；1 = 已经走过 */
    private Integer onboarded;

    /** 1 = 允许调用 AI 记账与 AI 问答；0 = 关掉。演示账号恒为 0，后端另有一道拦截 */
    private Integer aiEnabled;

    private LocalDateTime createdAt;

    private LocalDateTime lastLogin;

    /** 以下两个不落库，读用户信息时从博客那边现查补上（博客注册邮箱与注册时间） */
    private String email;

    private String haloRegisteredAt;
}