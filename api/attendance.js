import upload from '@/utils/upload'
import request from '@/utils/request'

// 考勤打卡 (上班/下班)
export function clockIn(data) {
    return request({
        url: '/system/record/clock',
        method: 'post',
        data: data,
        hideErrorToast: true
    })
}

export function checkClockDevice(data) {
    return request({
        url: '/system/record/clock/device-check',
        method: 'post',
        data: data
    })
}

export function precheckClock(data) {
    return request({
        url: '/system/record/clock/precheck',
        method: 'post',
        data: data,
        hideErrorToast: true
    })
}

// 获取当前用户的今日打卡记录
export function getMyTodayRecord() {
    return request({
        url: '/system/record/myToday',
        method: 'get'
    })
}

// 获取当月打卡记录 (考勤记录页使用)
export function getMyMonthRecord(month) {
    return request({
        url: '/system/record/myMonth',
        method: 'get',
        params: { month }
    })
}

// 获取考勤配置(用于打卡页面时间窗口判断)
export function getConfigForClock() {
    return request({
        url: '/system/attendanceConfig/clockConfig',
        method: 'get'
    })
}
