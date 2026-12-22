package com.imeic.book.controller;

import com.imeic.book.common.CurrentUser;
import com.imeic.book.common.Result;
import com.imeic.book.entity.SysApproval;
import com.imeic.book.entity.User;
import com.imeic.book.service.ApprovalService;
import com.imeic.book.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 审批中心接口：提议 / 复核 / 执行 / 驳回 / 撤销
 * 任一事项的提议人与审批人必须不同账号，服务层强制校验。
 */
@RestController
@RequestMapping("/api/approvals")
public class ApprovalController {

    @Autowired
    private ApprovalService approvalService;

    @Autowired
    private LogService logService;

    @GetMapping
    public Result<List<SysApproval>> list(@RequestParam(required = false) String bizType,
                                          @RequestParam(required = false) String status,
                                          HttpServletRequest request) {
        User viewer = CurrentUser.get(request);
        return Result.ok(approvalService.list(viewer, bizType, status));
    }

    @PostMapping
    public Result<SysApproval> propose(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        User proposer = CurrentUser.get(request);
        SysApproval approval = approvalService.propose(proposer, body);
        logService.recordOperation(proposer, "approval:propose", "SysApproval", String.valueOf(approval.getId()),
                request.getMethod(), request.getRequestURI(), approval.getTitle(), 1,
                "提交事项：" + approval.getTitle(), CurrentUser.clientIp(request));
        return Result.ok(approval);
    }

    @PostMapping("/{id}/approve")
    public Result<SysApproval> approve(@PathVariable Long id,
                                       @RequestBody(required = false) Map<String, String> body,
                                       HttpServletRequest request) {
        User approver = CurrentUser.get(request);
        String remark = body == null ? null : body.get("remark");
        SysApproval approval = approvalService.approve(id, approver, remark);
        logService.recordOperation(approver, "approval:approve", "SysApproval", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), remark, 1,
                "复核通过：" + approval.getTitle(), CurrentUser.clientIp(request));
        return Result.ok(approval);
    }

    @PostMapping("/{id}/reject")
    public Result<SysApproval> reject(@PathVariable Long id,
                                      @RequestBody(required = false) Map<String, String> body,
                                      HttpServletRequest request) {
        User approver = CurrentUser.get(request);
        String remark = body == null ? null : body.get("remark");
        SysApproval approval = approvalService.reject(id, approver, remark);
        logService.recordOperation(approver, "approval:reject", "SysApproval", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), remark, 0,
                "复核驳回：" + approval.getTitle(), CurrentUser.clientIp(request));
        return Result.ok(approval);
    }

    @PostMapping("/{id}/execute")
    public Result<SysApproval> execute(@PathVariable Long id, HttpServletRequest request) {
        User executor = CurrentUser.get(request);
        SysApproval approval = approvalService.execute(id, executor);
        logService.recordOperation(executor, "approval:execute", "SysApproval", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1,
                "执行落地：" + approval.getTitle(), CurrentUser.clientIp(request));
        return Result.ok(approval);
    }

    @PostMapping("/{id}/cancel")
    public Result<SysApproval> cancel(@PathVariable Long id, HttpServletRequest request) {
        User proposer = CurrentUser.get(request);
        SysApproval approval = approvalService.cancel(id, proposer);
        logService.recordOperation(proposer, "approval:cancel", "SysApproval", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1,
                "撤销事项：" + approval.getTitle(), CurrentUser.clientIp(request));
        return Result.ok(approval);
    }
}
