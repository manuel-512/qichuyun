import { test, expect } from '@playwright/test'

test.describe('系统管理模块', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/')
    await page.fill('input[placeholder="账号"]', 'admin')
    await page.fill('input[placeholder="密码"]', 'admin123')
    await page.click('button:has-text("登录")')
    await page.waitForURL('**/index')
  })

  test('用户管理页面', async ({ page }) => {
    await page.click('text=系统管理')
    await page.click('text=用户管理')
    await expect(page).toHaveURL(/.*user/)
    await expect(page.locator('button:has-text("新增")')).toBeVisible()
  })

  test('角色管理页面', async ({ page }) => {
    await page.click('text=系统管理')
    await page.click('text=角色管理')
    await expect(page).toHaveURL(/.*role/)
  })
})
