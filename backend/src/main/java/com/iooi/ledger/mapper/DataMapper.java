package com.iooi.ledger.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 「删除数据」专用的整表操作。
 * 别的 Mapper 都是按单条删，这里要一次把这个用户名下的数据清干净，
 * 所以单独放一张，不带 UserContext 默认参数——uid 由 Service 显式传进来。
 */
@Mapper
public interface DataMapper {

    @Delete("DELETE FROM bill WHERE user_id = #{uid}")
    int clearBills(@Param("uid") long uid);

    @Delete("DELETE FROM budget_cat WHERE user_id = #{uid}")
    int clearBudgetCats(@Param("uid") long uid);

    @Delete("DELETE FROM category WHERE user_id = #{uid}")
    int clearCategories(@Param("uid") long uid);

    @Delete("DELETE FROM tag WHERE user_id = #{uid}")
    int clearTags(@Param("uid") long uid);

    @Delete("DELETE FROM account WHERE user_id = #{uid}")
    int clearAccounts(@Param("uid") long uid);

    @Delete("DELETE FROM goal WHERE user_id = #{uid}")
    int clearGoals(@Param("uid") long uid);

    @Delete("DELETE FROM sched WHERE user_id = #{uid}")
    int clearScheds(@Param("uid") long uid);

    /** 账本用哪些分类：这张表没有 user_id，只能按账本归属反推 */
    @Delete("DELETE FROM ledger_category WHERE ledger_id IN "
            + "(SELECT id FROM ledger WHERE user_id = #{uid})")
    int clearLedgerCats(@Param("uid") long uid);

    @Delete("DELETE FROM ledger WHERE user_id = #{uid}")
    int clearLedgers(@Param("uid") long uid);

    @Delete("DELETE FROM user_setting WHERE user_id = #{uid}")
    int clearSettings(@Param("uid") long uid);
}