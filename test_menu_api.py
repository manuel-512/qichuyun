from playwright.sync_api import sync_playwright
import json

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    page = browser.new_page()
    
    # 捕获网络请求
    api_responses = []
    def handle_response(response):
        if '/getRouters' in response.url:
            try:
                api_responses.append({
                    'url': response.url,
                    'status': response.status,
                    'body': response.json()
                })
            except:
                pass
    
    page.on("response", handle_response)
    
    # 访问登录页并登录
    print("访问系统...")
    page.goto('http://localhost/login')
    page.wait_for_load_state('networkidle')
    
    # 填写登录表单
    try:
        page.fill('input[placeholder="请输入账号"]', 'admin')
        page.fill('input[placeholder="请输入密码"]', 'admin123')
        
        # 获取验证码
        captcha_img = page.locator('img.captcha-img').first
        if captcha_img.is_visible():
            print("找到验证码图片")
        
        # 填写验证码（假设是1234）
        page.fill('input[placeholder="请输入验证码"]', '1234')
        
        # 点击登录
        page.click('button:has-text("登录")')
        
        # 等待导航完成
        page.wait_for_load_state('networkidle')
        page.wait_for_timeout(3000)
        
        print(f"当前URL: {page.url}")
        
        # 检查API响应
        if api_responses:
            print("\n=== 菜单API响应 ===")
            for resp in api_responses:
                print(f"状态码: {resp['status']}")
                if 'data' in resp['body']:
                    data = resp['body']['data']
                    # 查找企宣部相关菜单
                    for menu in data:
                        if '企宣' in str(menu) or 'publicity' in str(menu).lower() or 'douyin' in str(menu).lower():
                            print(f"\n找到菜单: {json.dumps(menu, ensure_ascii=False, indent=2)}")
        
        # 截图
        page.screenshot(path='D:/biancheng/新建文件夹/RuoYi-Vue/logs/test_result.png', full_page=True)
        print("\n截图已保存")
        
    except Exception as e:
        print(f"错误: {e}")
        page.screenshot(path='D:/biancheng/新建文件夹/RuoYi-Vue/logs/error.png', full_page=True)
    
    browser.close()
