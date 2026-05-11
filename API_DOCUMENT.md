# 小智伴系统 - API 接口文档

## 基本信息

- **系统名称**：小智伴 · 智能语音答疑系统
- **API 基础地址**：`http://localhost:8080/api`
- **API 文档地址**：`http://localhost:8080/swagger-ui.html`
- **认证方式**：JWT Token (Bearer Token)

## 通用规范

### 请求头

所有需要认证的接口都需要在请求头中添加：

```http
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json
```

### 响应格式

**成功响应 (HTTP 200)**:
```json
{
  "code": 0,
  "message": "成功",
  "data": {
    // 实际数据
  }
}
```

**失败响应 (HTTP 400/401/500)**:
```json
{
  "code": 1,
  "message": "错误描述信息",
  "data": null
}
```

### 错误码说明

| 错误码 | 说明 | HTTP状态 |
|-------|------|---------|
| 0 | 成功 | 200 |
| 1 | 通用错误 | 400 |
| 401 | 未授权/Token无效 | 401 |
| 403 | 禁止访问/权限不足 | 403 |
| 404 | 资源不存在 | 404 |
| 500 | 服务器错误 | 500 |

---

## 认证模块 API

### 1. 用户登录

**请求**

```http
POST /api/auth/login
Content-Type: application/json

{
  "role": "student",
  "username": "yangxiaole",
  "password": "password123"
}
```

**参数说明**

| 参数 | 类型 | 必需 | 说明 |
|------|------|------|------|
| role | string | ✅ | 用户角色：`student`(学生)、`parent`(家长)、`teacher`(教师) |
| username | string | ✅ | 用户名 |
| password | string | ✅ | 密码 |

**响应**

```json
{
  "code": 0,
  "message": "登录成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "userId": 1,
    "username": "yangxiaole",
    "role": "student",
    "fullName": "杨小乐"
  }
}
```

**响应字段说明**

| 字段 | 类型 | 说明 |
|------|------|------|
| token | string | JWT Token，用于后续请求认证 |
| userId | number | 用户ID |
| username | string | 用户名 |
| role | string | 用户角色 |
| fullName | string | 用户全名 |

---

### 2. 用户退出

**请求**

```http
POST /api/auth/logout
Authorization: Bearer <JWT_TOKEN>
```

**响应**

```json
{
  "code": 0,
  "message": "退出成功",
  "data": null
}
```

---

### 3. 刷新 Token

**请求**

```http
POST /api/auth/refresh-token
Authorization: Bearer <JWT_TOKEN>
```

**响应**

```json
{
  "code": 0,
  "message": "Token已刷新",
  "data": {
    "token": "新的JWT Token",
    "userId": 1,
    "username": "yangxiaole",
    "role": "student",
    "fullName": "杨小乐"
  }
}
```

---

### 4. 获取用户信息

**请求**

```http
GET /api/auth/user-info
Authorization: Bearer <JWT_TOKEN>
```

**响应**

```json
{
  "code": 0,
  "message": "获取用户信息成功",
  "data": {
    "id": 1,
    "username": "yangxiaole",
    "fullName": "杨小乐",
    "role": "student",
    "email": "yangxiaole@example.com",
    "grade": "三年级",
    "createdAt": "2024-01-15T10:30:00"
  }
}
```

---

## 学生模块 API

### 1. 获取学生学习数据

**请求**

```http
GET /api/student/learning-data
Authorization: Bearer <JWT_TOKEN>
```

**响应**

```json
{
  "code": 0,
  "message": "获取学生数据成功",
  "data": {
    "comprehensionRate": 67,
    "weeklyLearningTime": 2.8,
    "weakPoints": ["小数除法", "比喻句识别"],
    "topQuestions": ["鸡兔同笼解法", "单位换算口诀", "be动词用法"],
    "recentErrors": ["3.6÷0.4", "的地得混淆", "英语第三人称单数"],
    "emotionTrend": {
      "positive": 85,
      "sad": 3
    }
  }
}
```

---

### 2. 提交语音问题

**请求**

