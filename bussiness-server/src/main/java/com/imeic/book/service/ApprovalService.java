package com.imeic.book.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.imeic.book.common.BusinessException;
import com.imeic.book.common.RoleGuard;
import com.imeic.book.dao.FeeRecordMapper;
import com.imeic.book.dao.SysApprovalMapper;
import com.imeic.book.entity.FeeRecord;
import com.imeic.book.entity.SysApproval;
import com.imeic.book.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 审批中心：把"授权 / 减免 / 参数"三类跨权动作拆成
 * 提议 → 复核 → 执行，任意一步都不允许同一人贯通。
 *
 * 权责映射：
 *   PRIVILEGE   管理员提议 → 另一管理员复核（role:approve）→ 系统执行
 *   FEE_WAIVER  图书管理员按业务事实提议（fee:propose）→ 财务审批（fee:approve）→ 系统核销
 *   CONFIG_RULE 图书管理员/财务提议（config:propose）→ 管理员复核（置 APPROVED）→ 另一名管理员执行
 *   CONFIG_FEE  图书管理员/财务提议 → 财务审核 → 管理员执行（费率三段）
 */
@Service
public class ApprovalService {

    public static final String TYPE_PRIVILEGE = "PRIVILEGE";
    public static final String TYPE_FEE_WAIVER = "FEE_WAIVER";
    public static final String TYPE_CONFIG_RULE = "CONFIG_RULE";
    public static final String TYPE_CONFIG_FEE = "CONFIG_FEE";

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_EXECUTED = "EXECUTED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String STATUS_CANCELED = "CANCELED";

    @Autowired
    private SysApprovalMapper approvalMapper;

    @Autowired
    private PermissionService permissionService;

    @Autowired
    private ConfigService configService;

    @Autowired
    private FeeService feeService;

    @Autowired
    private UserService userService;

    @Autowired
    private FeeRecordMapper feeRecordMapper;

    // ------------------------------------------------------------
    // 查询
    // ------------------------------------------------------------

    public List<SysApproval> list(User viewer, String bizType, String status) {
        RoleGuard.requireRole(viewer, "ADMIN", "LIBRARIAN", "FINANCE");
        return approvalMapper.selectList(bizType, status);
    }

    // ------------------------------------------------------------
    // 提议
    // ------------------------------------------------------------

    @Transactional
    public SysApproval propose(User proposer, Map<String, Object> body) {
        String bizType = str(body.get("bizType"));
        String bizKey = str(body.get("bizKey"));
        String reason = str(body.get("reason"));
        String title = str(body.get("title"));
        Object payloadRaw = body.get("payload");
        String payload = payloadRaw == null ? "{}"
                : (payloadRaw instanceof String ? (String) payloadRaw : JSON.toJSONString(payloadRaw));

        if (bizType == null) {
            throw new BusinessException(400, "缺少事项类型");
        }

        String approverRole;
        String executorRole;
        switch (bizType) {
            case TYPE_PRIVILEGE:
                RoleGuard.requirePerm(proposer, "role:manage", "只有系统管理员可以发起授权变更");
                approverRole = "ADMIN";
                executorRole = "SYSTEM";
                guardPrivilegePayload(proposer, payload);
                if (title == null) {
                    title = "角色权限调整（" + (bizKey == null ? "—" : bizKey) + "）";
                }
                break;
            case TYPE_FEE_WAIVER:
                RoleGuard.requirePerm(proposer, "fee:propose", "只有图书管理员可以按业务事实发起减免");
                approverRole = "FINANCE";
                executorRole = "SYSTEM";
                if (bizKey == null) {
                    throw new BusinessException(400, "减免必须指定借阅记录");
                }
                if (title == null) {
                    title = "费用减免申请（借阅记录 " + bizKey + "）";
                }
                break;
            case TYPE_CONFIG_RULE:
                RoleGuard.requirePerm(proposer, "config:propose", "只有业务/财务角色可以提议参数变更");
                approverRole = "ADMIN";
                executorRole = "ADMIN";
                if (bizKey == null) {
                    throw new BusinessException(400, "参数变更必须指定参数键");
                }
                if (title == null) {
                    title = "业务参数变更（" + bizKey + "）";
                }
                break;
            case TYPE_CONFIG_FEE:
                RoleGuard.requirePerm(proposer, "config:propose", "只有业务/财务角色可以提议费率变更");
                approverRole = "FINANCE";
                executorRole = "ADMIN";
                if (bizKey == null) {
                    throw new BusinessException(400, "费率变更必须指定参数键");
                }
                if (title == null) {
                    title = "费率变更（" + bizKey + "）";
                }
                break;
            default:
                throw new BusinessException(400, "不支持的事项类型：" + bizType);
        }

        SysApproval approval = new SysApproval();
        approval.setBizType(bizType);
        approval.setBizKey(bizKey);
        approval.setTitle(title);
        approval.setPayload(payload);
        approval.setReason(reason);
        approval.setProposerId(proposer.getId());
        approval.setProposerName(displayName(proposer));
        approval.setProposerRole(proposer.getRole());
        approval.setApproverRole(approverRole);
        approval.setExecutorRole(executorRole);
        approval.setStatus(STATUS_PENDING);
        approval.setCreateTime(LocalDateTime.now());
        approvalMapper.insert(approval);
        return approval;
    }

