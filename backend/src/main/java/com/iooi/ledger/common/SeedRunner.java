package com.iooi.ledger.common;

import com.iooi.ledger.auth.PasswordHasher;
import com.iooi.ledger.entity.User;
import com.iooi.ledger.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * 本机文件库（h2 profile）的启动初始化，两件事：
 * 1. category_seed 为空就灌一份分类模板，新用户注册时从这张表复制；
 * 2. app_user 为空就建第一个账号——多用户改造之前的数据全都落在 user_id = 1 上，
 *    所以第一个账号必须能把那份老数据接过来。
 */
@Component
@Profile("h2")
public class SeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedRunner.class);

    private static final String ADMIN_NAME = "bam";
    private static final String ADMIN_PASSWORD = "Tally@2026";

    private final JdbcTemplate jdbc;
    private final DataSource dataSource;
    private final UserMapper userMapper;

    public SeedRunner(JdbcTemplate jdbc, DataSource dataSource, UserMapper userMapper) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
        this.userMapper = userMapper;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedCategories();
        seedAdmin();
    }

    private void seedCategories() {
        Integer n = jdbc.queryForObject("select count(*) from category_seed", Integer.class);
        if (n != null && n > 0) {
            return;
        }
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(
                new ClassPathResource("db/seed-categories.sql"));
        populator.setSqlScriptEncoding("UTF-8");
        populator.execute(dataSource);
        log.info("分类模板已写入 {} 条", jdbc.queryForObject("select count(*) from category_seed", Integer.class));
    }

    private void seedAdmin() {
        Integer users = jdbc.queryForObject("select count(*) from app_user", Integer.class);
        if (users != null && users > 0) {
            return;
        }

        User admin = new User();
        admin.setUsername(ADMIN_NAME);
        admin.setPassword(PasswordHasher.hash(ADMIN_PASSWORD));
        admin.setNickname("黄文麒");
        admin.setIsDemo(0);
        userMapper.insert(admin);

        long uid = admin.getId();
        /* 正常情况第一个账号就是 1 号，直接对上老数据；
           万一自增不是从 1 开始（比如演示账号先建过又被清掉），把 user_id = 1 的老数据整体迁过来 */
        if (uid != 1L) {
            String[] tables = {"ledger", "bill", "budget_cat", "category", "tag", "account", "goal", "sched"};
            for (String t : tables) {
                int moved = jdbc.update("update " + t + " set user_id = ? where user_id = 1", uid);
                if (moved > 0) {
                    log.info("历史数据迁移：{} 的 {} 行归到了账号 {}", t, moved, uid);
                }
            }
        }

        log.warn("================ 初始账号已创建 ================");
        log.warn("用户名 {}   初始密码 {}", ADMIN_NAME, ADMIN_PASSWORD);
        log.warn("登录后请在「用户信息」里改掉密码");
        log.warn("================================================");
    }
}