package com.imeic.book.entity;

import java.time.LocalDateTime;

/**
 * 审批单：三权分立下"相互制衡"的载体
 * <p>
 * 每一笔跨权动作（授权、减免、参数变更）都必须由一个人提议、另一个人审批，
 * 审批通过后由系统或指定的执行角色落地，保证没有任何单一角色能独自闭环。
 */
public class SysApproval {

    private Long id;
    /** PRIVILEGE / FEE_WAIVER / CONFIG_RULE / CONFIG_FEE */
    private String bizType;
    /** 业务键：角色码 / 参数键 / 借阅记录号 */
    private String bizKey;
    private String title;
    /** 执行载荷 JSON */
    private String payload;
    private String reason;
    private Long proposerId;
    private String proposerName;
    private String proposerRole;
    /** 应审批角色，必须与提议人角色/账号分离 */
    private String approverRole;
    /** SYSTEM 表示审批通过即由系统执行 */
    private String executorRole;
    /** PENDING / APPROVED / EXECUTED / REJECTED / CANCELED */
    private String status;
    private Long approverId;
    private String approverName;
    private String approveRemark;
    private LocalDateTime approveTime;
    private Long executorId;
    private String executorName;
    private LocalDateTime executeTime;
    private LocalDateTime createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getBizType() {
        return bizType;
    }

    public void setBizType(String bizType) {
        this.bizType = bizType;
    }

    public String getBizKey() {
        return bizKey;
    }

    public void setBizKey(String bizKey) {
        this.bizKey = bizKey;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Long getProposerId() {
        return proposerId;
    }

    public void setProposerId(Long proposerId) {
        this.proposerId = proposerId;
    }

    public String getProposerName() {
        return proposerName;
    }

    public void setProposerName(String proposerName) {
        this.proposerName = proposerName;
    }

    public String getProposerRole() {
        return proposerRole;
    }

    public void setProposerRole(String proposerRole) {
        this.proposerRole = proposerRole;
    }

    public String getApproverRole() {
        return approverRole;
    }

    public void setApproverRole(String approverRole) {
        this.approverRole = approverRole;
    }

    public String getExecutorRole() {
        return executorRole;
    }

    public void setExecutorRole(String executorRole) {
        this.executorRole = executorRole;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getApproverId() {
        return approverId;
    }

    public void setApproverId(Long approverId) {
        this.approverId = approverId;
    }

    public String getApproverName() {
        return approverName;
    }

    public void setApproverName(String approverName) {
        this.approverName = approverName;
    }

    public String getApproveRemark() {
        return approveRemark;
    }

    public void setApproveRemark(String approveRemark) {
        this.approveRemark = approveRemark;
    }

    public LocalDateTime getApproveTime() {
        return approveTime;
    }

    public void setApproveTime(LocalDateTime approveTime) {
        this.approveTime = approveTime;
    }

    public Long getExecutorId() {
        return executorId;
    }

    public void setExecutorId(Long executorId) {
        this.executorId = executorId;
    }

    public String getExecutorName() {
        return executorName;
    }

    public void setExecutorName(String executorName) {
        this.executorName = executorName;
    }

    public LocalDateTime getExecuteTime() {
        return executeTime;
    }

    public void setExecuteTime(LocalDateTime executeTime) {
        this.executeTime = executeTime;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
