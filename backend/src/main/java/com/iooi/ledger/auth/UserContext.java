package com.iooi.ledger.auth;

import java.util.function.Supplier;

/**
 * 当前请求的用户 id。
 * 拦截器校验完 JWT 就塞进来，Mapper 和 Service 直接取，不必每层都带一个 uid 参数。
 * 线程池会复用线程，所以请求结束必须清掉，否则下一个请求会读到上一个人的 id。
 */
public final class UserContext {

    private static final ThreadLocal<Long> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(long uid) {
        HOLDER.set(uid);
    }

    public static Long get() {
        return HOLDER.get();
    }

    /**
     * 取当前用户。取不到直接抛异常：宁可报错，也不能在没有归属的情况下继续查库，
     * 那样会把某一条不带条件的 SQL 变成「全表扫描所有人」。
     */
    public static long uid() {
        Long id = HOLDER.get();
        if (id == null) {
            throw new IllegalStateException("当前请求没有登录用户");
        }
        return id;
    }

    public static void clear() {
        HOLDER.remove();
    }

    /**
     * 定时任务这类没有请求上下文的场景：临时切到某个用户执行，
     * 结束后还原，嵌套调用也不会串。
     */
    public static <T> T runAs(long uid, Supplier<T> body) {
        Long old = HOLDER.get();
        HOLDER.set(uid);
        try {
            return body.get();
        } finally {
            if (old == null) {
                HOLDER.remove();
            } else {
                HOLDER.set(old);
            }
        }
    }

    public static void runAs(long uid, Runnable body) {
        runAs(uid, () -> {
            body.run();
            return null;
        });
    }
}