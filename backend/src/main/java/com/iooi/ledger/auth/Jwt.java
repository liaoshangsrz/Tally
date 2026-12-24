package com.iooi.ledger.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * 极简 JWT（HS256）。
 * 头部固定 {"alg":"HS256","typ":"JWT"}，载荷只放 uid 和过期时间戳，
 * 用户名一类的信息要用时再去库里取，令牌本身不承担业务字段。
 * 没引第三方库：三段 Base64Url 拼起来，签名就是 HMAC-SHA256。
 */
@Component
public class Jwt {

    private static final String HEADER = b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
    private static final String ALG = "HmacSHA256";

    private final SecretKeySpec key;

    public Jwt(@Value("${tally.jwt-secret}") String secret) {
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALG);
    }

    public String issue(long uid, long ttlSeconds) {
        long now = System.currentTimeMillis() / 1000;
        String payload = b64("{\"uid\":" + uid + ",\"iat\":" + now + ",\"exp\":" + (now + ttlSeconds) + "}");
        String body = HEADER + "." + payload;
        return body + "." + sign(body);
    }

    /**
     * 换票凭证。博客那边的授权页验完密码，拿这个跳回 Tally 换正式令牌。
     * 载荷里带 typ=1，正式校验看到 typ 就直接拒，防止它被当成登录令牌用。
     */
    public String issueTicket(long uid, long ttlSeconds) {
        long now = System.currentTimeMillis() / 1000;
        String payload = b64("{\"uid\":" + uid + ",\"typ\":1,\"iat\":" + now
                + ",\"exp\":" + (now + ttlSeconds) + "}");
        String body = HEADER + "." + payload;
        return body + "." + sign(body);
    }

    /** 校验通过返回 uid，签名不对、格式不对、过期了都返回 null */
    public Long verify(String token) {
        Long[] parsed = parse(token);
        /* 带 typ 的是换票凭证，不是登录令牌 */
        if (parsed == null || parsed[1] != null) {
            return null;
        }
        return parsed[0];
    }

    /** 只认换票凭证 */
    public Long verifyTicket(String token) {
        Long[] parsed = parse(token);
        if (parsed == null || parsed[1] == null || parsed[1] != 1L) {
            return null;
        }
        return parsed[0];
    }

    /** 返回 [uid, typ]，typ 为 null 表示普通令牌 */
    private Long[] parse(String token) {
        if (token == null) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return null;
        }
        String body = parts[0] + "." + parts[1];
        byte[] expected = sign(body).getBytes(StandardCharsets.UTF_8);
        /* 等时比较，别让攻击者按耗时应答逐字节试出签名 */
        if (!MessageDigest.isEqual(expected, parts[2].getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        String json;
        try {
            json = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return null;
        }
        Long uid = number(json, "uid");
        Long exp = number(json, "exp");
        if (uid == null || exp == null) {
            return null;
        }
        if (exp * 1000 < System.currentTimeMillis()) {
            return null;
        }
        return new Long[]{uid, number(json, "typ")};
    }

    private String sign(String body) {
        try {
            Mac mac = Mac.getInstance(ALG);
            mac.init(key);
            return b64(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("令牌签名失败", e);
        }
    }

    /** 载荷是自己拼的，字段固定，这里按 "key": 定位取数字就够，不用引 JSON 库 */
    private static Long number(String json, String field) {
        String needle = "\"" + field + "\":";
        int i = json.indexOf(needle);
        if (i < 0) {
            return null;
        }
        int from = i + needle.length();
        int to = from;
        while (to < json.length() && (Character.isDigit(json.charAt(to)) || json.charAt(to) == '-')) {
            to++;
        }
        if (to == from) {
            return null;
        }
        try {
            return Long.parseLong(json.substring(from, to));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String b64(String text) {
        return b64(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String b64(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}