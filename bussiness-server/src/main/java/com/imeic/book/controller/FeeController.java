package com.imeic.book.controller;

import com.imeic.book.common.CurrentUser;
import com.imeic.book.common.Result;
import com.imeic.book.common.RoleGuard;
import com.imeic.book.entity.FeeRecord;
import com.imeic.book.entity.User;
import com.imeic.book.service.FeeService;
import com.imeic.book.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 费用接口：本人欠费明细 / 全馆费用对账 / 缴费登记
 */
@RestController
@RequestMapping("/api/fees")
public class FeeController {

    @Autowired
    private FeeService feeService;

    @Autowired
    private LogService logService;

    @GetMapping("/mine")
    public Result<List<FeeRecord>> mine(HttpServletRequest request) {
        User user = CurrentUser.get(request);
        return Result.ok(feeService.listMine(user.getId()));
    }

    @GetMapping
    public Result<List<FeeRecord>> all(HttpServletRequest request) {
        User viewer = CurrentUser.get(request);
        RoleGuard.requirePerm(viewer, "finance:view", "仅财务管理员可查看全馆费用明细（管理员不介入财务账目）");
        return Result.ok(feeService.listAll());
    }

    @PostMapping("/{id}/pay")
    public Result<FeeRecord> pay(@PathVariable Long id, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        FeeRecord fee = feeService.pay(id, operator);
        logService.recordOperation(operator, "fee:pay", "FeeRecord", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1, "登记缴费", CurrentUser.clientIp(request));
        return Result.ok(fee);
    }
}
