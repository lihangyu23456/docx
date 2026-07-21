# 情报抽取检索融合系统设计

> **日期**: 2026-07-17
> **项目**: Intelligence System (情报系统)

---

## 1. 项目概述

### 1.1 目标
构建一个情报抽取、检索、融合系统，从Word文档中自动抽取关键情报（人、时间、地点、事件），支持关键词检索和图谱可视化，并预留融合接口。

### 1.2 核心功能
| 功能 | 描述 |
|------|------|
| **情报抽取** | 上传Word文档，自动抽取人/时间/地点/事件，关联图片/表格 |
| **情报检索** | 关键词搜索，返回图谱+详情面板 |
| **情报融合** | 预留接口，支持同实体情报聚合（由第三方完成） |

---

## 2. 技术栈

| 层级 | 技术 |
|------|------|
| 前端 | Vue 3 + Element Plus + ECharts + Vue Router |
| 后端 | Spring Boot 3 + MyBatis-Plus |
| 数据库 | MySQL 8.0 |
| NLP | HanLP (本地模型) |
| 文档解析 | Apache POI |
| 部署 | Docker |

---

## 3. 系统架构

```
┌─────────────────────────────────────────────────────────────┐
│                      前端 (Vue 3 + ECharts)                  │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐     │
│  │ 文档上传 │  │ 情报检索 │  │ 图谱展示 │  │ 融合接口 │     │
│  └────┬─────┘  └────┬─────┘  └────┬─────┘  └────┬─────┘     │
└───────┼────────────┼────────────┼────────────┼────────────┘
        │            │            │            │
        ▼            ▼            ▼            ▼
┌─────────────────────────────────────────────────────────────┐
│                   后端 (Spring Boot)                         │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐     │
│  │Word解析  │  │NLP抽取   │  │检索索引  │  │融合API   │     │
│  │(Apache   │  │(HanLP/   │  │(MySQL    │  │(预留)    │     │
│  │  POI)    │  │ jieba)   │  │  FULLTEXT│  │          │     │
│  └──────────┘  └──────────┘  └──────────┘  └──────────┘     │
└─────────────────────────────────────────────────────────────┘
```

---

## 4. 数据库设计

### 4.1 情报记录表 (intelligence_records)
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键，自增 |
| source_file | VARCHAR(255) | 来源文件名 |
| document_path | VARCHAR(500) | 原始文档存储路径 |
| persons | JSON/TEXT | 人员列表 |
| time_value | VARCHAR(100) | 时间 |
| location | VARCHAR(255) | 地点 |
| event | TEXT | 事件描述 |
| raw_text | TEXT | 原始文本片段 |
| status | TINYINT | 状态 0-待处理 1-已抽取 2-已融合 |
| created_at | DATETIME | 创建时间 |
| updated_at | DATETIME | 更新时间 |

### 4.2 情报附件表 (intelligence_attachments)
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键，自增 |
| record_id | BIGINT | 关联情报ID |
| type | ENUM('image','table') | 附件类型 |
| file_name | VARCHAR(255) | 文件名 |
| file_path | VARCHAR(500) | 文件存储路径 |
| related_entity | VARCHAR(100) | 关联实体（人/地/时间） |
| created_at | DATETIME | 创建时间 |

### 4.3 情报关联表 (intelligence_relations)
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键，自增 |
| record_id | BIGINT | 情报ID |
| related_record_id | BIGINT | 关联情报ID |
| relation_type | VARCHAR(50) | 关系类型 |
| created_at | DATETIME | 创建时间 |

---

## 5. API 设计

### 5.1 情报抽取
| 方法 | 端点 | 功能 |
|------|------|------|
| POST | /api/intelligence/extract | 上传Word文档，触发情报抽取 |
| GET | /api/intelligence/records | 获取情报列表 |
| GET | /api/intelligence/{id} | 获取情报详情（含附件） |
| DELETE | /api/intelligence/{id} | 删除情报记录 |

