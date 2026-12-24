package com.iooi.ledger.mapper;

import com.iooi.ledger.auth.UserContext;
import com.iooi.ledger.entity.Account;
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
public interface AccountMapper {

    @Select("SELECT * FROM account WHERE user_id = #{uid} ORDER BY sort_no ASC, id ASC")
    List<Account> selectAllOf(@Param("uid") long uid);

    default List<Account> selectAll() {
        return selectAllOf(UserContext.uid());
    }

    @Select("SELECT * FROM account WHERE id = #{id} AND user_id = #{uid}")
    Account selectByIdOf(@Param("id") long id, @Param("uid") long uid);

    default Account selectById(Long id) {
        return id == null ? null : selectByIdOf(id, UserContext.uid());
    }

    /** 某账户在某账本里的全部流水，用来算实时余额 */
    @Select("SELECT COALESCE(SUM(amount), 0) FROM bill "
            + "WHERE user_id = #{uid} AND ledger_id = #{ledger} AND account = #{name}")
    BigDecimal sumFlowOf(@Param("name") String name, @Param("ledger") long ledger, @Param("uid") long uid);

    default BigDecimal sumFlow(String name, long ledger) {
        return sumFlowOf(name, ledger, UserContext.uid());
    }

    @Select("SELECT COUNT(*) FROM account WHERE user_id = #{uid} AND name = #{name}")
    int countByNameOf(@Param("name") String name, @Param("uid") long uid);

    default int countByName(String name) {
        return countByNameOf(name, UserContext.uid());
    }

    @Insert("INSERT INTO account(user_id, name, type, category, icon, card_type, liability, starred, open_balance, sort_no) "
            + "VALUES(#{userId}, #{name}, #{type}, #{category}, #{icon}, #{cardType}, #{liability}, #{starred}, #{openBalance}, #{sortNo})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRaw(Account account);

    default int insert(Account account) {
        account.setUserId(UserContext.uid());
        return insertRaw(account);
    }

    @Update("UPDATE account SET name = #{name}, type = #{type}, category = #{category}, icon = #{icon}, "
            + "card_type = #{cardType}, liability = #{liability}, starred = #{starred}, "
            + "open_balance = #{openBalance}, sort_no = #{sortNo} WHERE id = #{id} AND user_id = #{userId}")
    int updateRaw(Account account);

    default int update(Account account) {
        account.setUserId(UserContext.uid());
        return updateRaw(account);
    }

    @Delete("DELETE FROM account WHERE id = #{id} AND user_id = #{uid}")
    int deleteByIdOf(@Param("id") long id, @Param("uid") long uid);

    default int deleteById(Long id) {
        return id == null ? 0 : deleteByIdOf(id, UserContext.uid());
    }
}