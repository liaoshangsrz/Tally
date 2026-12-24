package com.iooi.ledger.mapper;

import com.iooi.ledger.auth.UserContext;
import com.iooi.ledger.entity.CatBudgetRow;
import com.iooi.ledger.entity.Category;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface CategoryMapper {

    @Select("SELECT * FROM category WHERE user_id = #{uid} AND kind = #{kind} ORDER BY sort_no ASC, id ASC")
    List<Category> selectByKindOf(@Param("kind") String kind, @Param("uid") long uid);

    default List<Category> selectByKind(String kind) {
        return selectByKindOf(kind, UserContext.uid());
    }

    /** 一级分类清单（预算页要按一级分类摊预算） */
    @Select("SELECT cat_key, cat_name, MIN(sort_no) AS sort_no "
            + "FROM category WHERE user_id = #{uid} AND kind = #{kind} "
            + "GROUP BY cat_key, cat_name ORDER BY sort_no ASC")
    List<CatBudgetRow> selectGroupsOf(@Param("kind") String kind, @Param("uid") long uid);

    default List<CatBudgetRow> selectGroups(String kind) {
        return selectGroupsOf(kind, UserContext.uid());
    }

    @Select("SELECT * FROM category WHERE user_id = #{uid} AND sub_key = #{subKey}")
    Category selectBySubKeyOf(@Param("subKey") String subKey, @Param("uid") long uid);

    default Category selectBySubKey(String subKey) {
        return selectBySubKeyOf(subKey, UserContext.uid());
    }

    @Select("SELECT COALESCE(MAX(sort_no), 0) FROM category WHERE user_id = #{uid} AND cat_key = #{catKey}")
    int maxSortOf(@Param("catKey") String catKey, @Param("uid") long uid);

    default int maxSort(String catKey) {
        return maxSortOf(catKey, UserContext.uid());
    }

    @Insert("INSERT INTO category(user_id, cat_key, cat_name, sub_key, sub_name, kind, sort_no) "
            + "VALUES(#{userId}, #{catKey}, #{catName}, #{subKey}, #{subName}, #{kind}, #{sortNo})")
    int insertRaw(Category category);

    default int insert(Category category) {
        category.setUserId(UserContext.uid());
        return insertRaw(category);
    }

    @Update("UPDATE category SET sub_name = #{subName} WHERE user_id = #{uid} AND sub_key = #{subKey}")
    int updateNameOf(@Param("subKey") String subKey, @Param("subName") String subName, @Param("uid") long uid);

    default int updateName(String subKey, String subName) {
        return updateNameOf(subKey, subName, UserContext.uid());
    }

    @Delete("DELETE FROM category WHERE user_id = #{uid} AND sub_key = #{subKey}")
    int deleteBySubKeyOf(@Param("subKey") String subKey, @Param("uid") long uid);

    default int deleteBySubKey(String subKey) {
        return deleteBySubKeyOf(subKey, UserContext.uid());
    }
}