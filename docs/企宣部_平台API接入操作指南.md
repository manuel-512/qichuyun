# 企宣部 — 平台API接入操作指南

> 本文档详细说明如何将系统从**演示模式**切换到**真实平台数据接入**。
> 
> 当前系统默认运行在演示模式（demo-mode: true），使用 RealisticDataGenerator 生成多样化的模拟数据。
> 配置真实 API 密钥后，系统将自动切换为从真实平台拉取数据。

---

## 目录

1. [架构概览](#1-架构概览)
2. [AI 大模型配置（通义千问/DeepSeek）](#2-ai-大模型配置)
3. [微信公众号接入](#3-微信公众号接入)
4. [微信视频号接入](#4-微信视频号接入)
5. [抖音接入](#5-抖音接入)
6. [天眼查/爱企查企业信息接入](#6-天眼查爱企查企业信息接入)
7. [配置文件修改汇总](#7-配置文件修改汇总)
8. [验证测试](#8-验证测试)
9. [常见问题](#9-常见问题)

---

## 1. 架构概览

```
┌─────────────────────────────────────────────────────────────┐
│                    application.yml 配置                      │
│  ai.llm.enabled / platform.demo-mode / enterprise.demo-mode │
└───────┬─────────────────┬───────────────────┬───────────────┘
        │                 │                   │
   ┌────▼────┐     ┌──────▼──────┐    ┌──────▼───────┐
   │ AI大模型 │     │ 平台适配器   │    │ 企业信息API  │
   │         │     │             │    │              │
   │ 通义千问 │     │ 微信公众号   │    │ 天眼查       │
   │ DeepSeek│     │ 微信视频号   │    │ 爱企查       │
   │ OpenAI  │     │ 抖音        │    │              │
   └────┬────┘     └──────┬──────┘    └──────┬───────┘
        │                 │                   │
        │  enabled=false  │  demo-mode=true   │  demo-mode=true
        │  时回退到       │  时使用            │  时使用
        ▼                 ▼                   ▼
   关键词规则引擎    RealisticDataGenerator   MockClient
   (零成本运行)     (多样化演示数据)         (随机模拟数据)
```

**核心原则**：每个模块都有独立的开关，可以单独启用，未配置的部分自动使用演示数据。

---

## 2. AI 大模型配置

### 2.1 推荐方案：通义千问（阿里云）

**选择理由**：国内访问稳定、中文理解最好、有免费额度

#### 步骤一：注册阿里云账号

1. 访问 [阿里云官网](https://www.aliyun.com/)
2. 注册并完成实名认证

#### 步骤二：开通灵积模型服务

1. 访问 [DashScope 控制台](https://dashscope.console.aliyun.com/)
2. 点击「开通服务」
3. **免费额度**：qwen-turbo 模型有 **100万 token 免费额度**（约能分析 1~2 万条评论）

#### 步骤三：获取 API Key

1. 在 DashScope 控制台左侧菜单点击「API-KEY 管理」
2. 点击「创建新的 API-KEY」
3. 复制生成的 Key（类似 `sk-xxxxxxxxxxxxxxxxxxxxxxxx`）

#### 步骤四：配置 application.yml

```yaml
ai:
  llm:
    enabled: true                  # 改为 true
    provider: tongyi
    api-url: https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions
    api-key: sk-你的真实密钥        # 替换为上一步获取的 Key
    model: qwen-turbo              # 推荐 qwen-turbo（便宜快速），也可用 qwen-plus（更准确）
    temperature: 0.3
```

#### 费用参考

| 模型 | 输入价格 | 输出价格 | 适用场景 |
|------|---------|---------|---------|
| qwen-turbo | ¥0.002/千token | ¥0.006/千token | 日常评论分析（推荐） |
| qwen-plus | ¥0.004/千token | ¥0.012/千token | 需要更高准确率 |
| qwen-max | ¥0.02/千token | ¥0.06/千token | 复杂分析场景 |

> 💡 一条评论平均消耗约 200-400 token，使用 qwen-turbo 分析一条评论成本约 ¥0.001-0.002

### 2.2 备选方案：DeepSeek

1. 访问 [DeepSeek 开放平台](https://platform.deepseek.com/)
2. 注册并获取 API Key
3. 配置：

```yaml
ai:
  llm:
    enabled: true
    provider: deepseek
    api-url: https://api.deepseek.com/v1/chat/completions
    api-key: sk-你的deepseek密钥
    model: deepseek-chat
```

### 2.3 备选方案：OpenAI（需要网络代理）

```yaml
ai:
  llm:
    enabled: true
    provider: openai
    api-url: https://api.openai.com/v1/chat/completions
    api-key: sk-你的openai密钥
    model: gpt-4o-mini
```

---

## 3. 微信公众号接入

### 3.1 前提条件

| 条件 | 说明 |
|------|------|
| 账号类型 | **服务号**（订阅号没有评论API权限） |
| 认证状态 | 已通过**微信认证**（年费 ¥300） |
| 权限 | 需要「获取素材」「评论管理」「用户分析」权限 |

### 3.2 获取 AppID 和 AppSecret

1. 登录 [微信公众平台](https://mp.weixin.qq.com/)
2. 左侧菜单：**设置与开发** → **基本配置**
3. 记录下：
   - **AppID(应用ID)**：`wx` 开头的字符串
   - **AppSecret(应用密钥)**：点击「重置」后获取（注意保存，只显示一次）

### 3.3 配置服务器

1. 在「基本配置」页面，设置**服务器配置**：
   - **URL**：`https://你的域名/api/wechat/callback`（需要公网可访问的 HTTPS 地址）
   - **Token**：自定义一个验证令牌
   - **EncodingAESKey**：随机生成
2. 点击「启用」

### 3.4 获取评论权限

> ⚠️ **重要**：微信公众号的「评论管理」API 需要额外申请

1. 左侧菜单：**设置与开发** → **接口权限**
2. 找到「留言管理」→ 点击「申请」
3. 等待审核通过（通常 1-3 个工作日）

### 3.5 IP 白名单

1. 在「基本配置」页面，将你服务器的**公网IP**添加到 IP 白名单
2. 本地开发时，需要添加你的出口 IP

### 3.6 配置 application.yml

```yaml
platform:
  demo-mode: false                # 改为 false
  wechat-mp:
    enabled: true                 # 改为 true
    app-id: wx你的AppID           # 替换
    app-secret: 你的AppSecret     # 替换
```

### 3.7 系统中的操作

1. 在「渠道账号管理」页面添加账号
2. 填入：账号名称、选择渠道类型「微信公众号」
3. 填入 refresh_token（首次可在开发工具获取）
4. 点击「授权连接」→ 系统会调用真实 API 获取 access_token
5. 点击「同步数据」→ 拉取公众号文章、评论

---

## 4. 微信视频号接入

### 4.1 当前限制

> ⚠️ 微信视频号的开放 API **目前非常有限**，主要有两种路径：

| 路径 | 接入方式 | 适合场景 |
|------|---------|---------|
| 路径A | 企业微信 + 视频号关联 | 已有企业微信的公司 |
| 路径B | 微信开放平台第三方平台 | 代运营/SaaS服务商 |
| 路径C | 视频号小店API | 仅限带货场景 |

### 4.2 路径A：通过企业微信

1. 在 [企业微信管理后台](https://work.weixin.qq.com/) 绑定视频号
2. 使用企业微信的「客户联系」API 获取视频号评论/私信
3. 获取企业微信的 CorpID + Secret

### 4.3 路径B：微信开放平台

1. 访问 [微信开放平台](https://open.weixin.qq.com/)
2. 注册为「第三方平台」开发者
3. 审核通过后可获取视频号内容和互动数据

### 4.4 推荐做法

**短期**（现阶段）：视频号保持演示模式，使用系统生成的模拟数据  
**中期**：通过企业微信关联视频号，使用企微 API 间接获取数据  
**长期**：等微信视频号开放更多 API 后直接对接

```yaml
platform:
  wechat-video:
    enabled: false    # 暂时保持 false，视频号 API 暂不直接可用
    app-id: ""
    app-secret: ""
```

---

## 5. 抖音接入

### 5.1 注册开发者

1. 访问 [抖音开放平台](https://open.douyin.com/)
2. 点击「成为开发者」→ 完成企业认证
3. 选择「网站应用」或「移动应用」类型创建应用

### 5.2 创建应用

1. 在控制台点击「创建应用」
2. 填写：应用名称、应用描述、应用图标
3. 选择需要的能力：
   - ✅ **视频管理** → 获取视频列表
   - ✅ **评论管理** → 获取评论列表  
   - ✅ **数据开放服务** → 获取粉丝/互动统计
   - ✅ **用户信息** → 获取用户基础信息

### 5.3 获取密钥

创建应用后，在应用详情页获取：
- **Client Key**：应用唯一标识
- **Client Secret**：应用密钥

### 5.4 配置回调地址

1. 在应用设置中配置「授权回调域」
2. 填入你的域名（如 `your-domain.com`）
3. 用户需要在抖音授权页面同意授权

### 5.5 获取用户授权

抖音 API 采用 OAuth2.0 授权：

1. 引导用户访问授权页面：
   ```
   https://open.douyin.com/platform/oauth/connect?
     client_key=你的ClientKey&
     response_type=code&
     scope=user_info,video.list,video.comment&
     redirect_uri=你的回调地址
   ```
2. 用户授权后，抖音回调你的地址并附带 `code`
3. 使用 code 换取 `access_token` 和 `refresh_token`

### 5.6 配置 application.yml

```yaml
platform:
  demo-mode: false
  douyin:
    enabled: true                      # 改为 true
    client-key: 你的ClientKey          # 替换
    client-secret: 你的ClientSecret    # 替换
```

### 5.7 费用

抖音开放平台 API 目前**免费调用**，但有频率限制：
- 普通应用：10次/秒
- 审核通过的应用：可申请提升限额

---

## 6. 天眼查/爱企查企业信息接入

### 6.1 方案对比

| 平台 | 免费额度 | 价格 | 数据覆盖 | 推荐指数 |
|------|---------|------|---------|---------|
| **天眼查** | 100次/天（试用） | ¥0.1-0.5/次 | 2.8亿+企业 | ⭐⭐⭐⭐⭐ |
| **爱企查** | 200次/天（试用） | ¥0.08-0.3/次 | 2.6亿+企业 | ⭐⭐⭐⭐ |
| **企查查** | 50次/天（试用） | ¥0.15-0.6/次 | 2.5亿+企业 | ⭐⭐⭐ |

### 6.2 天眼查（推荐）

#### 步骤一：注册开发者

1. 访问 [天眼查开放平台](https://open.tianyancha.com/)
2. 点击「免费注册」→ 完成企业认证
3. 选择套餐：
   - **试用套餐**：100次/天，免费（够开发测试用）
   - **基础套餐**：¥3,000/年，1万次/月
   - **标准套餐**：¥10,000/年，5万次/月

#### 步骤二：获取 API Token

1. 登录后进入「个人中心」→「我的接口」
2. 获取 **Authorization Token**（类似 `xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx`）

#### 步骤三：配置

```yaml
enterprise:
  provider: tianyancha
  demo-mode: false                 # 改为 false
  tianyancha:
    enabled: true                  # 改为 true
    api-url: https://open.api.tianyancha.com
    api-key: 你的Token             # 替换
```

#### 使用的 API 接口

| 接口 | 用途 | 请求示例 |
|------|------|---------|
| `/services/open/ic/baseinfo/normal` | 企业基本信息 | 公司名、法人、注册资本、经营状态 |
| `/services/open/risk/riskInfo` | 企业风险信息 | 司法风险、经营异常、行政处罚 |

### 6.3 爱企查（百度旗下）

#### 步骤一：注册

1. 访问 [爱企查开放平台](https://aiqicha.baidu.com/openapi)
2. 使用百度账号登录
3. 申请 API 使用权限

#### 步骤二：获取密钥

1. 创建应用，获取 **API Key** 和 **Secret Key**
2. 通过 OAuth 获取 access_token

#### 步骤三：配置

```yaml
enterprise:
  provider: aiqicha
  demo-mode: false
  aiqicha:
    enabled: true
    api-url: https://openapi.baidu.com/rest/2.0/aiqicha
    api-key: 你的APIKey
```

---

## 7. 配置文件修改汇总

文件位置：`ruoyi-admin/src/main/resources/application.yml`

### 最小配置（只启用 AI 分析）

只需要一个通义千问的免费 API Key 即可让 AI 功能生效：

```yaml
ai:
  llm:
    enabled: true
    api-key: sk-你的通义千问密钥
```

其他保持默认（demo-mode: true），系统会用演示数据 + 真实 AI 分析。

### 完整配置（全部启用）

```yaml
ai:
  llm:
    enabled: true
    provider: tongyi
    api-url: https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions
    api-key: sk-你的真实密钥
    model: qwen-turbo
    timeout: 30
    max-retries: 2
    max-tokens: 1024
    temperature: 0.3

platform:
  demo-mode: false
  wechat-mp:
    enabled: true
    app-id: wx你的AppID
    app-secret: 你的AppSecret
  wechat-video:
    enabled: false
    app-id: ""
    app-secret: ""
  douyin:
    enabled: true
    client-key: 你的ClientKey
    client-secret: 你的ClientSecret

enterprise:
  provider: tianyancha
  demo-mode: false
  tianyancha:
    enabled: true
    api-url: https://open.api.tianyancha.com
    api-key: 你的Token
```

---

## 8. 验证测试

### 8.1 验证 AI 大模型

1. 启动后端服务
2. 在「渠道账号管理」同步互动数据（演示模式会生成多样化评论）
3. 在「AI意向分析」页面点击「运行分类」
4. 查看分类结果 — 如果 AI 已启用，日志中会出现 `LLM分析成功`
5. 不同意向级别的评论应该得到不同的分数

### 8.2 验证平台数据

1. 确认 `platform.demo-mode: false`
2. 在「渠道账号管理」添加真实平台账号
3. 点击「刷新Token」— 应该返回真实 token
4. 点击「同步数据」→「内容」— 应拉取到真实文章/视频
5. 点击「同步数据」→「互动」— 应拉取到真实评论

### 8.3 验证企业信息

1. 确认 `enterprise.demo-mode: false`
2. 在「企业画像」页面点击「运行企业识别」
3. 点击「同步第三方信息」
4. 查看企业详情 — 应该显示真实的工商注册信息

---

## 9. 常见问题

### Q: 没有 API Key 怎么办？

A: 系统完全可以在演示模式下运行。演示模式使用 `RealisticDataGenerator` 生成包含多种意向等级的真实感评论数据（高意向带联系方式、中意向有需求、低意向闲聊、垃圾广告），足以演示和测试完整的业务流程。

### Q: 通义千问的免费额度够用吗？

A: 100万 token 可以分析约 1-2 万条评论，对于中小企业日常使用完全够用。超出后按量付费，qwen-turbo 每条评论约 ¥0.001。

### Q: 微信公众号是订阅号怎么办？

A: 订阅号没有评论管理 API 权限。有两个方案：
- 升级为服务号（需要企业资质）
- 订阅号保持演示模式，仅对抖音等已有权限的平台启用真实数据

### Q: 服务器需要固定公网IP吗？

A: 微信API需要 IP 白名单，建议部署到有固定IP的云服务器。本地开发时可以使用内网穿透工具（如 frp、ngrok）。

### Q: 可以同时配置多个平台吗？

A: 可以。每个平台有独立的 enabled 开关。比如可以只启用抖音而微信保持演示模式。

### Q: AI 分析和规则引擎能同时工作吗？

A: 当 AI 大模型启用时，系统优先使用 LLM 分析。如果 LLM 调用失败（网络超时、API 限流等），会自动回退到关键词规则引擎。两者是"优先+兜底"的关系。
