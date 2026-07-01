<template>
  <div
    class="desktop-pet"
    :class="{ dragging: isDragging }"
    :style="{ left: petPosition.x + 'px', top: petPosition.y + 'px' }"
    @mousedown="handlePetMouseDown"
    @click="handlePetClick"
  >
    <transition name="bubble">
      <div v-if="petMessage" class="pet-bubble">
        {{ petMessage }}
        <div class="bubble-tail"></div>
      </div>
    </transition>

    <img
      src="https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/versions/generation-v/black-white/animated/25.gif"
      alt="Pet"
      class="pet-img"
      draggable="false"
    />

    <div v-if="!petMessage" class="pet-tooltip">点我 / 拖拽我</div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'

const petMessage = ref("")
const petPosition = ref({ x: 0, y: 0 })
const petOffset = ref({ x: 0, y: 0 })
const isDragging = ref(false)

const handlePetClick = () => {
  const messages = ["Dattebayo!", "Ramen time!", "Hokage!", "Rasengan!"]
  petMessage.value = messages[Math.floor(Math.random() * messages.length)]
  setTimeout(() => { petMessage.value = "" }, 3000)
}

const handlePetMouseDown = (e) => {
  isDragging.value = true
  const rect = e.currentTarget.getBoundingClientRect()
  petOffset.value = {
    x: e.clientX - rect.left,
    y: e.clientY - rect.top
  }
}

const handlePetMouseMove = (e) => {
  if (isDragging.value) {
    petPosition.value = {
      x: e.clientX - petOffset.value.x,
      y: e.clientY - petOffset.value.y
    }
  }
}

const handlePetMouseUp = () => {
  isDragging.value = false
}

onMounted(() => {
  petPosition.value = {
    x: Math.max(window.innerWidth - 130, 20),
    y: Math.max(window.innerHeight - 130, 20)
  }

  document.addEventListener('mousemove', handlePetMouseMove)
  document.addEventListener('mouseup', handlePetMouseUp)
})

onUnmounted(() => {
  document.removeEventListener('mousemove', handlePetMouseMove)
  document.removeEventListener('mouseup', handlePetMouseUp)
})
</script>

<style lang="scss" scoped>
.desktop-pet {
  position: fixed;
  z-index: 100;
  cursor: grab;
  transition: transform 0.1s;

  &.dragging {
    cursor: grabbing;
    transform: scale(1.1);
  }

  &:hover .pet-tooltip {
    opacity: 1;
  }
}

.pet-img {
  width: 96px;
  height: 96px;
  object-fit: contain;
  filter: drop-shadow(0 4px 12px rgba(0, 0, 0, 0.15));
  pointer-events: none;
  image-rendering: pixelated;
}

.pet-bubble {
  position: absolute;
  bottom: 110px;
  left: 50%;
  transform: translateX(-50%);
  background: white;
  color: #E86A33;
  font-size: 14px;
  font-weight: 700;
  padding: 12px 16px;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
  border: 2px solid #E86A33;
  white-space: nowrap;
  pointer-events: none;
  z-index: 10;
}

.bubble-tail {
  position: absolute;
  bottom: -8px;
  left: 50%;
  transform: translateX(-50%);
  width: 0;
  height: 0;
  border-left: 8px solid transparent;
  border-right: 8px solid transparent;
  border-top: 10px solid #E86A33;
}

.pet-tooltip {
  position: absolute;
  top: -40px;
  left: 50%;
  transform: translateX(-50%);
  background: white;
  color: #E86A33;
  font-size: 12px;
  font-weight: 700;
  padding: 6px 12px;
  border-radius: 20px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  border: 1px solid #E2E8F0;
  white-space: nowrap;
  opacity: 0;
  transition: opacity 0.3s;
  pointer-events: none;
}

.bubble-enter-active, .bubble-leave-active {
  transition: all 0.3s cubic-bezier(0.16, 1, 0.3, 1);
}

.bubble-enter-from {
  opacity: 0;
  transform: translateX(-50%) translateY(10px) scale(0.8);
}

.bubble-leave-to {
  opacity: 0;
  transform: translateX(-50%) scale(0.8);
}
</style>
