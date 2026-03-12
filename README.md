# Spring AI 作业合集

基于 Spring Boot 3、Spring AI 与豆包大模型的作业项目，包含 **0311**（文本整理、JSON 提取）与 **0312**（MongoDB 聊天记忆、客服机器人）。

---

## 0311 作业

### 作业一：混乱文本整理 API

- **需求**：处理大段混乱文本（如 PDF 复制内容、会议录音转文字），整理成清晰格式。
- **实现**：`POST /ai/clean`，使用 Spring AI 接入大模型，输出为 **Markdown**（标题、分段、摘要）。
- **格式**：自定义为 Markdown + 文末一句「【摘要】：xxx」。

### 作业二：JSON 生成器 - 结构化数据提取

- **需求**：从非结构化文本中提取结构化数据（如招聘 JD 中的职位要求、商品描述中的规格参数）。
- **实现**：`POST /ai/extract`，根据文本内容自动抽取关键字段，返回 **纯 JSON**（无多余说明或代码块）。

---

## 0312 作业

### 0312 题目一：自定义 MongoDB 聊天记忆存储

- 实现 `MongoDBChatMemory`，实现 Spring AI 的 `ChatMemory` 接口
- 使用 MongoDB 存储对话历史，**每个会话对应一个文档**
- 消息序列化/反序列化（`ChatMessageDocument` ↔ `Message`）
- 支持 **按时间戳查询最近 N 条消息**（`getRecent(conversationId, limit)`）

### 0312 题目二：多轮对话上下文感知的客服机器人

- **会话隔离**：按 `userId` 区分用户，每人独立对话历史
- **上下文提取**：从对话中自动提取订单号、商品名、地址等并存入 MongoDB
- **记忆持久化**：对话历史全部写入 MongoDB，服务重启后可恢复
- **记忆回顾**：用户再次访问时，AI 能基于历史对话继续服务

---

## 技术栈

| 技术 | 说明 |
|------|------|
| JDK | 21 |
| Spring Boot | 3.4.2 |
| Spring AI | 1.0（OpenAI 兼容，对接豆包） |
| MongoDB | 对话与上下文持久化 |
| SpringDoc | Swagger UI 接口文档 |

---

## 环境要求

- **JDK 21**
- **MongoDB**（本地 27017 或修改配置）
- 豆包 API Key（火山引擎控制台申请）

---

## 快速开始

### 1. 克隆与配置

```bash
git clone <你的仓库地址>
cd springai-homework
```

在 `src/main/resources/application.properties` 中配置（若未提交敏感信息则需自行添加）：

```properties
# 豆包 API（必填）
spring.ai.openai.api-key=你的豆包API_KEY
spring.ai.openai.base-url=https://ark.cn-beijing.volces.com
spring.ai.openai.chat.options.model=doubao-1-5-pro-32k-250115
spring.ai.openai.chat.completions-path=/api/v3/chat/completions

# MongoDB（本地默认）
spring.data.mongodb.uri=mongodb://localhost:27017/springai_homework
```

### 2. 启动 MongoDB

确保本机 MongoDB 已安装并启动（默认端口 27017）。

### 3. 运行项目

```bash
# Windows
.\mvnw clean spring-boot:run

# Linux / macOS
./mvnw clean spring-boot:run
```

若系统默认不是 JDK 21，可先设置再运行：

```powershell
# PowerShell 临时使用 JDK 21
$env:JAVA_HOME = "你的JDK21安装路径"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
.\mvnw spring-boot:run
```

### 4. 访问接口文档

启动成功后访问：

- **Swagger UI**：<http://localhost:8080/swagger-ui/index.html>

---

## 接口一览

### 0311 作业接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/ai/clean` | **0311 作业一**：混乱文本整理（PDF/会议记录等）→ Markdown |
| POST | `/ai/extract` | **0311 作业二**：从文本提取结构化 JSON（职位要求、商品规格等） |

### 0312 客服机器人接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/cs/chat/{userId}` | 多轮对话，请求体为**用户输入文本**（JSON 字符串或 text/plain） |
| GET | `/cs/history/{userId}` | 查看该用户完整对话历史 |
| GET | `/cs/context/{userId}` | 查看为该用户提取的结构化上下文（订单号、商品、地址等 JSON） |

**示例**：对 `userId=10001` 发送 `"我想查订单123456的物流，地址是成都市高新区"`，多轮对话后再调 `GET /cs/history/10001` 和 `GET /cs/context/10001` 验证记忆与上下文提取。

---

## 项目结构

```
src/main/java/cn/edu/cdu/springaihomework/
├── SpringaiHomeworkApplication.java
├── controller/
│   ├── TextCleanController.java      # 0311 作业一/二（文本整理、JSON 提取）
│   └── CustomerServiceController.java # 题目二：客服机器人
└── memory/
    ├── MongoDBChatMemory.java         # 题目一：自定义 ChatMemory 实现
    ├── ChatSessionDocument.java      # 会话文档（每会话一文档）
    ├── ChatMessageDocument.java      # 单条消息文档
    └── UserContextDocument.java      # 用户上下文（订单号、商品、地址等）
```

---

## 注意事项

- 请勿将 `application.properties` 中的真实 API Key 提交到公开仓库，可使用环境变量或本地配置文件覆盖。
- MongoDB 未启动时，客服相关接口会返回 500，请先确保 MongoDB 服务已启动。

---

## License

仅作课程作业使用。
