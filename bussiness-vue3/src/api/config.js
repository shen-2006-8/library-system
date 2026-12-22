import request from '../utils/request'

export const listConfig = () => request.get('/api/admin/config')

/**
 * 参数不允许直改：转为审批中心提议。
 * bizType = CONFIG_RULE 业务参数（管理员复核执行）
 * bizType = CONFIG_FEE  费率（财务审核后再由管理员执行）
 */
export const updateConfig = (key, value, bizType = 'CONFIG_RULE') =>
  request.post('/api/approvals', {
    bizType,
    bizKey: key,
    title: `${bizType === 'CONFIG_FEE' ? '费率变更' : '业务参数变更'}（${key}）`,
    payload: { key, value }
  })
