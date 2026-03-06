# 🦞 My OpenClaw Assistant

A Java + Vue3 full-stack web assistant for OpenClaw, enabling you to easily integrate the "Big Lobster" (OpenClaw) into your own projects for rapid AI code generation capabilities.

[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.1.6-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Vue.js](https://img.shields.io/badge/Vue.js-3.4-4FC08D.svg)](https://vuejs.org/)

## 🎯 Project Overview

This project is a **ready-to-use OpenClaw integration solution** with a decoupled front-end and back-end architecture:

- **Backend**: Spring Boot 3.1.6 + WebFlux WebSocket Client
- **Frontend**: Vue 3 + Element Plus + Pinia

Whether you want to integrate OpenClaw into your Java project or need a visual chat interface, this project meets your needs.

## ✨ Key Features

### 🦞 1. OpenClaw Smart Chat
Chat with OpenClaw AI through the web interface, supporting generation of:
- 🗄️ **SQL Database Schema**
- ☕ **Java Backend Code** (Controller, Service, Mapper)
- 🎨 **Vue3 Frontend Pages** (Components, Forms, Tables)
- 🚀 **Complete Full-Stack Projects**

### 📁 2. File Preview Management
Built-in file browser for easy viewing of OpenClaw generated code:
- 💾 **Multi-Disk Support** (Switch between C:/D: drives on Windows)
- 🏠 **One-Click Return to Working Directory**
- 🎨 **Code Syntax Highlighting** (Supports Java, Vue, SQL, etc.)
- ⬇️ **File Download**

### 🔧 3. Full-Stack Project Generation (Requires Skill)
With the `fullstack-project-creator` Skill, OpenClaw can:
- Generate standardized **Java + Vue3 full-stack projects**
- Automatically add database audit fields (creator, create_time, updater, update_time, deleted, tenant_id)
- Output code directly to the workspace for real-time viewing through the file browser

## 🚀 Quick Start

### Requirements

- Java 17+
- Node.js 18+
- OpenClaw (installed and running)

### Installation

1. **Clone the repository**

```bash
git clone https://github.com/superchao9/my-openclaw-assistant.git
cd my-openclaw-assistant
```

2. **Configure OpenClaw Connection**

Edit `backend/src/main/resources/application.yml`:

```yaml
openclaw:
  gateway:
    url: http://localhost:18789  # OpenClaw Gateway URL
    token: your-token-here       # Your OpenClaw Token
```

3. **Start Backend Service**

```bash
cd backend
./mvnw spring-boot:run
```

Backend service will start at http://localhost:38081

4. **Start Frontend Service**

```bash
cd frontend
npm install
npm run dev
```

Frontend service will start at http://localhost:38080

5. **Access the Application**

Open your browser and visit http://localhost:38080

## 🔧 Configure fullstack-project-creator Skill

To enable OpenClaw to generate standardized full-stack projects, you need to install the accompanying Skill.

### Skill File Location

```
my-openclaw-assistant/
├── skills/
│   └── fullstack-project-creator/
│       └── SKILL.md              # Skill definition file
```

### Install to OpenClaw

Copy the Skill to OpenClaw's skills directory:

```bash
# Windows
xcopy /E /I skills\fullstack-project-creator %USERPROFILE%\.openclaw\workspace\skills\

# macOS/Linux
cp -r skills/fullstack-project-creator ~/.openclaw/workspace/skills/
```

### Skill Features

After installation, OpenClaw will have the following capabilities:

1. **Smart Path Inquiry** - Asks for user-specified generation path before each project creation, never uses hardcoded paths
2. **Permission Handling** - When encountering insufficient permissions, provides two solutions:
   - Guide users to grant folder permissions
   - Automatically fallback to default working directory generation
3. **Database Audit Fields** - All tables automatically include:
   - `creator` / `create_time` - Creator/Creation Time
   - `updater` / `update_time` - Updater/Update Time
   - `deleted` - Soft delete flag
   - `tenant_id` - Tenant isolation
4. **Standardized Project Structure** - Generates enterprise-grade Java + Vue3 project architecture

## 📖 User Guide

### Chat with OpenClaw

1. Click "OpenClaw Chat" in the left menu
2. Describe your requirements in the bottom input box:
   ```
   "Create a user management module with user table, Java CRUD APIs, and Vue3 management page"
   ```
3. Click send and wait for AI to generate code
4. Generated code is displayed in Markdown format with one-click copy support

**Chat Interface Example:**

![OpenClaw Chat Interface](./docs/images/chat-interface.png)

![OpenClaw Chat Interface](./docs/images/chat-interface2.png)

**Project Generation Example:**

![Project Generation Result](./docs/images/project-generated.png)

### View Generated Files

1. Click "File Explorer" in the left menu
2. Opens OpenClaw working directory by default (`~/.openclaw/workspace`)
3. Use toolbar navigation:
   - **Disk Selector** - Switch Windows disks
   - **Parent Directory** / **Working Directory** - Quick navigation
   - **Refresh** - Update file list
4. Click file operations:
   - **View Code** - Online preview (with syntax highlighting)
   - **Download** - Save to local

**File Explorer Interface:**

![File Explorer](./docs/images/file-explorer.png)

**Code Viewer Interface:**

![Code Viewer](./docs/images/code-viewer.png)

## 🏗️ Project Structure

```
my-openclaw-assistant/
├── backend/                          # Java Backend (Spring Boot 3.1.6)
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/github/superchao9/myopenclaw/
│   │       │       ├── agent/        # OpenClaw WebSocket Client
│   │       │       │   └── OpenClawClient.java
│   │       │       ├── controller/   # REST API Controllers
│   │       │       │   ├── ChatController.java      # Chat API
│   │       │       │   └── FileController.java      # File Management API
│   │       │       └── MyOpenClawApplication.java
│   │       └── resources/
│   │           └── application.yml   # Configuration
│   └── pom.xml
│
├── frontend/                         # Vue3 Frontend (Element Plus)
│   ├── src/
│   │   ├── views/
│   │   │   ├── StandaloneChatView.vue    # Chat Page
│   │   │   ├── Layout.vue                # Layout Component
│   │   │   └── explorer/
│   │   │       ├── FileExplorer.vue      # File Browser
│   │   │       └── CodeViewer.vue        # Code Viewer
│   │   ├── router/
│   │   ├── stores/
│   │   └── App.vue
│   ├── public/
│   │   └── lobster.svg               # Lobster Icon
│   └── package.json
│
├── skills/                           # OpenClaw Skills
│   └── fullstack-project-creator/
│       └── SKILL.md                  # Full-Stack Project Generation Skill
│
└── README.md
```

## 🔌 API Endpoints

### Chat APIs

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/v1/chat` | POST | Send chat message |
| `/api/v1/health` | GET | Health check |

### File APIs

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/v1/files/list?path={path}` | GET | List directory files |
| `/api/v1/files/content?path={path}` | GET | Get file content |
| `/api/v1/files/download?path={path}` | GET | Download file |
| `/api/v1/files/system-info` | GET | Get system info (username, disk list, etc.) |

## 💡 Integrate into Your Own Project

This project uses modular design, core code can be easily integrated into your Java project:

### 1. Import OpenClaw Client

Copy `OpenClawClient.java` to your project, configure connection parameters to use.

### 2. Reuse Chat APIs

`ChatController.java` provides complete chat APIs, can be directly integrated or customized.

### 3. Use Frontend Components

Vue3 components use Composition API, can be extracted individually for use.

## 🤝 Contributing

Issues and Pull Requests are welcome!

1. Fork this repository
2. Create your feature branch: `git checkout -b feature/AmazingFeature`
3. Commit your changes: `git commit -m 'Add some AmazingFeature'`
4. Push to the branch: `git push origin feature/AmazingFeature`
5. Open a Pull Request

## 📝 License

This project is open-sourced under the [MIT](LICENSE) License.

## 👨‍💻 Author

**superchao9**

- GitHub: [@superchao9](https://github.com/superchao9)

## 🙏 Acknowledgments

- [OpenClaw](https://github.com/openclaw) - Powerful AI code generation tool
- [Spring Boot](https://spring.io/projects/spring-boot) - Backend framework
- [Vue.js](https://vuejs.org/) - Frontend framework
- [Element Plus](https://element-plus.org/) - UI component library

---

If this project helps you, please give it a ⭐️ Star!
