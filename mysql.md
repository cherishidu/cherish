## 实测连接到本机库 voice_assistant，当前真实表有 6 张
knowledge_base
material_upload
qa_record
study_plan
user
wrong_question
## 关键表关系（按真实库）
user 1:N qa_record (qa_record.user_id -> user.id)
user 1:N study_plan (study_plan.user_id -> user.id)
user 1:N material_upload (material_upload.uploader_id -> user.id)
user 1:N wrong_question (wrong_question.user_id -> user.id)
knowledge_base 1:N wrong_question (wrong_question.knowledge_id -> knowledge_base.id)
user.child_id -> user.id（家长关联孩子，自关联）
## 系统架构图
```mermaid
flowchart LR
  A[Vue3 Frontend\nstudent/parent/teacher] --> B[Axios HTTP Layer]
  B --> C[Spring Boot Controllers\n/api/auth /api/student /api/parent /api/teacher]
  C --> D[Service Interfaces]
  D --> E[Spring Data JPA Repositories]
  E --> F[(MySQL voice_assistant)]

  C --> G[Swagger OpenAPI]
  C --> H[JWT/Security]

```
## 数据库结构图
```mermaid
erDiagram
  user ||--o{ qa_record : asks
  user ||--o{ study_plan : owns
  user ||--o{ material_upload : uploads
  user ||--o{ wrong_question : has
  knowledge_base ||--o{ wrong_question : maps_to
  user ||--o| user : child_id

  user {
    bigint id PK
    varchar username UK
    enum role
    varchar real_name
    bigint child_id FK
    bigint class_id
    datetime created_at
  }

  knowledge_base {
    bigint id PK
    varchar subject
    varchar grade
    varchar chapter
    text question
    text answer
    text step_answer
    varchar tags
  }

  qa_record {
    bigint id PK
    bigint user_id FK
    text question_text
    text answer_text
    enum emotion_label
    tinyint is_helpful
    datetime created_at
  }

  wrong_question {
    bigint id PK
    bigint user_id FK
    bigint knowledge_id FK
    enum error_type
    text wrong_answer
    tinyint mastered
  }

  study_plan {
    bigint id PK
    bigint user_id FK
    varchar plan_content
    date due_date
    tinyint status
  }

  material_upload {
    bigint id PK
    bigint uploader_id FK
    enum uploader_role
    bigint target_child_id FK
    varchar title
    varchar file_url
    longtext parsed_text
    datetime upload_time
  }

```