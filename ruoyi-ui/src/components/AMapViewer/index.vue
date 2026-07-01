<template>
  <div class="amap-container">
    <div :id="mapId" :style="{ width: width, height: height }"></div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch } from 'vue'
import AMapLoader from '@amap/amap-jsapi-loader'

const props = defineProps({
  apiKey: {
    type: String,
    required: true
  },
  center: {
    type: Array,
    default: () => [116.397428, 39.90923]
  },
  zoom: {
    type: Number,
    default: 13
  },
  width: {
    type: String,
    default: '100%'
  },
  height: {
    type: String,
    default: '400px'
  },
  markers: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['mapLoaded', 'markerClick'])

const mapId = ref(`amap-${Date.now()}`)
let map = null
let markerList = []

onMounted(() => {
  initMap()
})

onUnmounted(() => {
  if (map) {
    map.destroy()
  }
})

const initMap = () => {
  AMapLoader.load({
    key: props.apiKey,
    version: '2.0',
    plugins: ['AMap.Marker', 'AMap.Geolocation']
  }).then((AMap) => {
    map = new AMap.Map(mapId.value, {
      center: props.center,
      zoom: props.zoom
    })

    if (props.markers.length > 0) {
      addMarkers(AMap, props.markers)
    }

    emit('mapLoaded', map)
  }).catch((e) => {
    console.error('地图加载失败:', e)
  })
}

const addMarkers = (AMap, markers) => {
  markers.forEach(item => {
    const marker = new AMap.Marker({
      position: item.position,
      title: item.title || ''
    })
    marker.on('click', () => {
      emit('markerClick', item)
    })
    map.add(marker)
    markerList.push(marker)
  })
}

watch(() => props.markers, (newMarkers) => {
  if (map && newMarkers) {
    markerList.forEach(marker => map.remove(marker))
    markerList = []
    const AMap = window.AMap
    if (AMap) {
      addMarkers(AMap, newMarkers)
    }
  }
}, { deep: true })
</script>

<style scoped>
.amap-container {
  width: 100%;
}
</style>
