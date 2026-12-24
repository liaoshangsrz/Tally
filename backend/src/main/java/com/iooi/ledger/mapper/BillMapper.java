package com.iooi.ledger.mapper;

import com.iooi.ledger.auth.UserContext;
import com.iooi.ledger.entity.Bill;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 账单。
 * 所有读写都带 user_id：账本 id 本身全局唯一，但一旦有人把别的账本号塞进参数，
 * 只靠 ledger_id 是拦不住的，多一道 user_id 才是真的隔离。
 */
@Mapper
public interface BillMapper {

    @Select("SELECT * FROM bill WHERE user_id = #{uid} AND ledger_id = #{ledger} "
            + "AND YEAR(bill_date) = #{year} AND MONTH(bill_date) = #{month} "
            + "ORDER BY bill_date DESC, bill_time DESC, id DESC")
    List<Bill> selectByMonthOf(@Param("year") int year, @Param("month") int month,
                               @Param("ledger") long ledger, @Param("uid") long uid);

    default List<Bill> selectByMonth(int year, int month, long ledger) {
        return selectByMonthOf(year, month, ledger, UserContext.uid());
    }

    @Select("SELECT * FROM bill WHERE id = #{id} AND user_id = #{uid}")
    Bill selectByIdOf(@Param("id") long id, @Param("uid") long uid);

    default Bill selectById(Long id) {
        return id == null ? null : selectByIdOf(id, UserContext.uid());
    }

    /** 统计页要跨月/跨年，按日期区间一次取回，聚合放在前端做 */
    @Select("SELECT * FROM bill WHERE user_id = #{uid} AND ledger_id = #{ledger} "
            + "AND bill_date >= #{from} AND bill_date <= #{to} "
            + "ORDER BY bill_date DESC, bill_time DESC, id DESC")
    List<Bill> selectByRangeOf(@Param("from") String from, @Param("to") String to,
                               @Param("ledger") long ledger, @Param("uid") long uid);

    default List<Bill> selectByRange(String from, String to, long ledger) {
        return selectByRangeOf(from, to, ledger, UserContext.uid());
    }

    @Select("SELECT COALESCE(SUM(amount), 0) FROM bill "
            + "WHERE user_id = #{uid} AND ledger_id = #{ledger} "
            + "AND YEAR(bill_date) = #{year} AND MONTH(bill_date) = #{month} AND amount > 0")
    BigDecimal sumIncomeOf(@Param("year") int year, @Param("month") int month,
                           @Param("ledger") long ledger, @Param("uid") long uid);

    default BigDecimal sumIncome(int year, int month, long ledger) {
        return sumIncomeOf(year, month, ledger, UserContext.uid());
    }

    @Select("SELECT COALESCE(SUM(-amount), 0) FROM bill "
            + "WHERE user_id = #{uid} AND ledger_id = #{ledger} "
            + "AND YEAR(bill_date) = #{year} AND MONTH(bill_date) = #{month} AND amount < 0")
    BigDecimal sumExpenseOf(@Param("year") int year, @Param("month") int month,
                            @Param("ledger") long ledger, @Param("uid") long uid);

    default BigDecimal sumExpense(int year, int month, long ledger) {
        return sumExpenseOf(year, month, ledger, UserContext.uid());
    }

    /** 只统计计入预算的支出，用来算预算剩余 */
    @Select("SELECT COALESCE(SUM(-amount), 0) FROM bill "
            + "WHERE user_id = #{uid} AND ledger_id = #{ledger} "
            + "AND YEAR(bill_date) = #{year} AND MONTH(bill_date) = #{month} "
            + "AND amount < 0 AND COALESCE(in_budget, 1) = 1")
    BigDecimal sumBudgetExpenseOf(@Param("year") int year, @Param("month") int month,
                                  @Param("ledger") long ledger, @Param("uid") long uid);

    default BigDecimal sumBudgetExpense(int year, int month, long ledger) {
        return sumBudgetExpenseOf(year, month, ledger, UserContext.uid());
    }

    @Select("SELECT COUNT(*) FROM bill WHERE user_id = #{uid} AND ledger_id = #{ledger} "
            + "AND YEAR(bill_date) = #{year} AND MONTH(bill_date) = #{month}")
    int countByMonthOf(@Param("year") int year, @Param("month") int month,
                       @Param("ledger") long ledger, @Param("uid") long uid);

    default int countByMonth(int year, int month, long ledger) {
        return countByMonthOf(year, month, ledger, UserContext.uid());
    }

    /** 按一级分类汇总支出，用于统计页 */
    @Select("SELECT cat_name AS name, SUM(-amount) AS value FROM bill "
            + "WHERE user_id = #{uid} AND ledger_id = #{ledger} "
            + "AND YEAR(bill_date) = #{year} AND MONTH(bill_date) = #{month} AND amount < 0 "
            + "GROUP BY cat_name ORDER BY value DESC")
    List<Map<String, Object>> expenseByCatOf(@Param("year") int year, @Param("month") int month,
                                             @Param("ledger") long ledger, @Param("uid") long uid);

    default List<Map<String, Object>> expenseByCat(int year, int month, long ledger) {
        return expenseByCatOf(year, month, ledger, UserContext.uid());
    }

    /** 取有记录的日期，月份列表在 Service 里汇总，避免数据库方言差异 */
    @Select("SELECT DISTINCT bill_date FROM bill WHERE user_id = #{uid} AND ledger_id = #{ledger} "
            + "ORDER BY bill_date DESC")
    List<java.time.LocalDate> selectDatesOf(@Param("ledger") long ledger, @Param("uid") long uid);

