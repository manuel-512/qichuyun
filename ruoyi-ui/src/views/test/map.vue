<template>
  <div class="map-test-container">
    <el-card>
      <template #header>
        <span>高德地图测试页面</span>
      </template>

      <el-alert
        title="使用说明"
        type="warning"
        :closable="false"
        style="margin-bottom: 20px"
      >
        请先在 .env.development 中配置 VITE_APP_AMAP_KEY
      </el-alert>

      <AMapViewer
        v-if="mapKey"
        :api-key="mapKey"
        :center="center"
        :zoom="zoom"
        :markers="markers"
        height="500px"
        @mapLoaded="handleMapLoaded"
        @markerClick="handleMarkerClick"
      />

      <el-empty v-else description="请配置高德地图API Key" />
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import AMapViewer from '@/components/AMapViewer'
import { ElMessage } from 'element-plus'

const mapKey = ref(import.meta.env.VITE_APP_AMAP_KEY || '')
const center = ref([116.397428, 39.90923])
const zoom = ref(13)

const markers = ref([
  { position: [116.397428, 39.90923], title: '天安门' },
  { position: [116.403963, 39.915119], title: '故宫' }
])

const handleMapLoaded = (map) => {
  ElMessage.success('地图加载成功')
  console.log('地图实例:', map)
}

const handleMarkerClick = (marker) => {
  ElMessage.info(`点击了标记: ${marker.title}`)
}
</script>

<style scoped>
.map-test-container {
  padding: 20px;
}
</style>