### 5.2 情报检索
| 方法 | 端点 | 功能 |
|------|------|------|
| GET | /api/intelligence/search | 关键词检索 |
| GET | /api/intelligence/graph | 获取图谱数据 |

### 5.3 融合接口（预留）
| 方法 | 端点 | 功能 |
|------|------|------|
| POST | /api/intelligence/fusion | 融合同实体情报 |
| GET | /api/intelligence/fusion/result/{id} | 获取融合结果 |

---

## 6. 检索流程

```
用户输入关键词（如"张三"）
       ↓
查询 intelligence_records 表
  - FULLTEXT 全文索引（raw_text, event）
  - JSON 索引（persons）
  - LIKE 查询（location, time_value）
       ↓
返回匹配的情报摘要列表
（包含 id, persons, time, location, event 摘要）
       ↓
用户点击某条记录
       ↓
查询 intelligence_attachments
  WHERE record_id = ? AND related_entity IN (相关实体)
       ↓
返回完整情报 + 图片/表格URL
```

---

## 7. 项目结构

```
intelligence-system/
├── frontend/                    # Vue 3 前端
│   ├── src/
│   │   ├── api/
│   │   │   └── intelligence.js  # API请求
│   │   ├── views/
│   │   │   └── intelligence/
│   │   │       ├── ExtractView.vue    # 文档上传抽取
│   │   │       ├── SearchView.vue     # 检索页面
│   │   │       ├── DetailView.vue     # 情报详情
│   │   │       └── GraphView.vue      # 图谱展示
│   │   ├── router/index.js
│   │   └── main.js
│   ├── public/
│   ├── package.json
│   └── vue.config.js
├── backend/                    # Spring Boot 后端
│   ├── src/main/java/com/neu/intelligence/
│   │   ├── IntelligenceApplication.java
│   │   ├── config/
│   │   │   └── CorsConfig.java
│   │   ├── controller/
│   │   │   ├── IntelligenceController.java
│   │   │   └── FusionController.java   # 预留
│   │   ├── service/
│   │   │   ├── ExtractService.java
│   │   │   ├── SearchService.java
│   │   │   └── GraphService.java
│   │   ├── service/impl/
│   │   ├── entity/
│   │   │   ├── IntelligenceRecord.java
│   │   │   ├── IntelligenceAttachment.java
│   │   │   └── IntelligenceRelation.java
│   │   ├── mapper/
│   │   ├── dto/
│   │   └── nlp/
│   │       └── NlpExtractor.java
│   ├── src/main/resources/
│   │   └── application.yml
│   └── pom.xml
├── uploads/                    # 文件存储
│   ├── source/                 # 原始Word文档
│   └── attachments/           # 抽取的图片/表格
│       └── {record_id}/
├── docs/
│   └── sql/
│       └── init.sql           # 数据库初始化
├── docker-compose.yml
├── Dockerfile.backend
├── Dockerfile.frontend
└── .env.example
```

---

## 8. 实施计划

### Phase 1: 项目基础搭建
- [ ] 创建前后端项目结构
- [ ] 配置 Docker 环境
- [ ] 初始化数据库表

### Phase 2: 情报抽取功能
- [ ] Word文档解析（Apache POI）
- [ ] NLP实体抽取（HanLP）
- [ ] 图片/表格关联与存储
- [ ] 抽取API开发

### Phase 3: 情报检索功能
- [ ] 全文索引配置
- [ ] 关键词检索API
- [ ] 图谱数据接口
- [ ] 前端检索界面

### Phase 4: 情报详情功能
- [ ] 详情查看API（含附件）
- [ ] 前端详情展示

### Phase 5: 融合接口预留
- [ ] 融合API接口定义
- [ ] 接口文档

---

## 9. 备注

- 融合功能（Phase 5）由第三方完成，本系统仅预留接口
- NLP使用HanLP本地模型进行人名、时间、地点、事件识别
- 图片/表格通过上下文推断与情报关联
