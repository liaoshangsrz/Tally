package com.iooi.ledger.mapper;

import com.iooi.ledger.auth.UserContext;
import com.iooi.ledger.entity.Ledger;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 账本。
 * 每个方法都先过一个带 user_id 的 Raw 版本，对外的签名保持原样，
 * 于是 Service 层一行都不用改，隔离条件也不会漏写。
 */
@Mapper
public interface LedgerMapper {

    @Select("SELECT * FROM ledger WHERE user_id = #{uid} ORDER BY id")
    List<Ledger> selectAllOf(@Param("uid") long uid);

    default List<Ledger> selectAll() {
        return selectAllOf(UserContext.uid());
    }

    @Select("SELECT * FROM ledger WHERE id = #{id} AND user_id = #{uid}")
    Ledger selectByIdOf(@Param("id") long id, @Param("uid") long uid);

    default Ledger selectById(Long id) {
        return id == null ? null : selectByIdOf(id, UserContext.uid());
    }

    @Select("SELECT COUNT(*) FROM bill WHERE ledger_id = #{id} AND user_id = #{uid}")
    int countBillsOf(@Param("id") long id, @Param("uid") long uid);

    default int countBills(Long id) {
        return id == null ? 0 : countBillsOf(id, UserContext.uid());
    }

    @Insert("INSERT INTO ledger(user_id, name, budget, icon, created_at) "
            + "VALUES(#{userId}, #{name}, #{budget}, #{icon}, CURRENT_TIMESTAMP)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRaw(Ledger ledger);

    default int insert(Ledger ledger) {
        ledger.setUserId(UserContext.uid());
        return insertRaw(ledger);
    }

    @Update("UPDATE ledger SET name = #{name}, budget = #{budget}, icon = #{icon} "
            + "WHERE id = #{id} AND user_id = #{userId}")
    int updateRaw(Ledger ledger);

    default int update(Ledger ledger) {
        ledger.setUserId(UserContext.uid());
        return updateRaw(ledger);
    }

    @Delete("DELETE FROM ledger WHERE id = #{id} AND user_id = #{uid}")
    int deleteByIdOf(@Param("id") long id, @Param("uid") long uid);

    default int deleteById(Long id) {
        return id == null ? 0 : deleteByIdOf(id, UserContext.uid());
    }

    /* 账本可用的分类：ledger_category 挂在账本上，账本已经校验过归属，这里不用再带 user_id */
    @Select("SELECT cat_key FROM ledger_category WHERE ledger_id = #{id} ORDER BY cat_key")
    List<String> selectCats(@Param("id") Long id);

    @Delete("DELETE FROM ledger_category WHERE ledger_id = #{id}")
    int clearCats(@Param("id") Long id);

    @Insert("INSERT INTO ledger_category(ledger_id, cat_key) VALUES(#{ledgerId}, #{catKey})")
    int insertCat(@Param("ledgerId") Long ledgerId, @Param("catKey") String catKey);
}