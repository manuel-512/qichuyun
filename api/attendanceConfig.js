import request from '@/utils/request'

/**
 * 获取考勤规则配置列表（打卡用，免权限）
 * 后端: AttendanceConfigController.getConfig() @Anonymous
 * 返回: AjaxResult { code:200, data: [{configKey, configValue, ...}] }
 */
export function getClockConfig() {
    return request({
        url: '/system/attendanceConfig/clockConfig',
        method: 'get'
    })
}