```http
POST /api/student/voice-question
Content-Type: multipart/form-data
Authorization: Bearer <JWT_TOKEN>

[FormData]
audio: <audio file in WAV format>
```

**参数说明**

| 参数 | 类型 | 必需 | 说明 |
|------|------|------|------|
| audio | File | ✅ | 音频文件，WAV格式，建议配置最大5MB |

**响应**

```json
{
  "code": 0,
  "message": "语音提问已处理",
  "data": {
    "message": "先分子分母找公因数，约成最简再相乘。例如 2/3 × 3/4 = (2×3)/(3×4)=6/12=1/2。需要分步讲解吗？",
    "actions": ["🔊 朗读答案", "📖 步骤拆解", "✨ 同类例题"],
    "relatedTopics": ["分数乘法", "最简分数"],
    "audioUrl": "http://localhost:8080/audio/response_12345.wav"
  }
}
```

---

### 3. 提交文本问题

**请求**

```http
POST /api/student/text-question
Content-Type: application/json
Authorization: Bearer <JWT_TOKEN>

{
  "question": "分数乘法怎么约分？"
}
```

**参数说明**

| 参数 | 类型 | 说明 |
|------|------|------|
| question | string | 问题内容 |

**响应**

```json
{
  "code": 0,
  "message": "文本提问已处理",
  "data": {
    "message": "先分子分母找公因数，约成最简再相乘...",
    "actions": ["🔊 朗读答案", "📖 步骤拆解"],
    "relatedTopics": ["分数运算"]
  }
}
```

---

### 4. 获取聊天记录

**请求**

```http
GET /api/student/chat-history?limit=20&offset=0
Authorization: Bearer <JWT_TOKEN>
```

**查询参数**

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| limit | number | 20 | 返回条数 |
| offset | number | 0 | 偏移量 |

**响应**

```json
{
  "code": 0,
  "message": "获取聊天记录成功",
  "data": [
    {
      "id": "1",
      "sender": "user",
      "question": "分数乘法怎么约分？",
      "answer": "先分子分母找公因数...",
      "timestamp": "2024-04-09T10:30:00",
      "emotionScore": 0.85
    },
    {
      "id": "2",
      "sender": "ai",
      "question": "为什么分母不能为零？",
      "answer": "因为除以0没有意义...",
      "timestamp": "2024-04-09T10:35:00"
    }
  ]
}
```

---

### 5. 获取错题本

**请求**

```http
GET /api/student/error-questions?subject=math&limit=10
Authorization: Bearer <JWT_TOKEN>
```

**查询参数**

| 参数 | 类型 | 说明 |
|------|------|------|
| subject | string | 学科：math(数学)、chinese(语文)、english(英语) |
| limit | number | 返回条数 |

**响应**

```json
{
  "code": 0,
  "message": "获取错题本成功",
  "data": [
    {
      "id": "123",
      "question": "3.6÷0.4 = ?",
      "correctAnswer": "9",
      "studentAnswer": "0.9",
      "errorCount": 3,
      "lastErrorTime": "2024-04-08T14:30:00",
      "knowledgePoint": "小数除法"
    }
  ]
}
```

---

### 6. 获取情感分析

**请求**

```http
GET /api/student/emotion-analysis?days=7
Authorization: Bearer <JWT_TOKEN>
```

**查询参数**

| 参数 | 类型 | 说明 |
|------|------|------|
| days | number | 查询天数 |

**响应**

```json
{
  "code": 0,
  "message": "获取情感分析成功",
  "data": {
    "currentMood": "积极好奇",
    "confidenceLevel": 0.78,
    "emotionTrend": {
      "positive": 85,
      "neutral": 12,
      "sad": 3
    },
    "suggestions": [
      "保持专注，你提问的声音很清晰",
      "今天心情不错，继续加油！"
    ]
  }
}
```

---

## 家长模块 API

### 1. 获取学习报告

**请求**

```http
GET /api/parent/learning-report
Authorization: Bearer <JWT_TOKEN>
```

**响应**

