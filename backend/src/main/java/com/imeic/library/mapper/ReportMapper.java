package com.imeic.library.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 统计报表只读聚合 Mapper：不写 borrow_record，仅查询聚合。
 * 时间参数 start/end 格式 yyyy-MM-dd，闭区间；为空表示不限。
 */
@Mapper
public interface ReportMapper {

    /** 借阅量趋势（按日/月分组） */
    @Select("SELECT DATE_FORMAT(br.borrow_date, #{fmt}) AS period, COUNT(*) AS count " +
            "FROM borrow_record br " +
            "WHERE (#{start} IS NULL OR br.borrow_date >= #{start}) " +
            "  AND (#{end} IS NULL OR br.borrow_date <= #{end}) " +
            "GROUP BY DATE_FORMAT(br.borrow_date, #{fmt}) ORDER BY period")
    List<Map<String, Object>> countTrend(@Param("start") String start, @Param("end") String end,
                                         @Param("fmt") String fmt);

    /** 热门图书 TOP：统计周期内借阅次数排序 */
    @Select("SELECT b.id AS bookId, b.bookname, b.category, b.stock, b.price, " +
            "       COUNT(br.id) AS borrowCount " +
            "FROM borrow_record br LEFT JOIN bookinfo b ON br.book_id = b.id " +
            "WHERE (#{start} IS NULL OR br.borrow_date >= #{start}) " +
            "  AND (#{end} IS NULL OR br.borrow_date <= #{end}) " +
            "GROUP BY b.id, b.bookname, b.category, b.stock, b.price " +
            "ORDER BY borrowCount DESC, b.id ASC LIMIT #{limit}")
    List<Map<String, Object>> topBooks(@Param("start") String start, @Param("end") String end,
                                        @Param("limit") int limit);

    /** 整体资源利用率：在借 / 库存总量 */
    @Select("SELECT " +
            "  (SELECT COUNT(*) FROM bookinfo) AS totalBooks, " +
            "  (SELECT COALESCE(SUM(stock),0) FROM bookinfo) AS totalStock, " +
            "  (SELECT COUNT(*) FROM borrow_record WHERE active = 1) AS borrowed, " +
            "  (SELECT COUNT(*) FROM borrow_record) AS totalBorrow")
    Map<String, Object> utilizationOverall();

    /** 按分类的在借与库存 */
    @Select("SELECT COALESCE(b.category, '未分类') AS category, " +
            "       COUNT(DISTINCT b.id) AS bookCount, " +
            "       COALESCE(SUM(b.stock),0) AS stock, " +
            "       COUNT(br.id) AS borrowCount " +
            "FROM bookinfo b LEFT JOIN borrow_record br ON br.book_id = b.id AND br.active = 1 " +
            "GROUP BY COALESCE(b.category, '未分类') ORDER BY borrowCount DESC")
    List<Map<String, Object>> utilizationByCategory();

    /** 采购建议：低库存且借阅次数达标（算法可解释：库存<=阈值 且 借阅次数>=阈值） */
    @Select("SELECT b.id AS bookId, b.bookname, b.category, b.stock, b.price, " +
            "       COUNT(br.id) AS borrowCount " +
            "FROM bookinfo b LEFT JOIN borrow_record br ON br.book_id = b.id " +
            "GROUP BY b.id, b.bookname, b.category, b.stock, b.price " +
            "HAVING b.stock <= #{lowStock} AND borrowCount >= #{minBorrow} " +
            "ORDER BY borrowCount DESC, b.stock ASC")
    List<Map<String, Object>> purchaseSuggest(@Param("lowStock") int lowStock,
                                              @Param("minBorrow") int minBorrow);

    /** 到馆人次近似：成功登录 / 借阅行为两类按日汇总（跨渠道不去重） */
    @Select("SELECT d.day AS period, " +
            "  (SELECT COUNT(*) FROM login_log l WHERE l.success = 1 AND DATE(l.create_time) = d.day) AS loginVisits, " +
            "  (SELECT COUNT(*) FROM borrow_record br WHERE br.borrow_date = d.day) AS borrowVisits " +
            "FROM (SELECT DISTINCT DATE(create_time) AS day FROM login_log " +
            "      UNION SELECT DISTINCT borrow_date FROM borrow_record) d " +
            "WHERE (#{start} IS NULL OR d.day >= #{start}) AND (#{end} IS NULL OR d.day <= #{end}) " +
            "ORDER BY d.day")
    List<Map<String, Object>> visitsByDay(@Param("start") String start, @Param("end") String end);

