package com.iooi.ledger.mapper;

import com.iooi.ledger.auth.UserContext;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 用户设置。原来是全局单行的 setting 表，多用户之后换成 user_setting，
 * 主键是 (user_id, k)，同一个键在不同用户下各存各的。
 */
@Mapper
public interface SettingMapper {

    @Select("SELECT v FROM user_setting WHERE user_id = #{uid} AND k = #{k}")
    String selectOf(@Param("k") String k, @Param("uid") long uid);

    default String select(String k) {
        return selectOf(k, UserContext.uid());
    }

    @Insert("INSERT INTO user_setting(user_id, k, v) VALUES(#{uid}, #{k}, #{v})")
    int insertOf(@Param("k") String k, @Param("v") String v, @Param("uid") long uid);

    default int insert(String k, String v) {
        return insertOf(k, v, UserContext.uid());
    }

    @Update("UPDATE user_setting SET v = #{v} WHERE user_id = #{uid} AND k = #{k}")
    int updateOf(@Param("k") String k, @Param("v") String v, @Param("uid") long uid);

    default int update(String k, String v) {
        return updateOf(k, v, UserContext.uid());
    }
}