package com.imeic.library.service;

import com.imeic.library.entity.BorrowRecord;
import com.imeic.library.entity.User;

import java.util.List;
import java.util.Map;

public interface BorrowService {
    /** 借书 */
    void borrow(Integer bookId, User currentUser);
    /** 还书 */
    void returnBook(Long recordId, User currentUser);
    /** 查询借阅记录：管理员看全部，读者看自己的 */
    List<BorrowRecord> listRecords(User currentUser);
    /** 借阅统计数据 */
    Map<String, Object> statistics();
}
