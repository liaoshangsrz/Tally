package com.iooi.ledger.mapper;

import com.iooi.ledger.entity.User;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 用户表。这张表本身不按 user_id 过滤——登录时还没有身份。
 */
@Mapper
public interface UserMapper {

    @Select("SELECT * FROM app_user WHERE username = #{username}")
    User selectByName(@Param("username") String username);

    @Select("SELECT * FROM app_user WHERE id = #{id}")
    User selectById(@Param("id") long id);

    @Select("SELECT * FROM app_user WHERE halo_user = #{haloUser}")
    User selectByHalo(@Param("haloUser") String haloUser);

    @Select("SELECT COUNT(*) FROM app_user")
    int countAll();

    @Insert("INSERT INTO app_user(username, password, nickname, is_demo, created_at) "
            + "VALUES(#{username}, #{password}, #{nickname}, #{isDemo}, CURRENT_TIMESTAMP)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);

    @Update("UPDATE app_user SET last_login = CURRENT_TIMESTAMP WHERE id = #{id}")
    int touch(@Param("id") long id);

    @Update("UPDATE app_user SET nickname = #{nickname} WHERE id = #{id}")
    int updateNickname(@Param("id") long id, @Param("nickname") String nickname);

    @Update("UPDATE app_user SET password = #{password} WHERE id = #{id}")
    int updatePassword(@Param("id") long id, @Param("password") String password);

    @Update("UPDATE app_user SET halo_user = #{haloUser,jdbcType=VARCHAR} WHERE id = #{id}")
    int bindHalo(@Param("id") long id, @Param("haloUser") String haloUser);

    /** 新手引导走完没：0 是新号，1 是已设过账本和预算 */
    @Update("UPDATE app_user SET onboarded = #{onboarded} WHERE id = #{id}")
    int markOnboarded(@Param("id") long id, @Param("onboarded") int onboarded);

    /** AI 总开关，1 开 0 关 */
    @Update("UPDATE app_user SET ai_enabled = #{enabled} WHERE id = #{id}")
    int setAiEnabled(@Param("id") long id, @Param("enabled") int enabled);

    /** 演示账号的注册时间回填到最早一笔流水之前，避免「注册 1 天、累计记账 70 天」的矛盾 */
    @Update("UPDATE app_user SET created_at = #{createdAt} WHERE id = #{id}")
    int setDemoCreatedAt(@Param("id") long id, @Param("createdAt") String createdAt);

    /** 过期的演示账号：按最近一次登录时间算，满 24 小时就回收 */
    @Select("SELECT id FROM app_user WHERE is_demo = 1 AND COALESCE(last_login, created_at) < #{before}")
    List<Long> selectExpiredDemo(@Param("before") String before);

    @Delete("DELETE FROM app_user WHERE id = #{id}")
    int deleteById(@Param("id") long id);
}