```json
{
  "code": 0,
  "message": "获取学习报告成功",
  "data": {
    "childName": "杨小乐",
    "childGrade": "三年级",
    "weeklyLearningTime": 2.8,
    "comprehensionRate": 67,
    "weakPoints": ["小数除法", "比喻句识别"],
    "topQuestions": ["鸡兔同笼解法", "单位换算口诀"],
    "emotionTrend": "近期情绪平稳，积极度保持85%",
    "suggestions": [
      "周末练习小数除法，系统已推送动画微课",
      "建议加强比喻句的识别训练"
    ]
  }
}
```

---

### 2. 上传学习资料

**请求**

```http
POST /api/parent/upload-material
Content-Type: multipart/form-data
Authorization: Bearer <JWT_TOKEN>

[FormData]
file: <file>
fileType: "pdf"
```

**参数说明**

| 参数 | 类型 | 必需 | 说明 |
|------|------|------|------|
| file | File | ✅ | 文件（PDF、图片、文档等） |
| fileType | string | ✅ | 文件类型：`pdf`, `image`, `document` |

**响应**

```json
{
  "code": 0,
  "message": "文件上传成功",
  "data": {
    "fileId": "file_abc123",
    "fileName": "practice_paper.pdf",
    "uploadTime": "2024-04-09T10:30:00",
    "status": "processing"
  }
}
```

---

### 3. 获取孩子学习进度

**请求**

```http
GET /api/parent/child-progress
Authorization: Bearer <JWT_TOKEN>
```

**响应**

```json
{
  "code": 0,
  "message": "获取学习进度成功",
  "data": {
    "childId": 2,
    "currentGrade": "三年级",
    "weeklyProgress": {
      "comprehensionRateChange": 5,
      "learningTimeThisWeek": 2.8,
      "questionsAnswered": 45,
      "errorRate": 12
    },
    "monthlyStats": [
      {
        "month": "2024-04",
        "comprehensionRate": 67,
        "learningDays": 15,
        "totalQuestions": 120
      }
    ]
  }
}
```

---

### 4. 获取错题本

**请求**

```http
GET /api/parent/error-questions
Authorization: Bearer <JWT_TOKEN>
```

**响应**

```json
{
  "code": 0,
  "message": "获取错题本成功",
  "data": [
    {
      "id": "123",
      "subject": "数学",
      "question": "3.6÷0.4 = ?",
      "correctAnswer": "9",
      "childAnswer": "0.9",
      "errorCount": 3,
      "knowledgePoint": "小数除法"
    }
  ]
}
```

---

### 5. 推送复习计划

**请求**

```http
POST /api/parent/push-review-plan
Content-Type: application/json
Authorization: Bearer <JWT_TOKEN>

{
  "title": "小数除法复习计划",
  "description": "针对小数除法的强化训练",
  "subjects": ["math"],
  "startDate": "2024-04-10",
  "durationDays": 7,
  "dailyTime": 30
}
```

**响应**

```json
{
  "code": 0,
  "message": "复习计划已推送",
  "data": {
    "planId": "plan_xyz789",
    "status": "active",
    "pushedAt": "2024-04-09T10:30:00"
  }
}
```

---

### 6. 获取推荐资源

**请求**

```http
GET /api/parent/recommended-resources
Authorization: Bearer <JWT_TOKEN>
```

**响应**

```json
{
  "code": 0,
  "message": "获取推荐资源成功",
  "data": {
    "exercises": [
      {
        "id": "ex_001",
        "title": "小数点的移动游戏",
        "subject": "math",
        "level": "intermediate"
      }
    ],
    "materials": [
      {
        "id": "mat_001",
        "title": "数学绘本《除法王国》",
        "type": "ebook"
      }
    ],
    "courses": [
      {
        "id": "course_001",
        "title": "英语每日口语挑战",
        "duration": 5
      }
    ]
  }
}
```

---

## 教师模块 API

### 1. 提交教师语音问题

**请求**

```http
POST /api/teacher/voice-question
Content-Type: multipart/form-data
Authorization: Bearer <JWT_TOKEN>

[FormData]
audio: <audio file>
```

