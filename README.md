# 小智伴 · 智能语音答疑系统 - 项目框架

这是一个**前后端分离**的小学智能语音答疑系统项目框架。

## 📋 项目概述

**系统功能**：
- 🎤 **语音交互**：儿童语音识别，智能答疑
- 📚 **知识库**：涵盖1-6年级多学科知识点
- ❤️ **情感陪伴**：基于情感识别的个性化支持
- 👨‍👩‍👧 **家校协同**：家长上传资料，协同辅导
- 🍎 **教师工具**：班级数据分析，教学建议

**三大角色端**：
- 🧒 学生端：语音答疑、知识库、学习进度跟踪
- 👨‍👩‍👧 家长端：学习报告、上传资料、协同辅导
- 🍎 教师端：班级分析、教学建议、资源推荐

---

## 🏗️ 项目架构

### 前端架构 (Vue 3 + TypeScript)

```
frontend/
├── src/
│   ├── api/                 # API接口层
│   │   ├── auth.ts         # 认证接口
│   │   ├── student.ts      # 学生接口
│   │   ├── parent.ts       # 家长接口
│   │   └── teacher.ts      # 教师接口
│   ├── components/          # 组件层
│   │   └── common/         # 公共组件
│   │       ├── MainHeader.vue
│   │       ├── Card.vue
│   │       ├── ProgressBar.vue
│   │       ├── ChatBubble.vue
│   │       └── Footer.vue
│   ├── services/            # 服务层
│   │   └── http.ts         # Axios实例和拦截器
│   ├── stores/              # 状态管理 (Pinia)
│   │   ├── auth.ts         # 认证状态
│   │   └── student.ts      # 学生数据状态
│   ├── router/              # 路由配置
│   │   └── index.ts
│   ├── types/               # TypeScript类型定义
│   │   └── index.ts
│   ├── views/               # 页面组件
│   │   ├── Login.vue           # 登录页（角色选择）
│   │   ├── StudentDashboard.vue    # 学生主页
│   │   ├── ParentDashboard.vue     # 家长主页
│   │   ├── TeacherDashboard.vue    # 教师主页
│   │   └── NotFound.vue            # 404页面
│   ├── App.vue              # 主入口
│   └── main.ts              # 应用启动文件
├── public/                  # 静态资源
├── index.html               # HTML入口
├── package.json             # NPM依赖配置
├── vite.config.ts          # Vite配置
├── tsconfig.json           # TypeScript配置
├── .env.development        # 开发环境变量
└── .env.production         # 生产环境变量
```

### 后端架构 (Spring Boot + MySQL)

```
backend/voice-interaction/
├── src/main/java/com/childcare/voice/
│   ├── controller/          # 控制层（REST API）
│   │   ├── AuthController.java      # 认证接口
│   │   ├── StudentController.java   # 学生接口
│   │   ├── ParentController.java    # 家长接口
│   │   └── TeacherController.java   # 教师接口
│   ├── service/             # 业务逻辑层
│   │   ├── IAuthService.java       # 认证服务接口
│   │   ├── IStudentService.java    # 学生服务接口
│   │   ├── IParentService.java     # 家长服务接口
│   │   └── ITeacherService.java    # 教师服务接口
│   ├── dao/                 # 数据访问层 (Repository)
│   │   └── IUserRepository.java    # 用户表
│   ├── entity/              # 实体类（数据库映射）
│   │   └── User.java
│   ├── dto/                 # 数据传输对象
│   │   ├── ApiResponse.java        # 统一响应格式
│   │   ├── LoginRequest.java
│   │   ├── LoginResponse.java
│   │   ├── StudentDataDTO.java
│   │   ├── AIResponseDTO.java
│   │   └── ParentReportDTO.java
│   ├── exception/           # 异常处理
│   │   ├── BusinessException.java
│   │   └── GlobalExceptionHandler.java
│   ├── utils/               # 工具类（待创建）
│   ├── interceptor/         # 拦截器（待创建）
│   ├── config/              # 配置类（待创建）
│   └── VoiceInteractionApplication.java  # 启动类
├── src/main/resources/
│   ├── application.yml      # 主配置文件
│   └── application-profiles.yml  # 环境配置
├── src/test/                # 测试文件夹（可选）
└── pom.xml                  # Maven配置文件
```

