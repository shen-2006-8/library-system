package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.entity.FeeRecord;
import com.imeic.library.entity.User;
import com.imeic.library.service.AuthService;
import com.imeic.library.service.FeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 费用接口：读者查看本人欠费明细；财务查看全部流水并登记缴费。
 * 职责分离：图书管理员、系统管理员均不接触财务缴费。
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

    /** 全部费用明细（仅财务只读） */
    @GetMapping("/librarian/fees")
    @PreAuthorize("hasRole('FINANCE')")
    public Result<List<FeeRecord>> listAll() {
        return Result.ok(feeService.listAll());
    }

    /** 登记缴费（仅财务办理，UNPAID→PAID） */
    @PostMapping("/librarian/fees/{id}/pay")
    @OperationLog(action = "fee:pay", targetType = "FeeRecord")
    @PreAuthorize("hasRole('FINANCE')")
    public Result<Void> pay(@PathVariable Long id) {
        feeService.pay(id, currentUser());
        return Result.ok();
    }
}
