// 自定义鼠标效果
export function initCustomCursor() {
  if (shouldDisableCustomCursor() || document.querySelector('.custom-cursor')) {
    return
  }
  document.body.classList.add('custom-cursor-enabled')
  // 创建鼠标元素
  const cursor = document.createElement('div')
  cursor.className = 'custom-cursor'
  const cursorDot = document.createElement('div')
  cursorDot.className = 'custom-cursor-dot'
  document.body.appendChild(cursor)
  document.body.appendChild(cursorDot)

  let mouseX = 0, mouseY = 0
  let cursorX = 0, cursorY = 0
  let dotX = 0, dotY = 0

  // 鼠标移动
  document.addEventListener('mousemove', (e) => {
    mouseX = e.clientX
    mouseY = e.clientY
    dotX = e.clientX - 3
    dotY = e.clientY - 3

    // 樱花跟随效果（每移动一定距离触发）
    if (Math.random() > 0.92) {
      createSakura(e.clientX, e.clientY)
    }
  })

  // 平滑跟随
  function animate() {
    cursorX += (mouseX - cursorX - 10) * 0.1
    cursorY += (mouseY - cursorY - 10) * 0.1
    cursor.style.left = cursorX + 'px'
    cursor.style.top = cursorY + 'px'
    cursorDot.style.left = dotX + 'px'
    cursorDot.style.top = dotY + 'px'
    requestAnimationFrame(animate)
  }
  animate()

  // hover效果
  document.addEventListener('mouseover', (e) => {
    if (e.target.matches('button, a, .el-button, input, textarea, select')) {
      cursor.classList.add('hover')
    }
  })
  document.addEventListener('mouseout', (e) => {
    if (e.target.matches('button, a, .el-button, input, textarea, select')) {
      cursor.classList.remove('hover')
    }
  })
}

function shouldDisableCustomCursor() {
  if (typeof window === 'undefined') {
    return true
  }
  const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  const coarsePointer = window.matchMedia('(pointer: coarse)').matches
  const narrowScreen = window.matchMedia('(max-width: 768px)').matches
  return reduceMotion || coarsePointer || narrowScreen
}

// 创建樱花
function createSakura(x, y) {
  const sakura = document.createElement('div')
  sakura.className = 'sakura'
  sakura.style.left = (x - 8) + 'px'
  sakura.style.top = (y - 8) + 'px'
  document.body.appendChild(sakura)
  setTimeout(() => sakura.remove(), 1200)
}