---

## 📡 API接口说明

### 认证模块 (`/api/auth`)

| 接口 | 方法 | 功能 | 是否需要认证 |
|------|------|------|----------|
| `/auth/login` | POST | 用户登录 | ❌ |
| `/auth/logout` | POST | 用户退出 | ✅ |
| `/auth/refresh-token` | POST | 刷新Token | ✅ |
| `/auth/user-info` | GET | 获取用户信息 | ✅ |

### 学生模块 (`/api/student`)

| 接口 | 方法 | 功能 |
|------|------|------|
| `/student/learning-data` | GET | 获取学生学习数据 |
| `/student/voice-question` | POST | 提交语音问题 |
| `/student/text-question` | POST | 提交文本问题 |
| `/student/chat-history` | GET | 获取聊天记录 |
| `/student/error-questions` | GET | 获取错题本 |
| `/student/emotion-analysis` | GET | 获取情感分析 |

### 家长模块 (`/api/parent`)

| 接口 | 方法 | 功能 |
|------|------|------|
| `/parent/learning-report` | GET | 获取学习报告 |
| `/parent/upload-material` | POST | 上传学习资料 |
| `/parent/child-progress` | GET | 获取孩子进度 |
| `/parent/error-questions` | GET | 获取错题本 |
| `/parent/push-review-plan` | POST | 推送复习计划 |
| `/parent/recommended-resources` | GET | 获取推荐资源 |

### 教师模块 (`/api/teacher`)

| 接口 | 方法 | 功能 |
|------|------|------|
| `/teacher/voice-question` | POST | 提交教师语音问题 |
| `/teacher/class-analysis` | GET | 获取班级分析 |
| `/teacher/common-errors` | GET | 获取常见错题 |
| `/teacher/export-practice-list` | GET | 导出练习清单 |
| `/teacher/send-suggestion` | POST | 发送教学建议 |

---

## 🚀 快速开始

### 前端开发

```bash
# 进入前端目录
cd frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev

# 构建生产版本
npm run build
```

**前端地址**: `http://localhost:5173`

### 后端开发

```bash
# 进入后端目录
cd backend/voice-interaction

# 编译项目
mvn clean install

# 启动应用
mvn spring-boot:run
```

**后端地址**: `http://localhost:8080`

**API文档**: `http://localhost:8080/swagger-ui.html`

---

## 🔗 前后端交互

### 请求流程

```
前端 (Vue 3)
   ↓ (axios)
HTTP请求 + JWT Token
   ↓
后端 (Spring Boot)
   ↓ (拦截器验证token)
Controller (验证参数)
   ↓
Service (业务逻辑)
   ↓
Repository (数据库操作)
   ↓
Controller (返回结果)
   ↓ (ApiResponse)
前端 (Vue 3)
   ↓ (拦截器处理)
更新状态 + 页面渲染
```

### 环境变量配置

**前端** (`.env.development`):
```env
VITE_API_BASE_URL=http://localhost:8080/api
```

**后端** (`application.yml`):
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/voice_interaction
    username: root
    password: root
```

---

## 📝 开发规范

### 1. 命名规范

**文件/文件夹**：
- 风格：kebab-case (小写 + 连字符)
- 例：`student-dashboard.vue`、`auth-service.ts`

**类/接口** (Java):
- 风格：PascalCase (大驼峰)
- 接口加 `I` 前缀：`IAuthService`
- 实现类加 `Impl` 后缀：`AuthServiceImpl`
- DTO 加 `DTO` 后缀：`StudentDataDTO`

**变量/常量**：
- 变量：camelCase (小驼峰)
- 常量：UPPER_SNAKE_CASE (大写 + 下划线)

### 2. 代码结构

**分层模式**：
```
请求 → Controller → Service → Repository → Database
      ↓       ↑
   异常处理、验证、授权
