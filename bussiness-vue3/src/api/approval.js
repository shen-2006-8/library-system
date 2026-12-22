import request from '../utils/request'

export const listApprovals = (params) => request.get('/api/approvals', { params })

export const proposeApproval = (data) => request.post('/api/approvals', data)

export const approveApproval = (id, remark) =>
  request.post(`/api/approvals/${id}/approve`, { remark })

export const rejectApproval = (id, remark) =>
  request.post(`/api/approvals/${id}/reject`, { remark })

export const executeApproval = (id) => request.post(`/api/approvals/${id}/execute`)

export const cancelApproval = (id) => request.post(`/api/approvals/${id}/cancel`)