    /** 财务对账概览：欠费/缴费汇总 */
    @Select("SELECT " +
            "  COALESCE(SUM(CASE WHEN fee_status='UNPAID' THEN overdue_fee ELSE 0 END),0) AS unpaidFee, " +
            "  COALESCE(SUM(CASE WHEN fee_status='PAID' THEN overdue_fee ELSE 0 END),0) AS paidFee, " +
            "  COUNT(CASE WHEN fee_status='UNPAID' THEN 1 END) AS unpaidRecords, " +
            "  COUNT(DISTINCT CASE WHEN fee_status='UNPAID' THEN user_id END) AS unpaidUsers " +
            "FROM borrow_record")
    Map<String, Object> financeOverview();

    /** 欠费明细（按用户聚合） */
    @Select("SELECT br.user_id AS userId, u.username, u.real_name AS realName, " +
            "       COUNT(*) AS unpaidRecords, COALESCE(SUM(br.overdue_fee),0) AS unpaidFee " +
            "FROM borrow_record br LEFT JOIN users u ON br.user_id = u.id " +
            "WHERE br.fee_status = 'UNPAID' AND br.overdue_fee > 0 " +
            "GROUP BY br.user_id, u.username, u.real_name ORDER BY unpaidFee DESC")
    List<Map<String, Object>> unpaidDetails();

    /** 借阅流水导出明细（带书名/读者） */
    @Select("SELECT br.id, b.bookname, u.username, br.borrow_date AS borrowDate, " +
            "       br.due_date AS dueDate, br.return_date AS returnDate, br.status, " +
            "       br.renew_count AS renewCount, br.overdue_fee AS overdueFee, br.fee_status AS feeStatus " +
            "FROM borrow_record br " +
            "LEFT JOIN bookinfo b ON br.book_id = b.id " +
            "LEFT JOIN users u ON br.user_id = u.id " +
            "WHERE (#{start} IS NULL OR br.borrow_date >= #{start}) " +
            "  AND (#{end} IS NULL OR br.borrow_date <= #{end}) " +
            "ORDER BY br.borrow_date DESC, br.id DESC")
    List<Map<String, Object>> borrowDetailExport(@Param("start") String start, @Param("end") String end);

    /** 一致性校验：借阅流水总条数（报表口径应与该值对齐） */
    @Select("SELECT COUNT(*) FROM borrow_record")
    long totalBorrowCount();

    /** 系统访问趋势：成功登录按日汇总（管理员看板） */
    @Select("SELECT DATE(create_time) AS period, COUNT(*) AS count " +
            "FROM login_log " +
            "WHERE success = 1 AND (#{start} IS NULL OR DATE(create_time) >= #{start}) " +
            "GROUP BY DATE(create_time) ORDER BY period")
    List<Map<String, Object>> loginTrend(@Param("start") String start);

    /** 借阅趋势：按日汇总（图书管理员看板） */
    @Select("SELECT DATE(borrow_date) AS period, COUNT(*) AS count " +
            "FROM borrow_record " +
            "WHERE (#{start} IS NULL OR borrow_date >= #{start}) " +
            "GROUP BY DATE(borrow_date) ORDER BY period")
    List<Map<String, Object>> borrowTrend(@Param("start") String start);

    /** 财务收入趋势：已缴费按日汇总金额（财务看板） */
    @Select("SELECT DATE(pay_time) AS period, COALESCE(SUM(amount),0) AS amount " +
            "FROM fee_record " +
            "WHERE status = 'PAID' AND pay_time IS NOT NULL " +
            "AND (#{start} IS NULL OR DATE(pay_time) >= #{start}) " +
            "GROUP BY DATE(pay_time) ORDER BY period")
    List<Map<String, Object>> incomeTrend(@Param("start") String start);

    /** 读者个人借阅分类占比（联表图书分类） */
    @Select("SELECT COALESCE(b.category, '未分类') AS category, COUNT(*) AS count " +
            "FROM borrow_record br LEFT JOIN bookinfo b ON br.book_id = b.id " +
            "WHERE br.user_id = #{userId} " +
            "GROUP BY COALESCE(b.category, '未分类') ORDER BY count DESC")
    List<Map<String, Object>> readerCategoryShare(@Param("userId") Long userId);

    /** 费用状态笔数分布（财务看板饼图） */
    @Select("SELECT status, COUNT(*) AS count FROM fee_record GROUP BY status")
    List<Map<String, Object>> feeStatusCount();
}
