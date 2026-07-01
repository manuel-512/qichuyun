# 通用组件文档

## 1. DatePicker - 日期选择器

基于Element Plus的日期选择器封装，提供统一的默认配置。

### 使用示例

```vue
<template>
  <DatePicker v-model="date" placeholder="请选择日期" />
</template>

<script setup>
import DatePicker from '@/components/DatePicker'
import { ref } from 'vue'

const date = ref('')
</script>
```

### 参数说明

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| modelValue | String/Number/Array | - | 绑定值 |
| type | String | 'date' | 类型(date/daterange/datetime等) |
| placeholder | String | '请选择日期' | 占位文本 |
| format | String | 'YYYY-MM-DD' | 显示格式 |
| valueFormat | String | 'YYYY-MM-DD' | 值格式 |
| disabled | Boolean | false | 是否禁用 |
| clearable | Boolean | true | 是否可清空 |

---

## 2. AMapViewer - 高德地图组件

高德地图展示组件，支持标记点、定位等功能。

### 使用示例

```vue
<template>
  <AMapViewer
    :api-key="mapKey"
    :center="[116.397428, 39.90923]"
    :zoom="13"
    :markers="markers"
    @mapLoaded="onMapLoaded"
  />
</template>

<script setup>
import AMapViewer from '@/components/AMapViewer'

const mapKey = 'your-amap-api-key'
const markers = [
  { position: [116.397428, 39.90923], title: '标记点1' }
]

const onMapLoaded = (map) => {
  console.log('地图加载完成', map)
}
</script>
```

### 参数说明

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| apiKey | String | - | 高德地图API Key(必填) |
| center | Array | [116.397428, 39.90923] | 地图中心点 |
| zoom | Number | 13 | 缩放级别 |
| width | String | '100%' | 地图宽度 |
| height | String | '400px' | 地图高度 |
| markers | Array | [] | 标记点数组 |

### 事件

| 事件名 | 参数 | 说明 |
|--------|------|------|
| mapLoaded | map | 地图加载完成 |
| markerClick | marker | 标记点点击 |

---

## 3. ExcelImport - Excel导入组件

Excel文件导入组件，支持文件解析和模板下载。

### 使用示例

```vue
<template>
  <ExcelImport
    :template-url="templateUrl"
    @success="handleSuccess"
  />
</template>

<script setup>
import ExcelImport from '@/components/ExcelImport'

const templateUrl = '/template/example.xlsx'

const handleSuccess = (data) => {
  console.log('导入数据', data)
}
</script>
```

### 参数说明

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| uploadUrl | String | '#' | 上传地址 |
| templateUrl | String | - | 模板下载地址 |
| buttonText | String | '导入Excel' | 按钮文字 |
| autoUpload | Boolean | false | 是否自动上传 |
| disabled | Boolean | false | 是否禁用 |

### 事件

| 事件名 | 参数 | 说明 |
|--------|------|------|
| success | data | 导入成功 |
| error | error | 导入失败 |

---

## 注意事项

1. **AMapViewer组件**需要先安装依赖：`npm install @amap/amap-jsapi-loader`
2. **ExcelImport组件**需要先安装依赖：`npm install xlsx`
3. 使用前请确保已在项目中全局注册或局部引入组件
