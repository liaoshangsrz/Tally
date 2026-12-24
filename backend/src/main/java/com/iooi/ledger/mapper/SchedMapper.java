package com.iooi.ledger.mapper;

import com.iooi.ledger.auth.UserContext;
import com.iooi.ledger.entity.Sched;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface SchedMapper {

    @Select("SELECT * FROM sched WHERE user_id = #{uid} ORDER BY day_of_month ASC, id ASC")
    List<Sched> selectAllOf(@Param("uid") long uid);

    default List<Sched> selectAll() {
        return selectAllOf(UserContext.uid());
    }

    @Select("SELECT * FROM sched WHERE id = #{id} AND user_id = #{uid}")
    Sched selectByIdOf(@Param("id") long id, @Param("uid") long uid);

    default Sched selectById(Long id) {
        return id == null ? null : selectByIdOf(id, UserContext.uid());
    }

    /**
     * 定时任务专用：所有用户启用的规则一起拿。
     * 这是唯一一处故意跨用户查询的地方——任务本身没有请求上下文，
     * 拿到之后按每条规则的 user_id 切换身份再写账。
     */
    @Select("SELECT * FROM sched WHERE enabled = 1")
    List<Sched> selectEnabledAll();

    @Insert("INSERT INTO sched(user_id, name, cat_key, cat_name, sub_key, sub_name, amount, expense, account, "
            + "day_of_month, enabled, ledger_id, last_run) "
            + "VALUES(#{userId}, #{name}, #{catKey}, #{catName}, #{subKey}, #{subName}, #{amount}, #{expense}, #{account}, "
            + "#{dayOfMonth}, #{enabled}, #{ledgerId}, #{lastRun})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRaw(Sched sched);

    default int insert(Sched sched) {
        sched.setUserId(UserContext.uid());
        return insertRaw(sched);
    }

    @Update("UPDATE sched SET name = #{name}, cat_key = #{catKey}, cat_name = #{catName}, sub_key = #{subKey}, "
            + "sub_name = #{subName}, amount = #{amount}, expense = #{expense}, account = #{account}, "
            + "day_of_month = #{dayOfMonth}, enabled = #{enabled} WHERE id = #{id} AND user_id = #{userId}")
    int updateRaw(Sched sched);

    default int update(Sched sched) {
        sched.setUserId(UserContext.uid());
        return updateRaw(sched);
    }

    @Update("UPDATE sched SET last_run = #{month} WHERE id = #{id} AND user_id = #{uid}")
    int markRunOf(@Param("id") long id, @Param("month") String month, @Param("uid") long uid);

    default int markRun(Long id, String month) {
        return id == null ? 0 : markRunOf(id, month, UserContext.uid());
    }

    @Delete("DELETE FROM sched WHERE id = #{id} AND user_id = #{uid}")
    int deleteByIdOf(@Param("id") long id, @Param("uid") long uid);

    default int deleteById(Long id) {
        return id == null ? 0 : deleteByIdOf(id, UserContext.uid());
    }
}