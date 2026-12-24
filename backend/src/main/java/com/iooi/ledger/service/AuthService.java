package com.iooi.ledger.service;

import com.iooi.ledger.auth.HaloAuthService;
import com.iooi.ledger.auth.Jwt;
import com.iooi.ledger.auth.PasswordHasher;
import com.iooi.ledger.common.BizException;
import com.iooi.ledger.entity.Ledger;
import com.iooi.ledger.entity.User;
import com.iooi.ledger.mapper.LedgerMapper;
import com.iooi.ledger.mapper.SettingMapper;
import com.iooi.ledger.mapper.UserMapper;
import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 注册 / 登录 / 演示账号。
 * 对外只回令牌和用户信息，口令摘要连字段都不会出现在 JSON 里。
 */
@Service
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserMapper userMapper;
    private final LedgerMapper ledgerMapper;
    private final SettingMapper settingMapper;
    private final SeedService seedService;
    private final Jwt jwt;
    private final HaloAuthService halo;

    @Value("${tally.token-ttl:604800}")
    private long ttl;

    public AuthService(UserMapper userMapper, LedgerMapper ledgerMapper, SettingMapper settingMapper,
                       SeedService seedService, Jwt jwt, HaloAuthService halo) {
        this.userMapper = userMapper;
        this.ledgerMapper = ledgerMapper;
        this.settingMapper = settingMapper;
        this.seedService = seedService;
        this.jwt = jwt;
        this.halo = halo;
    }

    @Data
    public static class Session {
        private String token;
        private User user;

        Session(String token, User user) {
            this.token = token;
            this.user = user;
        }
    }

    @Transactional
    public Session register(String username, String rawPassword, String nickname) {
        String name = normalizeName(username);
        String pwd = checkPassword(rawPassword);
        if (userMapper.selectByName(name) != null) {
            throw new BizException("这个用户名已经有人用了");
        }
        /* 博客里已经占着的名字不给注册，否则博客本人来登录时会落到别人账号上 */
        if (halo.find(name) != null) {
            throw new BizException("这个用户名属于博客账号，请直接用 bambird 登录");
        }
        User u = new User();
        u.setUsername(name);
        u.setPassword(PasswordHasher.hash(pwd));
        String nick = nickname == null ? "" : nickname.trim();
        if (nick.length() > 20) {
            throw new BizException("昵称最多 20 个字");
        }
        u.setNickname(nick.isEmpty() ? name : nick);
        u.setIsDemo(0);
        userMapper.insert(u);
        seedService.initUser(u.getId());
        /* 新号还没设过账本和预算，进站先走一遍引导；演示账号自带数据，不用引导 */
        userMapper.markOnboarded(u.getId(), 0);
        userMapper.touch(u.getId());
        return session(u);
    }

    /**
     * 登录。两种账号都能进：
     * 一、Tally 自己的用户名 + Tally 密码；
     * 二、绑定了博客账号的，直接填博客用户名 + 博客密码。
     */
    @Transactional
    public Session login(String username, String rawPassword) {
        String name = username == null ? "" : username.trim().toLowerCase();
        if (name.isEmpty() || rawPassword == null || rawPassword.isEmpty()) {
            throw new BizException("用户名或密码不对");
        }

        User u = userMapper.selectByName(name);

        /* 本地没有这个用户名，那它可能是别人绑过的博客账号 */
        if (u == null) {
            u = userMapper.selectByHalo(name);
            if (u == null || !haloCheck(u.getHaloUser(), rawPassword)) {
                throw new BizException("用户名或密码不对");
            }
            userMapper.touch(u.getId());
            return session(u);
        }

        /* 本地账号绑了博客：先按博客密码验，不通过再给本地密码一次机会 */
        if (!haloCheck(u.getHaloUser(), rawPassword)
                && !PasswordHasher.matches(rawPassword, u.getPassword())) {
            throw new BizException("用户名或密码不对");
        }
        userMapper.touch(u.getId());
        return session(u);
    }

    /** 拿一个博客用户名去博客里对一次密码；博客没开或没人时直接 false */
    private boolean haloCheck(String haloUser, String rawPassword) {
        if (haloUser == null || haloUser.isEmpty() || !halo.isEnabled()) {
            return false;
        }
        HaloAuthService.HaloUser hu = halo.find(haloUser);
        return hu != null && halo.verify(rawPassword, hu.getPassword());
    }

    /**
     * 直接用博客账号登录，不需要事先绑定。
     * 第一次来会自动开一个 Tally 账号（空账本 + 模板分类），之后两边都能进同一个号。
     */
    @Transactional
    public Session haloLogin(String account, String rawPassword) {
        if (!halo.isEnabled()) {
            throw new BizException("博客账号通道还没接通");
        }
        String name = account == null ? "" : account.trim().toLowerCase();
        if (name.isEmpty() || rawPassword == null || rawPassword.isEmpty()) {
            throw new BizException("请输入博客账号和密码");
        }
        HaloAuthService.HaloUser hu = halo.find(name);
        if (hu == null) {
            throw new BizException("博客里没有这个账号");
        }
        if (!halo.verify(rawPassword, hu.getPassword())) {
            throw new BizException("博客密码不对");
        }

        User u = userMapper.selectByHalo(hu.getUsername());
        if (u == null) {
            /* 同名账号还空着没绑过博客，就是本人第一次进来，认下来 */
            User same = userMapper.selectByName(hu.getUsername());
            if (same != null && (same.getHaloUser() == null || same.getHaloUser().isEmpty())) {
                userMapper.bindHalo(same.getId(), hu.getUsername());
                u = same;
            }
        }
        if (u == null) {
            u = createFromHalo(hu);
        }
        userMapper.touch(u.getId());
        syncNickFromHalo(u);
        return session(u);
    }

    /** 博客授权页验过密码后换一张两分钟有效的一次性票，票里标了 typ，当不了登录令牌 */
    @Transactional
    public String ticket(String account, String rawPassword) {
        Session s = haloLogin(account, rawPassword);
        return jwt.issueTicket(s.getUser().getId(), 120);
    }

    /** 拿票换正式登录态 */
    @Transactional
    public Session redeem(String ticket) {
        Long uid = jwt.verifyTicket(ticket);
        if (uid == null) {
            throw new BizException("登录凭证已失效，请重新登录");
        }
        User u = userMapper.selectById(uid);
        if (u == null) {
            throw new BizException("账号不存在");
        }
        userMapper.touch(uid);
        return session(u);
    }

    /** 博客那边已经确认过身份（浏览器会话有效），这里只负责把账号对上、发一张票 */
    @Transactional
    public String ticketForHalo(String haloName) {
        String name = haloName == null ? "" : haloName.trim().toLowerCase();
        if (name.isEmpty()) {
            throw new BizException("没拿到博客账号");
        }
        User u = userMapper.selectByHalo(name);
        if (u == null) {
            u = userMapper.selectByName(name);
        }
        if (u == null) {
            HaloAuthService.HaloUser hu = halo.find(name);
            if (hu == null) {
                throw new BizException("博客账号还没同步过来");
            }
            u = createFromHalo(hu);
        } else {
            /* 昵称跟着博客走：博客那边改了显示名，这里登录一次就同步过来 */
            syncNickFromHalo(u);
        }
        return jwt.issueTicket(u.getId(), 120);
    }

    /**
     * 昵称以博客为准：把博客那边现在的显示名拉过来覆盖本地。
     * 博客没开、账号没绑博客、或者查不到人，就什么都不动。
     */
    private void syncNickFromHalo(User u) {
        String hn = u.getHaloUser();
        if (hn == null || hn.isEmpty() || !halo.isEnabled()) {
            return;
        }
        HaloAuthService.HaloUser hu = halo.find(hn);
        if (hu == null) {
            return;
        }
        /* 邮箱和注册时间只展示用，跟着这次查询一起带出去，不落库 */
        u.setEmail(hu.getEmail());
        u.setHaloRegisteredAt(haloTime(hu.getRegisteredAt()));
        if (hu.getDisplayName() == null) {
            return;
        }
        String nick = hu.getDisplayName().trim();
        if (nick.length() > 20) {
            nick = nick.substring(0, 20);
        }
        if (!nick.isEmpty() && !nick.equals(u.getNickname())) {
            userMapper.updateNickname(u.getId(), nick);
            u.setNickname(nick);
        }
    }

    /** 博客给的是 UTC 的 ISO 时间，换成北京时间「yyyy-MM-dd HH:mm」直接给页面用 */
    private static String haloTime(String iso) {
        if (iso == null || iso.isEmpty()) {
            return null;
        }
        try {
            LocalDateTime t = LocalDateTime.ofInstant(Instant.parse(iso), ZoneId.of("Asia/Shanghai"));
            return t.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** 博客里验过密码才走到这里：开一个空账号，名字沿用博客的，实在重名就加个后缀 */
    private User createFromHalo(HaloAuthService.HaloUser hu) {
        String base = hu.getUsername().toLowerCase();
        if (base.length() > 14) {
            base = base.substring(0, 14);
        }
        String name = base;
        int n = 2;
        while (userMapper.selectByName(name) != null && n < 50) {
            name = base + "_" + n;
            n++;
        }

        User u = new User();
        u.setUsername(name);
        String nick = hu.getDisplayName() == null || hu.getDisplayName().trim().isEmpty()
                ? hu.getUsername() : hu.getDisplayName().trim();
        if (nick.length() > 20) {
            nick = nick.substring(0, 20);
        }
        u.setNickname(nick);
        /* 本地不存这个人的密码，登录只认博客那边 */
        u.setPassword("");
        u.setIsDemo(0);
        userMapper.insert(u);
        seedService.initUser(u.getId());
        userMapper.bindHalo(u.getId(), hu.getUsername());
        userMapper.markOnboarded(u.getId(), 0);
        return u;
    }

    /**
     * 绑定博客账号。要当场把博客密码验一遍，不然谁都能把别人的博客名占上。
     * 一个博客账号只能绑一个 Tally 账号。
     */
    @Transactional
    public User bind(long uid, String haloName, String haloPassword) {
        if (!halo.isEnabled()) {
            throw new BizException("博客账号通道还没接通");
        }
        String name = haloName == null ? "" : haloName.trim().toLowerCase();
        if (name.isEmpty()) {
            throw new BizException("请填博客用户名");
        }
        HaloAuthService.HaloUser hu = halo.find(name);
        if (hu == null) {
            throw new BizException("博客里没有这个账号");
        }
        if (!halo.verify(haloPassword, hu.getPassword())) {
            throw new BizException("博客密码不对");
        }
        User other = userMapper.selectByHalo(hu.getUsername());
        if (other != null && !other.getId().equals(uid)) {
            throw new BizException("这个博客账号已经绑了别的账号");
        }
        userMapper.bindHalo(uid, hu.getUsername());
        return me(uid);
    }

    @Transactional
    public User unbind(long uid) {
        userMapper.bindHalo(uid, null);
        return me(uid);
    }

    /** 体验入口：现起一个临时账号，灌一份演示数据，用完 24 小时后由清理任务回收 */
    @Transactional
    public Session demo() {
        String name;
        do {
            name = "demo" + (100000 + RANDOM.nextInt(900000));
        } while (userMapper.selectByName(name) != null);

        User u = new User();
        u.setUsername(name);
        u.setPassword(PasswordHasher.hash(randomPassword()));
        u.setNickname("演示用户");
        u.setIsDemo(1);
        userMapper.insert(u);
        seedService.seedDemo(u.getId());
        userMapper.setDemoCreatedAt(u.getId(),
                LocalDateTime.now().minusDays(95).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        userMapper.touch(u.getId());
        return session(u);
    }

    /**
     * 新手引导收尾：给默认账本改名换图标，预算一起写进去，然后标记已经走过。
     * 写账本仍然走原有的那条 update，user_id 由 Mapper 的 Raw 版本把关。
     * dynDaily 为 null 表示引导里没出现这一项（老版本前端），保留原值不动。
     */
    @Transactional
    public User onboard(long uid, String bookName, String bookIcon, BigDecimal budget, Boolean dynDaily) {
        String name = bookName == null ? "" : bookName.trim();
        if (name.length() > 20) {
            throw new BizException("账本名最多 20 个字");
        }
        if (name.isEmpty()) {
            name = "我的账本";
        }
        String icon = bookIcon == null || bookIcon.trim().isEmpty() ? "bk_main" : bookIcon.trim();

        List<Ledger> books = ledgerMapper.selectAllOf(uid);
        if (!books.isEmpty()) {
            Ledger book = books.get(0);
            book.setUserId(uid);
            book.setName(name);
            book.setIcon(icon);
            if (budget != null && budget.compareTo(BigDecimal.ZERO) > 0) {
                book.setBudget(budget);
            }
            ledgerMapper.updateRaw(book);
        }
        if (dynDaily != null) {
            String v = dynDaily ? "1" : "0";
            if (settingMapper.selectOf("dynDaily", uid) == null) {
                settingMapper.insertOf("dynDaily", v, uid);
            } else {
                settingMapper.updateOf("dynDaily", v, uid);
            }
        }
        userMapper.markOnboarded(uid, 1);
        return me(uid);
    }

    public User me(long uid) {
        User u = userMapper.selectById(uid);
        if (u == null) {
            throw new BizException("账号不存在");
        }
        /* 每次进应用拉用户信息时顺手和博客对一次，博客改了显示名这边就跟着变 */
        syncNickFromHalo(u);
        return u;
    }

    /**
     * AI 总开关。
     * 演示账号不给开：这些账号是公开入口，一开就成了免费额度池。
     */
    @Transactional
    public User setAiEnabled(long uid, boolean enabled) {
        User u = me(uid);
        if (u.getIsDemo() != null && u.getIsDemo() == 1) {
            throw new BizException("演示账号不支持 AI 功能");
        }
        userMapper.setAiEnabled(uid, enabled ? 1 : 0);
        return me(uid);
    }

    /** 给 AI 接口用：这人现在到底能不能调模型 */
    public boolean aiAllowed(long uid) {
        User u = userMapper.selectById(uid);
        if (u == null) {
            return false;
        }
        if (u.getIsDemo() != null && u.getIsDemo() == 1) {
            return false;
        }
        return u.getAiEnabled() == null || u.getAiEnabled() != 0;
    }

    @Transactional
    public void changePassword(long uid, String oldPassword, String newPassword) {
        User u = userMapper.selectById(uid);
        if (u == null) {
            throw new BizException("账号不存在");
        }
        if (Integer.valueOf(1).equals(u.getIsDemo())) {
            throw new BizException("演示账号不支持改密码");
        }
        if (!PasswordHasher.matches(oldPassword, u.getPassword())) {
            throw new BizException("原密码不对");
        }
        userMapper.updatePassword(uid, PasswordHasher.hash(checkPassword(newPassword)));
    }

    @Transactional
    public User rename(long uid, String nickname) {
        String nick = nickname == null ? "" : nickname.trim();
        if (nick.isEmpty()) {
            throw new BizException("昵称不能为空");
        }
        if (nick.length() > 20) {
            throw new BizException("昵称最多 20 个字");
        }
        userMapper.updateNickname(uid, nick);
        return me(uid);
    }

    /**
     * 签发令牌前把用户重新读一遍。
     * insert 只回填 id，created_at / last_login 这些由数据库填的字段在内存对象里还是 null，
     * 直接返回给前端，用户信息页上的注册时间就会是空的。
     */
    private Session session(User u) {
        User fresh = userMapper.selectById(u.getId());
        User real = fresh == null ? u : fresh;
        return new Session(jwt.issue(real.getId(), ttl), real);
    }

    private String normalizeName(String username) {
        String name = username == null ? "" : username.trim().toLowerCase();
        if (!name.matches("[a-z0-9_]{3,16}")) {
            throw new BizException("用户名用 3–16 位字母、数字或下划线");
        }
        return name;
    }

    private String checkPassword(String raw) {
        String pwd = raw == null ? "" : raw;
        if (pwd.length() < 6 || pwd.length() > 32) {
            throw new BizException("密码长度 6–32 位");
        }
        return pwd;
    }

    private String randomPassword() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            sb.append((char) ('a' + RANDOM.nextInt(26)));
        }
        return sb.toString();
    }
}