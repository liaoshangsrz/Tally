package com.iooi.ledger.auth;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 登录拦截：每个 /api 请求先验令牌。
 * 令牌放在 HttpOnly Cookie 里，页面脚本读不到，XSS 也偷不走；
 * 同时也认 Authorization: Bearer，方便 curl 和自动化测试。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String COOKIE = "tally_token";

    private final Jwt jwt;

    public AuthInterceptor(Jwt jwt) {
        this.jwt = jwt;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        /* 跨域预检不带 Cookie，必须直接放行，否则浏览器连正式请求都发不出去 */
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        Long uid = jwt.verify(token(request));
        if (uid == null) {
            response.setStatus(401);
            response.setCharacterEncoding("UTF-8");
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"请先登录\"}");
            return false;
        }
        UserContext.set(uid);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    /** 从 Bearer 或 Cookie 里取令牌，控制器也要用，所以公开成静态方法 */
    public static String token(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7).trim();
        }
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie c : cookies) {
            if (COOKIE.equals(c.getName())) {
                String v = c.getValue();
                return v == null || v.isEmpty() ? null : v;
            }
        }
        return null;
    }
}