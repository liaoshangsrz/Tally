package com.iooi.ledger.mapper;

import com.iooi.ledger.auth.UserContext;
import com.iooi.ledger.entity.Goal;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface GoalMapper {

    @Select("SELECT * FROM goal WHERE user_id = #{uid} ORDER BY id ASC")
    List<Goal> selectAllOf(@Param("uid") long uid);

    default List<Goal> selectAll() {
        return selectAllOf(UserContext.uid());
    }

    @Select("SELECT * FROM goal WHERE id = #{id} AND user_id = #{uid}")
    Goal selectByIdOf(@Param("id") long id, @Param("uid") long uid);

    default Goal selectById(Long id) {
        return id == null ? null : selectByIdOf(id, UserContext.uid());
    }

    @Insert("INSERT INTO goal(user_id, name, target, saved, deadline) "
            + "VALUES(#{userId}, #{name}, #{target}, #{saved}, #{deadline})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRaw(Goal goal);

    default int insert(Goal goal) {
        goal.setUserId(UserContext.uid());
        return insertRaw(goal);
    }

    @Update("UPDATE goal SET name = #{name}, target = #{target}, saved = #{saved}, deadline = #{deadline} "
            + "WHERE id = #{id} AND user_id = #{userId}")
    int updateRaw(Goal goal);

    default int update(Goal goal) {
        goal.setUserId(UserContext.uid());
        return updateRaw(goal);
    }

    @Update("UPDATE goal SET saved = #{saved} WHERE id = #{id} AND user_id = #{uid}")
    int updateSavedOf(@Param("id") long id, @Param("saved") BigDecimal saved, @Param("uid") long uid);

    default int updateSaved(Long id, BigDecimal saved) {
        return id == null ? 0 : updateSavedOf(id, saved, UserContext.uid());
    }

    @Delete("DELETE FROM goal WHERE id = #{id} AND user_id = #{uid}")
    int deleteByIdOf(@Param("id") long id, @Param("uid") long uid);

    default int deleteById(Long id) {
        return id == null ? 0 : deleteByIdOf(id, UserContext.uid());
    }
}