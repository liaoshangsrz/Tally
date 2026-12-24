package com.iooi.ledger.mapper;

import com.iooi.ledger.auth.UserContext;
import com.iooi.ledger.entity.Tag;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface TagMapper {

    /** 顺带数一下每个标签下有几笔账，数的时候也要限定在自己名下 */
    @Select("SELECT t.*, (SELECT COUNT(*) FROM bill b WHERE b.user_id = t.user_id "
            + "AND LOCATE(CONCAT(',', t.name, ','), CONCAT(',', COALESCE(b.tag, ''), ',')) > 0) AS count "
            + "FROM tag t WHERE t.user_id = #{uid} ORDER BY t.id ASC")
    List<Tag> selectAllOf(@Param("uid") long uid);

    default List<Tag> selectAll() {
        return selectAllOf(UserContext.uid());
    }

    @Select("SELECT * FROM tag WHERE user_id = #{uid} AND name = #{name}")
    Tag selectByNameOf(@Param("name") String name, @Param("uid") long uid);

    default Tag selectByName(String name) {
        return selectByNameOf(name, UserContext.uid());
    }

    @Insert("INSERT INTO tag(user_id, name, color) VALUES(#{userId}, #{name}, #{color})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRaw(Tag tag);

    default int insert(Tag tag) {
        tag.setUserId(UserContext.uid());
        return insertRaw(tag);
    }

    @Update("UPDATE tag SET name = #{name}, color = #{color} WHERE id = #{id} AND user_id = #{userId}")
    int updateRaw(Tag tag);

    default int update(Tag tag) {
        tag.setUserId(UserContext.uid());
        return updateRaw(tag);
    }

    @Delete("DELETE FROM tag WHERE id = #{id} AND user_id = #{uid}")
    int deleteByIdOf(@Param("id") long id, @Param("uid") long uid);

    default int deleteById(Long id) {
        return id == null ? 0 : deleteByIdOf(id, UserContext.uid());
    }
}