package com.iooi.ledger.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Base64;

/**
 * 博客账号校验。
 * Halo 2.x 把所有实体都存在 extensions 表里，data 是一段 UTF-8 JSON 的字节，
 * 用户记录形如 /registry/users/{name}，口令是 Spring Security 的 Argon2id 摘要。
 * 所以这里只做两件事：把那行 JSON 读出来解析，再按它写的参数重算一遍 Argon2。
 * 全程只读，不往 Halo 写任何东西。
 */
@Component
public class HaloAuthService {

    private static final Logger log = LoggerFactory.getLogger(HaloAuthService.class);

    private static final String FIND_SQL =
            "SELECT convert_from(data, 'UTF8') FROM extensions "
                    + "WHERE name LIKE '/registry/users/%' "
                    + "AND (convert_from(data, 'UTF8')::jsonb #>> '{metadata,name}' = ? "
                    + "  OR lower(convert_from(data, 'UTF8')::jsonb #>> '{spec,email}') = lower(?)) "
                    + "LIMIT 1";

    private final ObjectMapper mapper = new ObjectMapper();

    private final boolean enabled;
    private final String url;
    private final String username;
    private final String password;

    /** 博客自己的地址，用来拿浏览器带来的 Cookie 反查当前登录的是谁 */
    @Value("${tally.halo.site-url:http://127.0.0.1:8080}")
    private String siteUrl;

    public HaloAuthService(@Value("${tally.halo.enabled:false}") boolean enabled,
                           @Value("${tally.halo.url:}") String url,
                           @Value("${tally.halo.username:}") String username,
                           @Value("${tally.halo.password:}") String password) {
        this.enabled = enabled;
        this.url = url;
        this.username = username;
        this.password = password;
    }

    public boolean isEnabled() {
        return enabled && url != null && !url.isEmpty();
    }

    /** 按用户名或邮箱去博客里找一个人，找不到返回 null */
    public HaloUser find(String account) {
        if (!isEnabled() || account == null || account.isEmpty()) {
            return null;
        }
        try (Connection conn = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = conn.prepareStatement(FIND_SQL)) {
            ps.setString(1, account);
            ps.setString(2, account);
            ps.setQueryTimeout(5);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return parse(rs.getString(1));
            }
        } catch (Exception e) {
            /* 博客连不上不能让 Tally 整个登录挂掉，本地账号还要能用 */
            log.warn("读取博客用户失败：{}", e.getMessage());
            return null;
        }
    }

    /**
     * 校验口令。stored 形如：
     * {argon2@SpringSecurity_v5_8}$argon2id$v=19$m=16384,t=2,p=1$<salt>$<hash>
     */
    public boolean verify(String rawPassword, String stored) {
        if (rawPassword == null || stored == null || stored.isEmpty()) {
            return false;
        }
        String[] parts = stored.split("\\$");
        if (parts.length != 6) {
            return false;
        }
        int iterations;
        int memory;
        int parallelism;
        try {
            String[] params = parts[3].split(",");
            memory = Integer.parseInt(params[0].substring(2));
            iterations = Integer.parseInt(params[1].substring(2));
            parallelism = Integer.parseInt(params[2].substring(2));
        } catch (RuntimeException e) {
            log.warn("博客口令参数看不懂：{}", parts[3]);
            return false;
        }

        byte[] salt;
        byte[] expected;
        try {
            salt = Base64.getDecoder().decode(parts[4]);
            expected = Base64.getDecoder().decode(parts[5]);
        } catch (IllegalArgumentException e) {
            return false;
        }

        Argon2Parameters params = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withIterations(iterations)
                .withMemoryAsKB(memory)
                .withParallelism(parallelism)
                .withSalt(salt)
                .build();

        Argon2BytesGenerator generator = new Argon2BytesGenerator();
        generator.init(params);
        byte[] actual = new byte[expected.length];
        generator.generateBytes(rawPassword.toCharArray(), actual);
        return MessageDigest.isEqual(expected, actual);
    }

    private HaloUser parse(String json) throws Exception {
        JsonNode root = mapper.readTree(json);
        HaloUser u = new HaloUser();
        u.setUsername(root.path("metadata").path("name").asText(null));
        u.setDisplayName(root.path("spec").path("displayName").asText(null));
        u.setEmail(root.path("spec").path("email").asText(null));
        u.setPassword(root.path("spec").path("password").asText(null));
        String reg = root.path("spec").path("registeredAt").asText("");
        if (reg.isEmpty()) {
            reg = root.path("metadata").path("creationTimestamp").asText("");
        }
        u.setRegisteredAt(reg.isEmpty() ? null : reg);
        if (u.getUsername() == null) {
            return null;
        }
        return u;
    }

    /**
     * 用浏览器带来的博客 Cookie 反查当前登录的是谁。
     * nginx 把 /tally-auth/* 转过来时会把用户访问 bambird.top 的 Cookie 一起带上，
     * 所以我们不是听页面自己报名字，而是拿这串 Cookie 直接去问 Halo——问得出名字才算数。
     * 没登录返回 null。
     */
    public String whoIs(String cookie) {
        if (!isEnabled() || cookie == null || cookie.isEmpty()) {
            return null;
        }
        HttpURLConnection conn = null;
        try {
            /* /apis/uc.api.auth.halo.run/v1alpha1/user 在 Halo 2.27 上不存在，已登录反而 404。
               console 的 users/- 未登录也回 200，只是里面是 anonymousUser，正好当探针用。 */
            URL u = new URL(siteUrl + "/apis/api.console.halo.run/v1alpha1/users/-");
            conn = (HttpURLConnection) u.openConnection();
            conn.setRequestProperty("Cookie", cookie);
            conn.setRequestProperty("Accept", "application/json");
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(2000);
            conn.setReadTimeout(3000);
            conn.setRequestMethod("GET");
            if (conn.getResponseCode() != 200) {
                return null;
            }
            String body = read(conn.getInputStream());
            JsonNode user = mapper.readTree(body).path("user");
            String name = user.path("metadata").path("name").asText("");
            if (name.isEmpty() || "anonymousUser".equals(name)) {
                return null;
            }
            return name;
        } catch (Exception e) {
            log.warn("查询博客登录态失败：{}", e.getMessage());
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String read(java.io.InputStream in) throws java.io.IOException {
        try (java.io.BufferedReader r = new java.io.BufferedReader(
                new java.io.InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        }
    }

    /** 从博客带过来的一小撮字段，够建一个本地账号就行 */
    public static class HaloUser {
        private String username;
        private String displayName;
        private String email;
        private String password;
        /** 博客那边的注册时间，ISO-8601 UTC 字符串，如 2026-08-19T17:29:08.582497Z */
        private String registeredAt;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getDisplayName() {
            return displayName;
        }

        public void setDisplayName(String displayName) {
            this.displayName = displayName;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getRegisteredAt() {
            return registeredAt;
        }

        public void setRegisteredAt(String registeredAt) {
            this.registeredAt = registeredAt;
        }
    }
}