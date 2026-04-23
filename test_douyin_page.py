from playwright.sync_api import sync_playwright

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    page = browser.new_page()
    
    # 捕获控制台日志
    console_logs = []
    page.on("console", lambda msg: console_logs.append(f"{msg.type}: {msg.text}"))
    
    # 访问登录页
    print("访问登录页面...")
    page.goto('http://localhost/login')
    page.wait_for_load_state('networkidle')
    
    # 截图
    page.screenshot(path='D:/biancheng/新建文件夹/RuoYi-Vue/logs/login_page.png')
    print("登录页截图已保存")
    
    # 检查是否存在登录表单
    try:
        page.wait_for_selector('input[name="username"]', timeout=5000)
        print("找到登录表单")
        
        # 登录
        page.fill('input[name="username"]', 'admin')
        page.fill('input[name="password"]', 'admin123')
        page.fill('input[name="code"]', '1234')
        page.click('button:has-text("登 录")')
        
        page.wait_for_load_state('networkidle')
        print("登录完成")
        
        # 等待菜单加载
        page.wait_for_timeout(3000)
        
        # 截图首页
        page.screenshot(path='D:/biancheng/新建文件夹/RuoYi-Vue/logs/dashboard.png', full_page=True)
        print("首页截图已保存")
        
        # 查找企宣部运营菜单并点击
        try:
            publicity_menu = page.locator('text=企宣部运营').first
            if publicity_menu.is_visible():
                print("找到企宣部运营菜单")
                publicity_menu.click()
                page.wait_for_timeout(2000)
                
                # 点击抖音分析
                douyin_menu = page.locator('text=抖音分析').first
                if douyin_menu.is_visible():
                    print("找到抖音分析菜单")
                    douyin_menu.click()
                    page.wait_for_timeout(2000)
                    
                    # 点击账号授权
                    account_menu = page.locator('text=账号授权').first
                    if account_menu.is_visible():
                        print("找到账号授权菜单，正在点击...")
                        account_menu.click()
                        page.wait_for_load_state('networkidle')
                        page.wait_for_timeout(3000)
                        
                        # 截图账号授权页面
                        page.screenshot(path='D:/biancheng/新建文件夹/RuoYi-Vue/logs/account_page.png', full_page=True)
                        print("账号授权页面截图已保存")
                        
                        # 检查页面内容
                        content = page.content()
                        if '抖音账号授权' in content:
                            print("✅ 页面内容加载成功")
                        else:
                            print("❌ 页面内容未找到")
                            print("页面内容片段:", content[:1000])
        except Exception as e:
            print(f"菜单点击出错: {e}")
    except Exception as e:
        print(f"测试出错: {e}")
    
    # 输出控制台日志
    print("\n=== 控制台日志 ===")
    for log in console_logs[:20]:
        print(log)
    
    browser.close()
