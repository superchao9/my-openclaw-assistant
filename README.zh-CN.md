# 🦞 My OpenClaw Assistant

一个基于 Java + Vue3 前后端分离架构的 OpenClaw 接入助手，让你轻松将大龙虾（OpenClaw）接入自己的项目，快速实现 AI 代码生成能力。

[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.1.6-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Vue.js](https://img.shields.io/badge/Vue.js-3.4-4FC08D.svg)](https://vuejs.org/)

## 🎯 项目简介

本项目是一个**开箱即用的 OpenClaw 接入方案**，采用前后端分离架构：

- **后端**：Spring Boot 3.1.6 + WebFlux WebSocket 客户端
- **前端**：Vue 3 + Element Plus + Pinia

无论你是想在自己的 Java 项目中接入 OpenClaw，还是需要一个可视化的对话界面，这个项目都能满足你的需求。

## ✨ 核心功能

### 🦞 1. OpenClaw 智能对话
通过 Web 界面与 OpenClaw AI 进行对话，支持生成：
- 🗄️ **SQL 数据库表结构**
- ☕ **Java 后端代码**（Controller、Service、Mapper）
- 🎨 **Vue3 前端页面**（组件、表单、表格）
- 🚀 **完整全栈项目**

### 📁 2. 文件预览管理
内置文件浏览器，方便查看 OpenClaw 生成的代码：
- 💾 **多磁盘支持**（Windows C盘/D盘等切换）
- 🏠 **一键返回工作目录**
- 🎨 **代码语法高亮**（支持 Java、Vue、SQL 等）
- ⬇️ **文件下载**

### 🔧 3. 全栈项目生成（需安装 Skill）
配合 `fullstack-project-creator` Skill，OpenClaw 可以：
- 生成标准化的 **Java + Vue3 前后端分离项目**
- 自动添加数据库审计字段（creator、create_time、updater、update_time、deleted、tenant_id）
- 代码直接输出到工作区，通过文件浏览器实时查看

## 🚀 快速开始

### 环境要求

- Java 17+
- Node.js 18+
- OpenClaw（已安装并运行）

### 安装步骤

1. **克隆项目**

```bash
git clone https://github.com/superchao9/my-openclaw-assistant.git
cd my-openclaw-assistant
```

2. **配置 OpenClaw 连接**

编辑 `backend/src/main/resources/application.yml`：

```yaml
openclaw:
  gateway:
    url: http://localhost:18789  # OpenClaw Gateway 地址
    token: your-token-here       # 你的 OpenClaw Token
```

3. **启动后端服务**

```bash
cd backend
./mvnw spring-boot:run
```

后端服务将在 http://localhost:38081 启动

4. **启动前端服务**

```bash
cd frontend
npm install
npm run dev
```

前端服务将在 http://localhost:38080 启动

5. **访问应用**

打开浏览器访问 http://localhost:38080

## 🔧 配置 fullstack-project-creator Skill

为了让 OpenClaw 具备生成标准化全栈项目的能力，需要安装配套 Skill。

### Skill 文件位置

```
my-openclaw-assistant/
├── skills/
│   └── fullstack-project-creator/
│       └── SKILL.md              # Skill 定义文件
```

### 安装到 OpenClaw

将 Skill 复制到 OpenClaw 的 skills 目录：

```bash
# Windows
xcopy /E /I skills\fullstack-project-creator %USERPROFILE%\.openclaw\workspace\skills\

# macOS/Linux
cp -r skills/fullstack-project-creator ~/.openclaw/workspace/skills/
```

### Skill 功能说明

安装后，OpenClaw 将具备以下能力：

1. **智能路径询问** - 每次创建项目前询问用户生成路径，绝不使用写死的路径
2. **权限问题处理** - 遇到权限不足时，提供两种解决方案：
   - 指导用户放开文件夹权限
   - 自动回退到默认工作目录生成
3. **数据库审计字段** - 所有表自动包含：
   - `creator` / `create_time` - 创建者/创建时间
   - `updater` / `update_time` - 更新者/更新时间
   - `deleted` - 软删除标记
   - `tenant_id` - 租户隔离
4. **标准化项目结构** - 生成企业级 Java + Vue3 项目架构

## 📖 使用指南

### 与 OpenClaw 对话

1. 点击左侧菜单「OpenClaw 对话」
2. 在底部输入框描述需求：
   ```
   "创建一个用户管理模块，包含用户表、Java CRUD 接口和 Vue3 管理页面"
   ```
3. 点击发送，等待 AI 生成代码
4. 生成的代码以 Markdown 格式展示，支持一键复制

**对话界面示例：**

![OpenClaw 对话界面](./docs/images/chat-interface.png)

![OpenClaw 对话界面](./docs/images/chat-interface2.png)

**项目生成示例：**

![项目生成结果](./docs/images/project-generated.png)

### 查看生成的文件

1. 点击左侧菜单「文件预览」
2. 默认打开 OpenClaw 工作目录（`~/.openclaw/workspace`）
3. 使用工具栏导航：
   - **磁盘选择器** - 切换 Windows 磁盘
   - **上级目录** / **工作目录** - 快速导航
   - **刷新** - 更新文件列表
4. 点击文件操作：
   - **查看代码** - 在线预览（支持语法高亮）
   - **下载** - 保存到本地

**文件预览界面：**

![文件预览](./docs/images/file-explorer.png)

**代码查看界面：**

![代码查看](./docs/images/code-viewer.png)

## 🏗️ 项目结构

```
my-openclaw-assistant/
├── backend/                          # Java 后端 (Spring Boot 3.1.6)
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/github/superchao9/myopenclaw/
│   │       │       ├── agent/        # OpenClaw WebSocket 客户端
│   │       │       │   └── OpenClawClient.java
│   │       │       ├── controller/   # REST API 控制器
│   │       │       │   ├── ChatController.java      # 对话接口
│   │       │       │   └── FileController.java      # 文件管理接口
│   │       │       └── MyOpenClawApplication.java
│   │       └── resources/
│   │           └── application.yml   # 配置文件
│   └── pom.xml
│
├── frontend/                         # Vue3 前端 (Element Plus)
│   ├── src/
│   │   ├── views/
│   │   │   ├── StandaloneChatView.vue    # 对话页面
│   │   │   ├── Layout.vue                # 布局组件
│   │   │   └── explorer/
│   │   │       ├── FileExplorer.vue      # 文件浏览器
│   │   │       └── CodeViewer.vue        # 代码查看器
│   │   ├── router/
│   │   ├── stores/
│   │   └── App.vue
│   ├── public/
│   │   └── lobster.svg               # 龙虾图标
│   └── package.json
│
├── skills/                           # OpenClaw Skills
│   └── fullstack-project-creator/
│       └── SKILL.md                  # 全栈项目生成技能
│
└── README.md
```

## 🔌 API 接口

### 对话接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/v1/chat` | POST | 发送对话消息 |
| `/api/v1/health` | GET | 服务健康检查 |

### 文件接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/v1/files/list?path={path}` | GET | 列出目录文件 |
| `/api/v1/files/content?path={path}` | GET | 获取文件内容 |
| `/api/v1/files/download?path={path}` | GET | 下载文件 |
| `/api/v1/files/system-info` | GET | 获取系统信息（用户名、磁盘列表） |

## 💡 集成到自己的项目

本项目采用模块化设计，核心代码可以轻松集成到你的 Java 项目中：

### 1. 引入 OpenClaw 客户端

复制 `OpenClawClient.java` 到你的项目，配置连接参数即可使用。

### 2. 复用对话接口

`ChatController.java` 提供了完整的对话 API，可直接集成或根据需求改造。

### 3. 使用前端组件

Vue3 组件采用组合式 API 编写，可单独提取使用。

## 🤝 贡献指南

欢迎提交 Issue 和 Pull Request！

1. Fork 本仓库
2. 创建特性分支：`git checkout -b feature/AmazingFeature`
3. 提交修改：`git commit -m 'Add some AmazingFeature'`
4. 推送分支：`git push origin feature/AmazingFeature`
5. 打开 Pull Request

## 📝 开源协议

本项目基于 [MIT](LICENSE) 协议开源。

## 👨‍💻 作者

**superchao9**

- GitHub: [@superchao9](https://github.com/superchao9)

## 🙏 致谢

- [OpenClaw](https://github.com/openclaw) - 强大的 AI 代码生成工具
- [Spring Boot](https://spring.io/projects/spring-boot) - 后端框架
- [Vue.js](https://vuejs.org/) - 前端框架
- [Element Plus](https://element-plus.org/) - UI 组件库

---

如果这个项目对你有帮助，请给个 ⭐️ Star！
