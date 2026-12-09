package com.imeic.library.service;

import com.imeic.library.entity.BorrowRecord;
import com.imeic.library.entity.User;

import java.util.List;
import java.util.Map;

public interface BorrowService {
    /** 借书：校验账号状态/黑名单/欠费/册数上限/库存/重复借阅，条件扣减库存；borrowDays 为读者自选借期，空则用默认天数 */
    void borrow(Integer bookId, Integer borrowDays, User currentUser);

    /** 借阅选项：返回最大可借天数与默认天数，供前端选择借期 */
    Map<String, Object> borrowOptions();

    /** 还书：读者只能还本人记录，馆员/管理员可代还；事务内结算费用、回补库存、通知排队 */
    void returnBook(Long recordId, User currentUser);

    /** 续借：未逾期、未达续借上限、无预约排队方可续借 */
    void renew(Long recordId, User currentUser);

    /** 查询借阅记录：管理员看全部，读者看自己的 */
    List<BorrowRecord> listRecords(User currentUser);

    /** 借阅统计数据 */
    Map<String, Object> statistics();
}