```

### 3. API响应格式

**成功响应**:
```json
{
  "code": 0,
  "message": "成功",
  "data": { /* 实际数据 */ }
}
```

**失败响应**:
```json
{
  "code": 1,
  "message": "错误描述",
  "data": null
}
```

---

## 🗄️ 数据库设计

### 用户表 (users)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| username | VARCHAR | 用户名（唯一） |
| password | VARCHAR | 密码（加密） |
| full_name | VARCHAR | 全名 |
| role | VARCHAR | 角色（student/parent/teacher） |
| email | VARCHAR | 邮箱 |
| phone | VARCHAR | 电话 |
| grade | VARCHAR | 年级（学生）|
| class_id | BIGINT | 班级ID（学生） |
| enabled | BOOLEAN | 是否启用 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

> 📌 **其他表结构**（待创建）：
> - `chat_records` - 聊天记录
> - `error_questions` - 错题本
> - `student_learning_data` - 学生学习数据
> - `learning_materials` - 学习资料
> - `teaching_suggestions` - 教学建议

---

## 🔐 认证与授权

### JWT Token流程

1. **登录时**：后端生成JWT Token，包含用户信息和权限
2. **请求时**：前端在请求头添加 `Authorization: Bearer <token>`
3. **验证时**：后端通过拦截器验证Token的有效性
4. **刷新时**：Token过期时调用刷新接口获取新Token

### 角色权限

- **学生**: 访问自己的学习数据、提交问题、查看错题本
- **家长**: 查看孩子的学习报告、上传资料、推送计划
- **教师**: 查看班级数据、发送建议、导出清单

---

## 🧪 测试建议

### 前端测试
- 使用 Vitest 进行单元测试
- 使用 Cypress 或 Playwright 进行端到端测试

### 后端测试
- 使用 JUnit 5 进行单元测试
- 使用 MockMvc 进行集成测试
- 使用 Postman 进行API测试

---

## 📚 主要依赖

### 前端
- **Vue 3**：前端框架
- **Vue Router**：路由管理
- **Pinia**：状态管理
- **Axios**：HTTP客户端
- **TypeScript**：类型检查
- **Vite**：构建工具

### 后端
- **Spring Boot 3.1.5**：框架
- **Spring Data JPA**：ORM框架
- **MySQL 8.0**：数据库
- **Spring Security**：安全框架
- **JWT**：Token验证
- **Lombok**：代码简化
- **SpringDoc OpenAPI**：API文档

---

## 🎯 后续开发清单

### 后端实现
- [ ] 实现 AuthService（登录、Token生成等）
- [ ] 实现 StudentService（学习数据、答疑等）
- [ ] 实现 ParentService（报告生成、资料管理等）
- [ ] 实现 TeacherService（班级分析等）
- [ ] 创建其他必要的 Entity 和 Repository
- [ ] 实现拦截器和授权逻辑
- [ ] 集成语音识别服务 (ASR)
- [ ] 集成知识库和 AI 答疑引擎

### 前端完善
- [ ] 完善登录表单验证
- [ ] 完善各页面的数据绑定
- [ ] 添加加载状态和错误提示
- [ ] 实现音频录制和播放功能
- [ ] 添加路由守卫和权限检查
- [ ] 完善响应式设计
- [ ] 添加全局状态管理
- [ ] 优化页面交互和动画

### 功能扩展
- [ ] 语音识别功能
- [ ] AI答疑引擎
- [ ] 情感识别和分析
- [ ] 知识库管理
- [ ] 文件上传和解析
- [ ] 邮件通知功能
- [ ] 数据统计和报表
- [ ] 实时通知推送

---

## 📞 技术支持

- 📖 前端文档：待补充
- 📖 后端文档：待补充
- 🐛 问题反馈：待补充
- 💬 技术讨论：待补充

---

## 📄 许可证

MIT License

---

**最后更新**：2026-04-09

