import { test, expect } from '@playwright/test'

test('登录页面测试', async ({ page }) => {
  await page.goto('/')
  await expect(page).toHaveTitle(/若依/)
  await expect(page.locator('input[placeholder="账号"]')).toBeVisible()
  await expect(page.locator('input[placeholder="密码"]')).toBeVisible()
})

test('登录流程测试', async ({ page }) => {
  await page.goto('/')
  await page.fill('input[placeholder="账号"]', 'admin')
  await page.fill('input[placeholder="密码"]', 'admin123')
  await page.click('button:has-text("登录")')
  await page.waitForURL('**/index')
  await expect(page).toHaveURL(/index/)
})
