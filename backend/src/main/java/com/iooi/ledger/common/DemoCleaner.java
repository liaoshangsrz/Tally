package com.iooi.ledger.common;

import com.iooi.ledger.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 演示账号回收。
 * 「体验一下」会现建一个临时账号，谁也不知道它会不会再来，
 * 所以建号超过一天就整套数据删掉，免得演示数据在库里越堆越多。
 */
@Component
public class DemoCleaner {

    private static final Logger log = LoggerFactory.getLogger(DemoCleaner.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final JdbcTemplate jdbc;
    private final UserMapper userMapper;

    public DemoCleaner(JdbcTemplate jdbc, UserMapper userMapper) {
        this.jdbc = jdbc;
        this.userMapper = userMapper;
    }

    @Scheduled(cron = "0 30 4 * * *")
    @Transactional
    public void clean() {
        String before = LocalDateTime.now().minusDays(1).format(FMT);
        List<Long> ids = userMapper.selectExpiredDemo(before);
        if (ids.isEmpty()) {
            return;
        }
        for (Long uid : ids) {
            /* 先删子表再删主表：ledger_category 挂在账本上，账本没了它就成孤儿 */
            jdbc.update("DELETE FROM ledger_category WHERE ledger_id IN (SELECT id FROM ledger WHERE user_id = ?)", uid);
            jdbc.update("DELETE FROM bill WHERE user_id = ?", uid);
            jdbc.update("DELETE FROM budget_cat WHERE user_id = ?", uid);
            jdbc.update("DELETE FROM ledger WHERE user_id = ?", uid);
            jdbc.update("DELETE FROM category WHERE user_id = ?", uid);
            jdbc.update("DELETE FROM tag WHERE user_id = ?", uid);
            jdbc.update("DELETE FROM account WHERE user_id = ?", uid);
            jdbc.update("DELETE FROM goal WHERE user_id = ?", uid);
            jdbc.update("DELETE FROM sched WHERE user_id = ?", uid);
            jdbc.update("DELETE FROM user_setting WHERE user_id = ?", uid);
            userMapper.deleteById(uid);
        }
        log.info("清理了 {} 个过期演示账号", ids.size());
    }
}