**响应**

```json
{
  "code": 0,
  "message": "教师语音提问已处理",
  "data": {
    "message": "周长就是图形一周的长度，好比绕操场跑一圈。可以拿树叶、课本描边演示，更直观！",
    "actions": ["🔊 朗读", "📖 教学案例"],
    "teachingTips": [
      "可以用实物演示增强学生理解",
      "建议配合几何图形的实验操作"
    ]
  }
}
```

---

### 2. 获取班级数据分析

**请求**

```http
GET /api/teacher/class-analysis
Authorization: Bearer <JWT_TOKEN>
```

**响应**

```json
{
  "code": 0,
  "message": "班级数据分析成功",
  "data": {
    "className": "三年级5班",
    "totalStudents": 35,
    "averageComprehensionRate": 68,
    "weeklyAverageTime": 2.5,
    "commonWeakPoints": [
      "小数除法",
      "比喻句识别",
      "单位换算"
    ],
    "performanceDistribution": {
      "excellent": 8,
      "good": 15,
      "average": 10,
      "needsImprovement": 2
    }
  }
}
```

---

### 3. 获取常见错题统计

**请求**

```http
GET /api/teacher/common-errors?limit=10
Authorization: Bearer <JWT_TOKEN>
```

**响应**

```json
{
  "code": 0,
  "message": "常见错题统计成功",
  "data": [
    {
      "questionId": "q_001",
      "question": "3.6÷0.4 = ?",
      "knowledgePoint": "小数除法",
      "errorCount": 18,
      "errorRate": 51,
      "commonMistakes": [
        {
          "mistake": "0.9",
          "count": 12
        }
      ]
    }
  ]
}
```

---

### 4. 导出练习清单

**请求**

```http
GET /api/teacher/export-practice-list
Authorization: Bearer <JWT_TOKEN>
```

**响应**

文件下载（Content-Type: application/pdf 或 application/vnd.ms-excel）

---

### 5. 发送教学建议

**请求**

```http
POST /api/teacher/send-suggestion
Content-Type: application/json
Authorization: Bearer <JWT_TOKEN>

{
  "studentId": 2,
  "suggestion": "你昨天提问单位换算时有些急躁，今天推送了线段图解法，试试看能否冷静思考。加油！"
}
```

**响应**

```json
{
  "code": 0,
  "message": "教学建议已发送",
  "data": {
    "suggestionId": "sug_abc123",
    "sendTime": "2024-04-09T10:30:00",
    "studentReadStatus": "unread"
  }
}
```

---

## 使用示例

### JavaScript/TypeScript (Axios)

```typescript
import axios from 'axios'

const API_BASE_URL = 'http://localhost:8080/api'

// 创建 axios 实例
const api = axios.create({
  baseURL: API_BASE_URL,
  timeout: 10000
})

// 添加请求拦截器
api.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

// 登录
async function login(role: string, username: string, password: string) {
  const response = await api.post('/auth/login', {
    role,
    username,
    password
  })
  localStorage.setItem('token', response.data.data.token)
  return response.data.data
}

// 获取学生数据
async function getStudentData() {
  const response = await api.get('/student/learning-data')
  return response.data.data
}

// 提交语音问题
async function submitVoiceQuestion(audioBlob: Blob) {
  const formData = new FormData()
  formData.append('audio', audioBlob, 'voice.wav')
  
  const response = await api.post('/student/voice-question', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
  return response.data.data
}
```

---

## 常见错误及解决方案

| 错误信息 | 状态码 | 原因 | 解决方案 |
|---------|-------|------|----------|
| Unauthorized | 401 | Token无效或过期 | 重新登录，获取新Token |
| Forbidden | 403 | 权限不足 | 检查用户角色和权限 |
| Not Found | 404 | 资源不存在 | 检查请求路径和参数 |
| Bad Request | 400 | 请求参数错误 | 检查参数格式和必需字段 |
| Server Error | 500 | 服务器错误 | 查看服务器日志，联系技术支持 |

---

**最后更新**：2026-04-09