    // ------------------------------------------------------------
    // 审批 / 驳回 / 执行 / 撤销
    // ------------------------------------------------------------

    @Transactional
    public SysApproval approve(Long id, User approver, String remark) {
        SysApproval approval = requirePending(id);
        if (approval.getProposerId().equals(approver.getId())) {
            throw new BusinessException(403, "不能审批自己提交的事项，必须由另一人复核");
        }
        if (!approval.getApproverRole().equals(approver.getRole())) {
            throw new BusinessException(403, "该事项应由 " + roleLabel(approval.getApproverRole()) + " 复核");
        }
        requireApprovePerm(approval.getBizType(), approver);

        approval.setApproverId(approver.getId());
        approval.setApproverName(displayName(approver));
        approval.setApproveRemark(remark);
        approval.setApproveTime(LocalDateTime.now());

        // 执行角色与审批角色一致（或 SYSTEM）时，审批即落地；
        // CONFIG_RULE 例外：复核只置 APPROVED，必须由第三名管理员单独执行（与费率、减免、授权口径一致）
        boolean fourEyesRequired = TYPE_CONFIG_RULE.equals(approval.getBizType());
        boolean autoExecute = !fourEyesRequired
                && ("SYSTEM".equals(approval.getExecutorRole())
                    || approver.getRole().equals(approval.getExecutorRole()));
        if (autoExecute) {
            applyExecution(approval, approver, "SYSTEM".equals(approval.getExecutorRole()));
        } else {
            approval.setStatus(STATUS_APPROVED);
            approvalMapper.update(approval);
        }
        return approval;
    }

    @Transactional
    public SysApproval execute(Long id, User executor) {
        SysApproval approval = approvalMapper.selectById(id);
        if (approval == null) {
            throw new BusinessException(404, "审批单不存在");
        }
        if (!STATUS_APPROVED.equals(approval.getStatus())) {
            throw new BusinessException(409, "该事项未处于待执行状态");
        }
        if (!approval.getExecutorRole().equals(executor.getRole())) {
            throw new BusinessException(403, "该事项应由 " + roleLabel(approval.getExecutorRole()) + " 执行");
        }
        if (approval.getProposerId().equals(executor.getId())) {
            throw new BusinessException(403, "不能执行自己提交的事项");
        }
        if (approval.getApproverId() != null && approval.getApproverId().equals(executor.getId())) {
            throw new BusinessException(403, "不能执行自己复核的事项，须由提议人、复核人之外的第三名管理员执行");
        }
        RoleGuard.requirePerm(executor, "config:manage", "只有系统管理员可以执行参数写入");
        applyExecution(approval, executor, false);
        return approval;
    }

    @Transactional
    public SysApproval reject(Long id, User approver, String remark) {
        SysApproval approval = requirePending(id);
        if (approval.getProposerId().equals(approver.getId())) {
            throw new BusinessException(403, "不能驳回自己提交的事项");
        }
        if (!approval.getApproverRole().equals(approver.getRole())) {
            throw new BusinessException(403, "该事项应由 " + roleLabel(approval.getApproverRole()) + " 复核");
        }
        requireApprovePerm(approval.getBizType(), approver);

        approval.setApproverId(approver.getId());
        approval.setApproverName(displayName(approver));
        approval.setApproveRemark(remark);
        approval.setApproveTime(LocalDateTime.now());
        approval.setStatus(STATUS_REJECTED);
        approvalMapper.update(approval);
        return approval;
    }

    @Transactional
    public SysApproval cancel(Long id, User proposer) {
        SysApproval approval = requirePending(id);
        if (!approval.getProposerId().equals(proposer.getId())) {
            throw new BusinessException(403, "只能撤销自己提交的事项");
        }
        approval.setStatus(STATUS_CANCELED);
        approvalMapper.update(approval);
        return approval;
    }

