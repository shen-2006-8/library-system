package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.entity.FeeRecord;
import com.imeic.library.entity.User;
import com.imeic.library.service.AuthService;
import com.imeic.library.service.FeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 费用接口：读者查看本人欠费明细；馆员/管理员查看全部并登记缴费。
 */
@RestController
@RequiredArgsConstructor
public class FeeController {

    private final FeeService feeService;
    private final AuthService authService;

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return authService.getCurrentUser(auth.getName());
    }

    /** 我的欠费明细 */
    @GetMapping("/fees/mine")
    public Result<Map<String, Object>> mine() {
        User user = currentUser();
        List<FeeRecord> records = feeService.listMine(user.getId());
        Map<String, Object> data = Map.of(
                "records", records,
                "unpaidTotal", feeService.unpaidTotal(user.getId()),
                "hasUnpaid", feeService.hasUnpaid(user.getId()));
        return Result.ok(data);
    }

    /** 全部费用明细（馆员/管理员） */
    @GetMapping("/librarian/fees")
    public Result<List<FeeRecord>> listAll() {
        return Result.ok(feeService.listAll());
    }

    /** 登记缴费（馆员/管理员） */
    @PostMapping("/librarian/fees/{id}/pay")
    @OperationLog(action = "borrow:manage", targetType = "FeeRecord")
    public Result<Void> pay(@PathVariable Long id) {
        feeService.pay(id, currentUser());
        return Result.ok();
    }
}
