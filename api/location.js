import upload from '@/utils/upload'
import request from '@/utils/request'

// 获取当前启用的公司打卡位置配置
export function getActiveLocation() {
    return request({
        url: '/system/location/getActive',
        method: 'get'
    })
}
