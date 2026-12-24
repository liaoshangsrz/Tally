package com.iooi.ledger.controller;

import com.iooi.ledger.auth.AuthInterceptor;
import com.iooi.ledger.auth.HaloAuthService;
import com.iooi.ledger.auth.Jwt;
import com.iooi.ledger.common.R;
import com.iooi.ledger.entity.User;
import com.iooi.ledger.service.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 认证入口。这几个接口不走登录拦截器——登录页本身就得能访问。
 * 令牌写进 HttpOnly Cookie，页面脚本读不到；也回在响应体里，方便命令行调试。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final Jwt jwt;
    private final HaloAuthService halo;

    @Value("${tally.token-ttl:604800}")
    private long ttl;

    public AuthController(AuthService authService, Jwt jwt, HaloAuthService halo) {
        this.authService = authService;
        this.jwt = jwt;
        this.halo = halo;
    }

    @PostMapping("/register")
    public R<AuthService.Session> register(@RequestBody Map<String, String> body,
                                          HttpServletRequest req, HttpServletResponse res) {
        AuthService.Session s = authService.register(
                body.get("username"), body.get("password"), body.get("nickname"));
        writeCookie(req, res, s.getToken(), ttl);
        return R.ok(s);
    }

    @PostMapping("/login")
    public R<AuthService.Session> login(@RequestBody Map<String, String> body,
                                       HttpServletRequest req, HttpServletResponse res) {
        AuthService.Session s = authService.login(body.get("username"), body.get("password"));
        writeCookie(req, res, s.getToken(), ttl);
        return R.ok(s);
    }

    /** 用博客账号登录：没绑过也能进，第一次来自动开号 */
    @PostMapping("/halo")
    public R<AuthService.Session> halo(@RequestBody Map<String, String> body,
                                      HttpServletRequest req, HttpServletResponse res) {
        AuthService.Session s = authService.haloLogin(body.get("username"), body.get("password"));
        writeCookie(req, res, s.getToken(), ttl);
        return R.ok(s);
    }

    /**
     * 授权页加载时问一句：这个浏览器在博客那边登录的是谁。
     * Cookie 是 nginx 从 bambird.top 带过来的，这里拿去问 Halo，问得出名字才算登录。
     */
    @GetMapping("/halo-whoami")
    public R<Map<String, String>> whoami(HttpServletRequest req) {
        Map<String, String> m = new HashMap<>();
        m.put("name", halo.whoIs(req.getHeader("Cookie")));
        return R.ok(m);
    }

    /**
     * 授权页点「允许」跳到这里。会话有效就发一张票回 Tally，无效就赶回博客登录页。
     */
    @GetMapping("/halo-grant")
    public void grant(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String name = halo.whoIs(req.getHeader("Cookie"));
        if (name == null) {
            res.sendRedirect("https://bambird.top/login?authentication_required");
            return;
        }
        String ticket = authService.ticketForHalo(name);
        res.sendRedirect("https://tally.bambird.top/?ticket=" + ticket);
    }

    /** 博客授权页用：验过密码给一张两分钟的一次性票，拿来换登录态 */
    @PostMapping("/halo-ticket")
    public R<Map<String, String>> haloTicket(@RequestBody Map<String, String> body) {
        String ticket = authService.ticket(body.get("username"), body.get("password"));
        return R.ok(Collections.singletonMap("ticket", ticket));
    }

    /** 拿票换正式令牌，Cookie 在这里种下 */
    @PostMapping("/ticket")
    public R<AuthService.Session> ticket(@RequestBody Map<String, String> body,
                                        HttpServletRequest req, HttpServletResponse res) {
        AuthService.Session s = authService.redeem(body.get("ticket"));
        writeCookie(req, res, s.getToken(), ttl);
        return R.ok(s);
    }

    /** 一键体验：不填任何东西，直接进一个带示例数据的临时账号 */
    @PostMapping("/demo")
    public R<AuthService.Session> demo(HttpServletRequest req, HttpServletResponse res) {
        AuthService.Session s = authService.demo();
        writeCookie(req, res, s.getToken(), ttl);
        return R.ok(s);
    }

    /** 未登录回 data = null，前端据此渲染登录页，不当成错误处理 */
    @GetMapping("/me")
    public R<User> me(HttpServletRequest req) {
        Long uid = jwt.verify(AuthInterceptor.token(req));
        if (uid == null) {
            return R.ok(null);
        }
        try {
            return R.ok(authService.me(uid));
        } catch (Exception e) {
            return R.ok(null);
        }
    }

    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest req, HttpServletResponse res) {
        writeCookie(req, res, "", 0);
        return R.ok();
    }

    @PostMapping("/password")
    public R<Void> password(@RequestBody Map<String, String> body, HttpServletRequest req) {
        Long uid = jwt.verify(AuthInterceptor.token(req));
        if (uid == null) {
            return R.fail("请先登录");
        }
        authService.changePassword(uid, body.get("oldPassword"), body.get("newPassword"));
        return R.ok();
    }

    /**
     * 新手引导：账本名字、图标、月预算、动态日预算口径一次性交上来，写完这条就不再弹引导了。
     */
    @PostMapping("/onboard")
    public R<User> onboard(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        Long uid = jwt.verify(AuthInterceptor.token(req));
        if (uid == null) {
            return R.fail("请先登录");
        }
        java.math.BigDecimal budget = null;
        Object raw = body.get("budget");
        if (raw != null && !raw.toString().trim().isEmpty()) {
            try {
                budget = new java.math.BigDecimal(raw.toString().trim());
            } catch (NumberFormatException ignored) {
                budget = null;
            }
        }
        Object name = body.get("bookName");
        Object icon = body.get("bookIcon");
        /* 动态日预算：没传就是没选，交给 service 按默认处理 */
        Object dynRaw = body.get("dynDaily");
        Boolean dynDaily = null;
        if (dynRaw != null) {
            dynDaily = dynRaw instanceof Boolean
                    ? (Boolean) dynRaw
                    : Boolean.parseBoolean(String.valueOf(dynRaw));
        }
        return R.ok(authService.onboard(uid,
                name == null ? null : name.toString(),
                icon == null ? null : icon.toString(),
                budget,
                dynDaily));
    }

    @PutMapping("/profile")
    public R<User> profile(@RequestBody Map<String, String> body, HttpServletRequest req) {
        Long uid = jwt.verify(AuthInterceptor.token(req));
        if (uid == null) {
            return R.fail("请先登录");
        }
        return R.ok(authService.rename(uid, body.get("nickname")));
    }

    /** AI 功能总开关：演示账号在这儿会被挡掉 */
    @PutMapping("/ai")
    public R<User> ai(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        Long uid = jwt.verify(AuthInterceptor.token(req));
        if (uid == null) {
            return R.fail("请先登录");
        }
        Object raw = body.get("enabled");
        boolean on = raw == null || Boolean.parseBoolean(raw.toString());
        return R.ok(authService.setAiEnabled(uid, on));
    }

    /** 绑定博客账号：要当场验一次博客密码，通过才写进库 */
    @PostMapping("/bind")
    public R<User> bind(@RequestBody Map<String, String> body, HttpServletRequest req) {
        Long uid = jwt.verify(AuthInterceptor.token(req));
        if (uid == null) {
            return R.fail("请先登录");
        }
        return R.ok(authService.bind(uid, body.get("haloUser"), body.get("haloPassword")));
    }

    @PostMapping("/unbind")
    public R<User> unbind(HttpServletRequest req) {
        Long uid = jwt.verify(AuthInterceptor.token(req));
        if (uid == null) {
            return R.fail("请先登录");
        }
        return R.ok(authService.unbind(uid));
    }

    private void writeCookie(HttpServletRequest req, HttpServletResponse res, String token, long maxAge) {
        Cookie c = new Cookie(AuthInterceptor.COOKIE, token);
        c.setHttpOnly(true);
        c.setPath("/");
        c.setMaxAge((int) maxAge);
        /* 线上是 https，加 Secure 让浏览器只在加密连接里带；本地 http 调试则不加，否则压根存不下 */
        c.setSecure(req.isSecure());
        res.addCookie(c);
    }
}