    // ------------------------------------------------------------
    // 内部
    // ------------------------------------------------------------

    private SysApproval requirePending(Long id) {
        SysApproval approval = approvalMapper.selectById(id);
        if (approval == null) {
            throw new BusinessException(404, "审批单不存在");
        }
        if (!STATUS_PENDING.equals(approval.getStatus())) {
            throw new BusinessException(409, "该事项已处理，不能重复操作");
        }
        return approval;
    }

    private void requireApprovePerm(String bizType, User approver) {
        if (TYPE_FEE_WAIVER.equals(bizType) || TYPE_CONFIG_FEE.equals(bizType)) {
            RoleGuard.requirePerm(approver, "fee:approve", "财务审批需要费用审批权限");
        } else if (TYPE_PRIVILEGE.equals(bizType)) {
            RoleGuard.requirePerm(approver, "role:approve", "授权复核需要权限复核权限");
        } else {
            RoleGuard.requirePerm(approver, "config:manage", "参数复核需要配置管理权限");
        }
    }

    /** 授权提案的自我保护：不能给自己提权 */
    private void guardPrivilegePayload(User proposer, String payload) {
        JSONObject json = JSON.parseObject(payload == null ? "{}" : payload);
        Long targetUserId = json.getLong("userId");
        String role = json.getString("role");
        if (targetUserId != null && targetUserId.equals(proposer.getId()) && "ADMIN".equals(role)) {
            throw new BusinessException(403, "不能给自己授予管理员权限");
        }
    }

    /** 真正落地：授权 / 减免 / 参数写入 */
    private void applyExecution(SysApproval approval, User operator, boolean systemExecuted) {
        JSONObject payload = JSON.parseObject(approval.getPayload() == null ? "{}" : approval.getPayload());
        switch (approval.getBizType()) {
            case TYPE_PRIVILEGE:
                applyPrivilege(payload);
                break;
            case TYPE_FEE_WAIVER:
                applyFeeWaiver(approval, payload);
                break;
            case TYPE_CONFIG_RULE:
            case TYPE_CONFIG_FEE:
                configService.update(payload.getString("key"), payload.getString("value"));
                break;
            default:
                throw new BusinessException(400, "不支持的事项类型");
        }
        approval.setStatus(STATUS_EXECUTED);
        if (systemExecuted) {
            approval.setExecutorName("SYSTEM");
            approval.setExecutorId(null);
        } else {
            approval.setExecutorId(operator.getId());
            approval.setExecutorName(displayName(operator));
        }
        approval.setExecuteTime(LocalDateTime.now());
        approvalMapper.update(approval);
    }

    private void applyPrivilege(JSONObject payload) {
        String roleCode = payload.getString("roleCode");
        Long targetUserId = payload.getLong("userId");
        String grantRole = payload.getString("role");
        if (targetUserId != null && grantRole != null) {
            // 授予/调整用户角色
            userService.updateRole(targetUserId, grantRole);
            return;
        }
        if (roleCode == null) {
            throw new BusinessException(400, "授权载荷缺少角色编码");
        }
        Set<String> codes = new HashSet<>();
        if (payload.getJSONArray("permissionCodes") != null) {
            for (Object code : payload.getJSONArray("permissionCodes")) {
                codes.add(String.valueOf(code));
            }
        }
        permissionService.assignRolePermissions(roleCode, codes);
    }

    private void applyFeeWaiver(SysApproval approval, JSONObject payload) {
        Long feeId = payload.getLong("feeId");
        FeeRecord fee;
        if (feeId != null) {
            fee = feeRecordMapper.selectById(feeId);
        } else {
            fee = feeRecordMapper.selectUnpaidByBorrow(Long.valueOf(approval.getBizKey()));
        }
        if (fee == null) {
            throw new BusinessException(404, "找不到待减免的费用记录（可能已结清）");
        }
        feeService.waive(fee.getId(), approval.getApproverName(),
                approval.getReason() == null ? "业务减免" : approval.getReason());
    }

    private String displayName(User user) {
        return user.getRealName() == null || user.getRealName().trim().isEmpty()
                ? user.getUsername() : user.getRealName();
    }

    private String roleLabel(String role) {
        if (role == null) {
            return "相关部门";
        }
        switch (role) {
            case "ADMIN":
                return "系统管理员";
            case "LIBRARIAN":
                return "图书管理员";
            case "FINANCE":
                return "财务管理员";
            default:
                return role;
        }
    }

    private String str(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }
}