    default List<java.time.LocalDate> selectDates(long ledger) {
        return selectDatesOf(ledger, UserContext.uid());
    }

    @Insert("INSERT INTO bill(user_id, ledger_id, bill_date, bill_time, cat_key, cat_name, sub_key, sub_name, "
            + "note, amount, account, in_budget, picture, tag, reimb, count_flow, created_at) "
            + "VALUES(#{userId}, #{ledgerId}, #{billDate}, #{billTime}, #{catKey}, #{catName}, #{subKey}, #{subName}, "
            + "#{note}, #{amount}, #{account}, #{inBudget}, #{picture}, #{tag}, #{reimb}, #{countFlow}, CURRENT_TIMESTAMP)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRaw(Bill bill);

    default int insert(Bill bill) {
        bill.setUserId(UserContext.uid());
        return insertRaw(bill);
    }

    /** 导入专用：带 id 就保留原账单 ID，带 createdAt 就保留创建时间，缺省走自增/当前时间 */
    @Insert("<script>"
            + "INSERT INTO bill("
            + "<if test='id != null'>id, </if>"
            + "user_id, ledger_id, bill_date, bill_time, cat_key, cat_name, sub_key, sub_name, "
            + "note, amount, account, in_budget, picture, tag, reimb, count_flow, created_at) VALUES("
            + "<if test='id != null'>#{id}, </if>"
            + "#{userId}, #{ledgerId}, #{billDate}, #{billTime}, #{catKey}, #{catName}, #{subKey}, #{subName}, "
            + "#{note}, #{amount}, #{account}, #{inBudget}, #{picture}, #{tag}, #{reimb}, #{countFlow}, "
            + "<choose><when test='createdAt != null'>#{createdAt}</when><otherwise>CURRENT_TIMESTAMP</otherwise></choose>)"
            + "</script>")
    int insertImportedRaw(Bill bill);

    default int insertImported(Bill bill) {
        bill.setUserId(UserContext.uid());
        return insertImportedRaw(bill);
    }

    @Update("UPDATE bill SET ledger_id = #{ledgerId}, bill_date = #{billDate}, bill_time = #{billTime}, "
            + "cat_key = #{catKey}, cat_name = #{catName}, sub_key = #{subKey}, sub_name = #{subName}, "
            + "note = #{note}, amount = #{amount}, account = #{account}, in_budget = #{inBudget}, "
            + "picture = #{picture}, tag = #{tag}, reimb = #{reimb}, count_flow = #{countFlow} "
            + "WHERE id = #{id} AND user_id = #{userId}")
    int updateRaw(Bill bill);

    default int update(Bill bill) {
        bill.setUserId(UserContext.uid());
        return updateRaw(bill);
    }

    @Delete("DELETE FROM bill WHERE id = #{id} AND user_id = #{uid}")
    int deleteByIdOf(@Param("id") long id, @Param("uid") long uid);

    default int deleteById(Long id) {
        return id == null ? 0 : deleteByIdOf(id, UserContext.uid());
    }

    /** 分类管理里删二级之前先看有没有账单在用 */
    @Select("SELECT COUNT(*) FROM bill WHERE user_id = #{uid} AND sub_key = #{subKey}")
    int countBySubKeyOf(@Param("subKey") String subKey, @Param("uid") long uid);

    default int countBySubKey(String subKey) {
        return countBySubKeyOf(subKey, UserContext.uid());
    }

    /** 改名顺手把历史账单上的名字一起改掉 */
    @Update("UPDATE bill SET sub_name = #{subName} WHERE user_id = #{uid} AND sub_key = #{subKey}")
    int renameSubOf(@Param("subKey") String subKey, @Param("subName") String subName, @Param("uid") long uid);

    default int renameSub(String subKey, String subName) {
        return renameSubOf(subKey, subName, UserContext.uid());
    }

    /** 标签按逗号分隔存在 tag 里，查某个标签要按完整 token 匹配 */
    @Select("SELECT * FROM bill WHERE user_id = #{uid} "
            + "AND LOCATE(CONCAT(',', #{name}, ','), CONCAT(',', COALESCE(tag, ''), ',')) > 0")
    List<Bill> selectByTagOf(@Param("name") String name, @Param("uid") long uid);

    default List<Bill> selectByTag(String name) {
        return selectByTagOf(name, UserContext.uid());
    }

    @Update("UPDATE bill SET tag = #{tag} WHERE id = #{id} AND user_id = #{uid}")
    int updateTagByIdOf(@Param("id") Long id, @Param("tag") String tag, @Param("uid") long uid);

    default int updateTagById(Long id, String tag) {
        return updateTagByIdOf(id, tag, UserContext.uid());
    }

    /** 账户改名：账单里存的是账户名，需要跟着改 */
    @Update("UPDATE bill SET account = #{to} WHERE user_id = #{uid} AND account = #{from}")
    int renameAccountOf(@Param("from") String from, @Param("to") String to, @Param("uid") long uid);

    default int renameAccount(String from, String to) {
        return renameAccountOf(from, to, UserContext.uid());
    }

    @Select("SELECT COUNT(*) FROM bill WHERE user_id = #{uid} AND account = #{name}")
    int countByAccountOf(@Param("name") String name, @Param("uid") long uid);

    default int countByAccount(String name) {
        return countByAccountOf(name, UserContext.uid());
    }
}