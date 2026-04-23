<template>
  <div class="cyber-dashboard" v-loading="loading" element-loading-background="rgba(10, 25, 47, 0.8)">
    
    <!-- 1. 顶层全局数据投影 (HUD) -->
    <header class="hud-header">
      <div class="glow-title">
        <h1>智慧园区 3D-孪生中枢</h1>
        <div class="subtitle">REAL-TIME ASSET METAVERSE</div>
      </div>
      <div class="hud-stats">
        <div class="stat-box">
          <div class="stat-label">总建筑面积</div>
          <div class="stat-value text-cyan">{{ formatArea(summary.totalArea) }}<span>㎡</span></div>
        </div>
        <div class="stat-box">
          <div class="stat-label">招商空闲率</div>
          <div class="stat-value text-green">{{ calcEmptyRate(summary.emptyCount, summary.totalCount) }}<span>%</span></div>
        </div>
        <div class="stat-box">
          <div class="stat-label">已入驻企业</div>
          <div class="stat-value text-blue">{{ summary.rentedCount || 0 }}<span>家</span></div>
        </div>
        <div class="view-switcher">
          <el-button :type="viewMode === '2d' ? 'primary' : ''" @click="viewMode = '2d'">2D平面</el-button>
          <el-button :type="viewMode === '3d' ? 'primary' : ''" @click="viewMode = '3d'">3D立体</el-button>
        </div>
      </div>
    </header>

    <!-- 2. 核心视图区域 -->
    <main class="isometric-container" v-if="viewMode === '3d'">
      <div class="grid-floor"></div>
      
      <!-- 渲染 3D 楼群 -->
      <div class="iso-world" :style="worldTransform">
        
        <!-- 一栋楼一个孤岛 -->
        <div
          v-for="(b, bIndex) in parsedBuildings"
          :key="b.buildingId"
          class="iso-building-group"
          :style="{ transform: `translate3d(${bIndex * 320}px, ${bIndex * 20}px, 0)` }"
        >
          <!-- 楼栋光环标牌 -->
          <div class="building-hologram-label">
             {{ b.buildingName }}<br/>
             <small>{{ b.units?.length || 0 }} RMs</small>
          </div>

          <!-- 楼层逐级叠加 -->
          <div
            v-for="(floorLevel, fIndex) in b.floors"
            :key="floorLevel"
            class="iso-floor"
            :style="{ transform: `translateZ(${fIndex * 35}px)` }"
          >
             <!-- 该楼层的房源 -->
             <div
                v-for="(unit, uIndex) in getUnitsByFloor(b, floorLevel)"
                :key="unit.unitId"
                class="iso-room"
                :class="getRoomMaterialClass(unit, activeRoom === unit)"
                :style="{
                  width: `${calcIsoWidth(unit.area)}px`,
                  height: `${calcIsoWidth(unit.area)}px`,
                  left: `${(uIndex % 3) * 120}px`,
                  top: `${Math.floor(uIndex / 3) * 120}px`
                }"
                @click="handleRoomClick(unit, b)"
             >
                <!-- 3D 盒子的六个面 -->
                <div class="face front"></div>
                <div class="face back"></div>
                <div class="face right"></div>
                <div class="face left"></div>
                <div class="face top">
                  <span class="room-no3d">{{ unit.unitName }}</span>
                </div>
                <div class="face bottom"></div>
             </div>
          </div>
          <!-- 楼底基座 -->
          <div class="building-base"></div>
        </div>

      </div>

      <!-- 视角控制器 -->
      <div class="camera-controls">
        <el-button circle @click="rotateWorld(-15)"><el-icon><RefreshLeft /></el-icon></el-button>
        <el-button circle @click="resetWorld()"><el-icon><Monitor /></el-icon></el-button>
        <el-button circle @click="rotateWorld(15)"><el-icon><RefreshRight /></el-icon></el-button>
      </div>
    </main>

    <!-- 2D 平面看板视图 -->
    <main class="flat-container" v-else>
      <div class="buildings-grid">
        <div v-for="b in parsedBuildings" :key="b.buildingId" class="building-card">
          <div class="building-header">
            <h3>{{ b.buildingName }}</h3>
            <div class="building-stats">
              <span class="stat-empty">空闲: {{ countByStatus(b, 0) }}间</span>
              <span class="stat-rented">已租: {{ countByStatus(b, [1,2]) }}间</span>
            </div>
          </div>
          <div class="floors-container">
            <div v-for="floor in b.floors" :key="floor" class="floor-row">
              <div class="floor-label">{{ floor }}F</div>
              <div class="rooms-row">
                <div
                  v-for="unit in getUnitsByFloor(b, floor)"
                  :key="unit.unitId"
                  class="room-block"
                  :class="getRoomBlockClass(unit)"
                  :style="{ width: calcBlockWidth(unit.area) + 'px' }"
                  @mouseenter="handleRoomHover(unit, b)"
                  @mouseleave="activeRoom = null"
                  @click="handleRoomClick(unit, b)"
                >
                  <span class="room-label">{{ unit.unitName }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </main>

    <!-- 3. 右侧全息数据解构屏 (X-Ray Panel) -->
    <aside class="xray-panel" :class="{ 'is-open': activeRoom }">
      <div class="panel-border"></div>
      <template v-if="activeRoom">
        <div class="xray-header">
           <div class="tracking-code">ID: {{ activeRoom.unitId }} // SCANNED</div>
           <el-button class="btn-close" type="primary" link @click="activeRoom = null">
             <el-icon><Close /></el-icon>
           </el-button>
        </div>
        
        <div class="xray-body">
           <h2 class="target-name">{{ activeRoom.unitName }}</h2>
           <h4 class="target-building">{{ activeBuildingName }} - {{ activeRoom.floor }}F</h4>

           <div class="data-glitch-box" :class="getRoomStatusColorString(activeRoom.status)">
             <div class="target-status">{{ getStatusLabel(activeRoom.status) }}</div>
           </div>

           <div class="tech-info-list">
              <div class="tech-item">
                <span class="l">规格 AREA</span>
                <span class="v">{{ activeRoom.area }} <i>㎡</i></span>
              </div>
              <div class="tech-item company-item">
                <span class="l">实控实体 ENTITY</span>
                <span class="v highlight">{{ activeRoom.buyerName || '暂无数据 NULL' }}</span>
              </div>
              <div class="tech-item">
                <span class="l">注记 LOGS</span>
                <span class="v">{{ activeRoom.statusDetail || '...' }}</span>
              </div>
           </div>
        </div>

        <div class="xray-footer">
           <div class="barcode">||| |||| || ||| |||</div>
        </div>
      </template>
    </aside>

  </div>
</template>

<script setup name="CyberDashboard">
import { ref, computed, onMounted } from 'vue'
import { getBoardData } from '@/api/system/building'
import { RefreshLeft, Monitor, RefreshRight, Close } from '@element-plus/icons-vue'

const loading = ref(true)
const summary = ref({})
const buildings = ref([])

// 视图模式：2d 或 3d
const viewMode = ref('2d')

// 3D 摄像机角度控制
const camRotateZ = ref(45)
const worldTransform = computed(() => `rotateX(60deg) rotateZ(${camRotateZ.value}deg)`)

// 当前锁定的深层解析房源
const activeRoom = ref(null)
const activeBuildingName = ref('')

/** API 数据挂载 */
async function loadData() {
  loading.value = true
  try {
    const res = await getBoardData()
    if (res.data) {
      summary.value = res.data.summary || { totalCount: 0 }
      // 计算出房屋总套数补齐数据
      let allUnits = 0
      res.data.buildings?.forEach(b => { allUnits += b.units ? b.units.length : 0 })
      summary.value.totalCount = allUnits
      
      buildings.value = res.data.buildings || []
    }
  } catch (err) {
    console.error(err)
  } finally {
    loading.value = false
  }
}

/** 
 * 数据整理：为 3D 引擎准备结构化数据
 * 建筑 -> 楼层去重 -> 排序
 */
const parsedBuildings = computed(() => {
  return buildings.value.map(b => {
    let floors = []
    if (b.units && b.units.length > 0) {
      floors = [...new Set(b.units.map(u => u.floor))].sort((a,b) => a - b)
    }
    return { ...b, floors }
  })
})

function getUnitsByFloor(b, floor) {
  if (!b.units) return []
  return b.units.filter(u => u.floor === floor)
}

/** 大屏计算：空转率 */
function calcEmptyRate(empty, total) {
  if (!total) return '0.00'
  return ((empty / total) * 100).toFixed(2)
}
function formatArea(v) {
  if (!v) return '0.00'
  return Number(v).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

/** 3D 房间宽幅映射：让面积产生长宽影响 */
function calcIsoWidth(area) {
  const num = Number(area) || 100
  if (num < 100) return 80
  if (num < 200) return 100
  if (num > 500) return 140
  return 110
}

/** 赋能材质效果：空闲(绿发光) 已用(蓝发光) */
function getRoomMaterialClass(unit, isActive) {
  let clazz = ''
  if (unit.status === 0) clazz += 'mat-empty '
  else if (unit.status === 1 || unit.status === 2) clazz += 'mat-occupied '
  else clazz += 'mat-other '
  
  if (isActive) clazz += 'mat-active '
  return clazz
}

function getStatusLabel(s) {
  const map = { 0: '空闲可租', 1: '已入驻', 2: '已入驻', 3: '政府回购', 4: '内部预留' }
  return map[s] || '未知'
}
function getRoomStatusColorString(s) {
  if (s===0) return 'glitch-green'
  if (s===1||s===2) return 'glitch-blue'
  return 'glitch-orange'
}

/** 动作：摄像机转台 */
function rotateWorld(deg) {
  camRotateZ.value += deg
}
function resetWorld() {
  camRotateZ.value = 45
}

/** 动作：X 射线探测数据体 */
function handleRoomClick(unit, building) {
  activeRoom.value = unit
  activeBuildingName.value = building.buildingName
}

function handleRoomHover(unit, building) {
  if (viewMode.value === '2d') {
    activeRoom.value = unit
    activeBuildingName.value = building.buildingName
  }
}

function getRoomBlockClass(unit) {
  let clazz = 'status-'
  if (unit.status === 0) clazz += 'empty'
  else if (unit.status === 1 || unit.status === 2) clazz += 'rented'
  else clazz += 'other'
  return clazz
}

function calcBlockWidth(area) {
  const num = Number(area) || 100
  if (num < 100) return 60
  if (num < 200) return 90
  if (num < 300) return 120
  if (num > 500) return 180
  return 140
}

function countByStatus(building, status) {
  if (!building.units) return 0
  const statuses = Array.isArray(status) ? status : [status]
  return building.units.filter(u => statuses.includes(u.status)).length
}

function ensureShareTechMono() {
  if (typeof document === 'undefined') return
  if (document.getElementById('share-tech-mono-font')) return
  const link = document.createElement('link')
  link.id = 'share-tech-mono-font'
  link.rel = 'stylesheet'
  link.href = 'https://fonts.googleapis.com/css2?family=Share+Tech+Mono&display=swap'
  document.head.appendChild(link)
}

onMounted(() => {
  ensureShareTechMono()
  loadData()
})
</script>

<style scoped>
/* ================== 赛博元宇宙全局基座 ================== */
.cyber-dashboard {
  background: radial-gradient(circle at 50% 30%, #0d2745 0%, #020c1b 100%);
  min-height: calc(100vh - 84px);
  position: relative;
  overflow: hidden;
  font-family: 'Share Tech Mono', monospace, "Microsoft YaHei";
  color: #a4b1cd;
}

/* ================== 1. 顶层全息 HUD ================== */
.hud-header {
  position: absolute; top: 0; left: 0; width: 100%; padding: 24px 40px;
  display: flex; justify-content: space-between; align-items: flex-start;
  z-index: 100; pointer-events: none;
}
.glow-title h1 {
  margin: 0; font-size: 28px; font-weight: 700; color: #e6f1ff;
  text-shadow: 0 0 10px rgba(100,255,218,0.3); letter-spacing: 2px;
}
.glow-title .subtitle {
  font-size: 13px; color: #64ffda; letter-spacing: 4px; margin-top: 4px;
}

.hud-stats { display: flex; gap: 32px; }
.stat-box { 
  background: rgba(2, 12, 27, 0.6); border-left: 3px solid #64ffda; 
  padding: 12px 20px; backdrop-filter: blur(4px);
}
.stat-label { font-size: 12px; color: #8892b0; margin-bottom: 4px; letter-spacing: 1px; }
.stat-value { font-size: 28px; font-weight: 700; text-shadow: 0 0 8px currentColor; }
.stat-value span { font-size: 14px; margin-left: 4px; opacity: 0.7;}
.text-cyan { color: #64ffda; }
.text-green { color: #10b981; }
.text-blue { color: #3b82f6; }

.view-switcher {
  display: flex; gap: 12px; margin-left: 32px;
}
.view-switcher .el-button {
  background: rgba(2,12,27,0.6); border: 1px solid #64ffda; color: #64ffda;
  backdrop-filter: blur(4px);
}
.view-switcher .el-button--primary {
  background: #64ffda; color: #020c1b; border-color: #64ffda;
}


/* ================== 2. 核心等距 3D 渲染器 (CSS 3D Engine) ================== */
.isometric-container {
  width: 100vw; height: calc(100vh - 84px);
  display: flex; justify-content: center; align-items: center;
  perspective: 2000px;
  transform-style: preserve-3d;
}

/* 科幻网格地面 */
.grid-floor {
  position: absolute; top: 50%; left: 50%; width: 200vw; height: 200vh;
  margin-left: -100vw; margin-top: -100vh;
  background-image:
    linear-gradient(rgba(100, 255, 218, 0.1) 1px, transparent 1px),
    linear-gradient(90deg, rgba(100, 255, 218, 0.1) 1px, transparent 1px);
  background-size: 50px 50px;
  transform: rotateX(60deg) rotateZ(45deg) translateZ(-100px);
  pointer-events: none;
}

.iso-world {
  transform-style: preserve-3d; transition: transform 0.8s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
}

/* 单个建筑岛 */
.iso-building-group {
  position: absolute; top: 0; left: 0;
  transform-style: preserve-3d;
}

.building-base {
  position: absolute; top: -20px; left: -20px; width: 380px; height: 380px;
  background: rgba(100,255,218,0.05); border: 1px dashed rgba(100,255,218,0.3);
  transform: translateZ(-1px);
}

.building-hologram-label {
  position: absolute; top: -60px; left: 0;
  color: #64ffda; font-size: 20px; font-weight: bold; font-family: sans-serif;
  text-shadow: 0 0 10px #64ffda;
  transform: rotateZ(-45deg) rotateX(-60deg) translateZ(100px); 
  pointer-events: none;
}

/* 楼层容器 */
.iso-floor {
  position: absolute; top: 0; left: 0; width: 100%; height: 100%;
  transform-style: preserve-3d; transition: all 0.5s;
}

/* 房源 3D Box */
.iso-room {
  position: absolute;
  transform-style: preserve-3d;
  cursor: pointer;
  transition: all 0.3s ease;
}

.iso-room:hover, .iso-room.mat-active {
  transform: translateZ(15px);
}

/* 六面体构造器 */
.face {
  position: absolute; width: 100%; height: 100%;
  border: 1px solid rgba(255,255,255,0.1);
  display: flex; justify-content: center; align-items: center;
  transition: all 0.3s;
}

/* CSS 3D Box 拼装公式高度设定为24px */
.front  { transform: rotateX(-90deg) translateZ(12px); height: 24px; top: calc(100% - 12px); }
.back   { transform: rotateX(90deg) translateZ(12px);  height: 24px; top: -12px;}
.right  { transform: rotateY(90deg) translateZ(calc(100% - 12px)); width: 24px; left: auto; right: -12px;}
.left   { transform: rotateY(-90deg) translateZ(12px); width: 24px; left: -12px;}
.top    { transform: translateZ(24px); }
.bottom { transform: translateZ(0); }

/* 只有 Top 顶面才显示房号文字，且要抵消摄像机视角的拉伸 */
.room-no3d {
  color: #fff; font-size: 14px; font-weight: bold;
  transform: rotateZ(-45deg); text-shadow: 0 0 4px #000;
}

/* 材质学：薄荷绿光 (空闲) */
.mat-empty .face { background: rgba(16, 185, 129, 0.3); border-color: rgba(16, 185, 129, 0.6); }
.mat-empty .top { background: rgba(16, 185, 129, 0.45); }
.mat-empty:hover .face { background: rgba(16, 185, 129, 0.6); box-shadow: 0 0 15px rgba(16,185,129,0.8); }

/* 材质学：科技蓝光 (已入驻) */
.mat-occupied .face { background: rgba(59, 130, 246, 0.2); border-color: rgba(59, 130, 246, 0.5); }
.mat-occupied .top { background: rgba(59, 130, 246, 0.4); }
.mat-occupied:hover .face { background: rgba(59, 130, 246, 0.7); box-shadow: 0 0 15px rgba(59,130,246,0.8); }

/* 材质学：橙光 (预留) */
.mat-other .face { background: rgba(245, 158, 11, 0.2); border-color: rgba(245, 158, 11, 0.5); }
.mat-other .top { 
  background: repeating-linear-gradient(45deg, rgba(245, 158, 11, 0.2), rgba(245, 158, 11, 0.2) 5px, rgba(245, 158, 11, 0.4) 5px, rgba(245, 158, 11, 0.4) 10px); 
}
.mat-other:hover .face { background: rgba(245, 158, 11, 0.6); }

/* P.T 选中激活高亮 */
.mat-active .face { border: 2px solid #fff; }


/* 摄像机转盘按钮 */
.camera-controls {
  position: absolute; bottom: 40px; left: 50%; transform: translateX(-50%);
  display: flex; gap: 16px; pointer-events: auto;
}
.camera-controls .el-button {
  background: rgba(2,12,27,0.8); border: 1px solid #64ffda; color: #64ffda;
  box-shadow: 0 0 10px rgba(100,255,218,0.2);
}
.camera-controls .el-button:hover { background: #64ffda; color: #020c1b; }


/* ================== 3. 极客X光透视图数据面板 ================== */
.xray-panel {
  position: absolute; top: 120px; right: -400px; width: 360px;
  background: linear-gradient(135deg, rgba(2,12,27,0.95), rgba(10,25,47,0.95));
  border: 1px solid #1f3a5e; border-right: none;
  border-top-left-radius: 12px; border-bottom-left-radius: 12px;
  padding: 30px; box-shadow: -10px 0 30px rgba(0,0,0,0.5);
  backdrop-filter: blur(10px); color: #ccd6f6;
  transition: all 0.4s cubic-bezier(0.2, 0.8, 0.2, 1);
  pointer-events: auto;
}
.xray-panel.is-open { right: 0; }

.panel-border {
  position: absolute; top: 0; left: 0; width: 4px; height: 100%;
  background: #64ffda; box-shadow: 0 0 15px #64ffda;
}

.xray-header {
  display: flex; justify-content: space-between; align-items: center;
  border-bottom: 1px dashed #1f3a5e; padding-bottom: 16px; margin-bottom: 24px;
}
.tracking-code { font-size: 12px; color: #64ffda; letter-spacing: 2px;}
.btn-close { color: #8892b0; font-size: 20px;}
.btn-close:hover { color: #fff; }

.target-name { margin: 0; font-size: 42px; font-weight: 800; color: #e6f1ff; font-family: sans-serif; letter-spacing: 2px;}
.target-building { font-size: 14px; color: #8892b0; margin-top: 4px; font-family: sans-serif;}

.data-glitch-box {
  margin: 30px 0; padding: 12px 20px;
  background: rgba(0,0,0,0.3); border: 1px solid;
}
.target-status { font-size: 20px; font-weight: 700; letter-spacing: 4px; text-transform: uppercase;}

.glitch-green { border-color: rgba(16,185,129,0.5); color: #10b981; text-shadow: 0 0 8px #10b981; }
.glitch-blue { border-color: rgba(59,130,246,0.5); color: #3b82f6; text-shadow: 0 0 8px #3b82f6; }
.glitch-orange { border-color: rgba(245,158,11,0.5); color: #f59e0b; text-shadow: 0 0 8px #f59e0b; }

.tech-info-list { display: flex; flex-direction: column; gap: 20px; }
.tech-item { display: flex; flex-direction: column; gap: 6px;}
.tech-item .l { font-size: 12px; color: #64ffda; opacity: 0.8;}
.tech-item .v { font-size: 18px; color: #e6f1ff; font-weight: 600;}
.tech-item .v i { font-size: 14px; color: #8892b0; font-style: normal;}
.company-item .v { font-size: 22px; color: #3b82f6; text-shadow: 0 0 10px rgba(59,130,246,0.4); font-family: "Microsoft YaHei", sans-serif; line-height: 1.4;}

.xray-footer { margin-top: 40px; text-align: right; }
.barcode { font-size: 32px; color: #1f3a5e; letter-spacing: -2px; }

/* ================== 2D 平面看板视图 ================== */
.flat-container {
  width: 100%; min-height: calc(100vh - 200px);
  padding: 140px 40px 40px;
  overflow-y: auto;
}

.buildings-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(500px, 1fr));
  gap: 32px;
  max-width: 1800px;
  margin: 0 auto;
}

.building-card {
  background: rgba(10, 25, 47, 0.6);
  border: 1px solid rgba(100, 255, 218, 0.2);
  border-radius: 12px;
  padding: 24px;
  backdrop-filter: blur(8px);
  transition: all 0.3s;
}

.building-card:hover {
  border-color: rgba(100, 255, 218, 0.5);
  box-shadow: 0 0 20px rgba(100, 255, 218, 0.1);
}

.building-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid rgba(100, 255, 218, 0.2);
}

.building-header h3 {
  margin: 0;
  font-size: 24px;
  color: #e6f1ff;
  font-weight: 700;
}

.building-stats {
  display: flex;
  gap: 20px;
  font-size: 14px;
}

.stat-empty {
  color: #10b981;
  font-weight: 600;
}

.stat-rented {
  color: #3b82f6;
  font-weight: 600;
}

.floors-container {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.floor-row {
  display: flex;
  align-items: center;
  gap: 16px;
}

.floor-label {
  min-width: 40px;
  font-size: 16px;
  font-weight: 700;
  color: #64ffda;
  text-align: right;
}

.rooms-row {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.room-block {
  height: 50px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
  border: 2px solid transparent;
  position: relative;
}

.room-label {
  font-size: 13px;
  font-weight: 600;
  color: #fff;
  text-shadow: 0 1px 2px rgba(0,0,0,0.5);
}

.room-block.status-empty {
  background: linear-gradient(135deg, rgba(16, 185, 129, 0.4), rgba(16, 185, 129, 0.6));
  border-color: rgba(16, 185, 129, 0.3);
}

.room-block.status-empty:hover {
  background: linear-gradient(135deg, rgba(16, 185, 129, 0.6), rgba(16, 185, 129, 0.8));
  border-color: #10b981;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(16, 185, 129, 0.3);
}

.room-block.status-rented {
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.4), rgba(59, 130, 246, 0.6));
  border-color: rgba(59, 130, 246, 0.3);
}

.room-block.status-rented:hover {
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.6), rgba(59, 130, 246, 0.8));
  border-color: #3b82f6;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(59, 130, 246, 0.3);
}

.room-block.status-other {
  background: linear-gradient(135deg, rgba(245, 158, 11, 0.4), rgba(245, 158, 11, 0.6));
  border-color: rgba(245, 158, 11, 0.3);
}

.room-block.status-other:hover {
  background: linear-gradient(135deg, rgba(245, 158, 11, 0.6), rgba(245, 158, 11, 0.8));
  border-color: #f59e0b;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(245, 158, 11, 0.3);
}

</style>
