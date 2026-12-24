package com.iooi.ledger.mapper;

import com.iooi.ledger.auth.UserContext;
import com.iooi.ledger.entity.CatBudget;
import com.iooi.ledger.entity.CatUsage;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface BudgetMapper {

    @Select("SELECT budget FROM ledger WHERE id = #{ledgerId} AND user_id = #{uid}")
    BigDecimal selectLedgerBudgetOf(@Param("ledgerId") long ledgerId, @Param("uid") long uid);

    default BigDecimal selectLedgerBudget(Long ledgerId) {
        return ledgerId == null ? null : selectLedgerBudgetOf(ledgerId, UserContext.uid());
    }

    @Update("UPDATE ledger SET budget = #{budget} WHERE id = #{ledgerId} AND user_id = #{uid}")
    int updateLedgerBudgetOf(@Param("ledgerId") long ledgerId, @Param("budget") BigDecimal budget,
                             @Param("uid") long uid);

    default int updateLedgerBudget(Long ledgerId, BigDecimal budget) {
        return ledgerId == null ? 0 : updateLedgerBudgetOf(ledgerId, budget, UserContext.uid());
    }

    @Select("SELECT * FROM budget_cat WHERE user_id = #{uid} AND ledger_id = #{ledgerId}")
    List<CatBudget> selectCatsOf(@Param("ledgerId") long ledgerId, @Param("uid") long uid);

    default List<CatBudget> selectCats(Long ledgerId) {
        return ledgerId == null ? java.util.Collections.emptyList() : selectCatsOf(ledgerId, UserContext.uid());
    }

    @Insert("INSERT INTO budget_cat(user_id, ledger_id, cat_key, amount) "
            + "VALUES(#{userId}, #{ledgerId}, #{catKey}, #{amount})")
    int insertCatRaw(CatBudget b);

    default int insertCat(CatBudget b) {
        b.setUserId(UserContext.uid());
        return insertCatRaw(b);
    }

    @Update("UPDATE budget_cat SET amount = #{amount} "
            + "WHERE user_id = #{uid} AND ledger_id = #{ledgerId} AND cat_key = #{catKey}")
    int updateCatOf(@Param("ledgerId") long ledgerId, @Param("catKey") String catKey,
                    @Param("amount") BigDecimal amount, @Param("uid") long uid);

    default int updateCat(Long ledgerId, String catKey, BigDecimal amount) {
        return updateCatOf(ledgerId, catKey, amount, UserContext.uid());
    }

    @Delete("DELETE FROM budget_cat WHERE user_id = #{uid} AND ledger_id = #{ledgerId} AND cat_key = #{catKey}")
    int deleteCatOf(@Param("ledgerId") long ledgerId, @Param("catKey") String catKey, @Param("uid") long uid);

    default int deleteCat(Long ledgerId, String catKey) {
        return deleteCatOf(ledgerId, catKey, UserContext.uid());
    }

    @Delete("DELETE FROM budget_cat WHERE user_id = #{uid} AND ledger_id = #{ledgerId}")
    int deleteAllCatsOf(@Param("ledgerId") long ledgerId, @Param("uid") long uid);

    default int deleteAllCats(Long ledgerId) {
        return ledgerId == null ? 0 : deleteAllCatsOf(ledgerId, UserContext.uid());
    }

    /** 本月每个一级分类的预算口径支出合计：只统计计入预算的支出 */
    @Select("SELECT cat_key, cat_name, SUM(-amount) AS used "
            + "FROM bill WHERE user_id = #{uid} AND ledger_id = #{ledgerId} AND amount < 0 "
            + "AND COALESCE(in_budget, 1) = 1 "
            + "AND bill_date BETWEEN #{from} AND #{to} GROUP BY cat_key, cat_name")
    List<CatUsage> sumByCatOf(@Param("ledgerId") long ledgerId, @Param("from") String from,
                              @Param("to") String to, @Param("uid") long uid);

    default List<CatUsage> sumByCat(Long ledgerId, String from, String to) {
        return sumByCatOf(ledgerId, from, to, UserContext.uid());
    }
}