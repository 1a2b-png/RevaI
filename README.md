# RevAI - AI 智能复习平台

一个基于 Spring Boot + Vue 3 的全栈智能学习平台，集成了 AI 生成笔记、智能考试、间隔重复复习等功能。

## 技术栈

- **后端**：Spring Boot 3.2.0 · MyBatis 3.0.3 · MySQL 8.0+ · JDK 17+
- **前端**：Vue 3.3.4 · Vite 4.4.9 · Vue Router 4.2.5
- **AI**：DeepSeek API（通过 Node.js 代理）

## 环境要求

- JDK 17+
- Maven 3.6+
- Node.js 16+ 和 npm 8+
- **MySQL 8.0+**（也兼容 MariaDB 10.4+）
- Git

## 快速开始

### 1. 克隆项目

```bash
git clone https://github.com/your-username/revai.git
cd revai
```

### 2. 创建数据库

只需创建一个**空数据库**，所有表会在 Spring Boot 启动时自动建好，**不需要手动跑任何 SQL 脚本**。

```sql
CREATE DATABASE demo2 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

> ⚠️ **务必使用一个全新的空库。** 建表语句用的是 `CREATE TABLE IF NOT EXISTS`，如果库里已经存在同名的旧表（比如复用了别人之前留下的库），Spring Boot 启动时会直接跳过建表，新版 `schema.sql` 里的字段就不会生效，可能导致运行时报 `Unknown column ...` 之类的错误。换电脑或换人部署时，建议新建一个干净的库，或参考[常见问题](#q-运行时报-unknown-column-xxx-in-field-list)清掉旧表。

或者直接在终端一行搞定：

```bash
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS demo2 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

### 3. 配置环境变量

#### 3.1 MySQL 密码

在终端里设置（Mac/Linux）：

```bash
export DB_PASSWORD=你的mysql密码
```

Windows PowerShell：

```powershell
$env:DB_PASSWORD="你的mysql密码"
```

> 如果你的 MySQL 用户名不是 `root`，再额外 `export DB_USERNAME=你的用户名`。

#### 3.2 DeepSeek API Key

获取地址：[DeepSeek Platform](https://platform.deepseek.com/)

```bash
export DEEPSEEK_API_KEY=sk-your-api-key-here
```

> AI 代理服务也需要同一个 key，复制 `server/env-example.txt` 为 `server/.env`，填入相同的值。

### 4. 启动后端

```bash
mvn spring-boot:run
```

首次启动时，Spring Boot 会**自动**：

1. 读取 `schema.sql` 建好 18 张表
2. 读取 `data.sql` 灌入示例数据（demo 用户、4 条示例笔记、12 个成就定义）

后端运行在 **http://localhost:8080**

### 5. 启动 AI 代理服务

```bash
cd server
npm install
npm start
```

AI 代理服务运行在 **http://localhost:3001**

### 6. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端运行在 **http://localhost:3000**

### 7. 访问应用

打开浏览器：**http://localhost:3000**

**示例账号**：用户名 `demo` / 密码 `demo`

---

## 项目结构

```
revai/
├── frontend/              # Vue 3 前端
├── server/                # AI 代理服务（Node.js）
├── src/main/
│   ├── java/              # Java 源代码
│   └── resources/
│       ├── application.properties
│       ├── schema.sql     # 建表脚本（启动时自动执行）
│       ├── data.sql       # 示例数据（启动时自动执行）
│       └── mapper/        # MyBatis XML
├── pom.xml
└── README.md
```

---

## 常见问题

### Q: 启动后端时报 "Access denied for user 'root'@'localhost'"

环境变量 `DB_PASSWORD` 没设置或者密码错了。重新 `export` 一遍，或者直接改 `application.properties` 的 `spring.datasource.password=` 后面的默认值。

### Q: 启动报 "Unknown database 'demo2'"

数据库还没建。回到 [第 2 步](#2-创建数据库) 跑一下 `CREATE DATABASE`。

### Q: 运行时报 "Unknown column 'xxx' in 'field list'"

典型表现：某个功能点击后弹出 `BadSqlGrammarException ... Unknown column '...' in 'field list'`。

原因：库里的表是**旧版本结构**，缺少新版 `schema.sql` 里新增的列。因为 `CREATE TABLE IF NOT EXISTS` 不会修改已存在的表，所以光是更新 `schema.sql` 再启动并不会给旧表补列。

解决办法（任选其一）：

1. **最干净**——删掉旧库重建，让后端重新自动建表（会清空数据）：

   ```sql
   DROP DATABASE demo2;
   CREATE DATABASE demo2 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

   然后重启后端即可。

2. **保留数据**——只删掉出问题的那张表，重启后端会自动重建它（仅清掉这一张表的数据）：

   ```sql
   USE demo2;
   DROP TABLE IF EXISTS 出问题的表名;
   ```

3. **手动补列**——如果不想丢数据，直接给表加上缺失的列。例如曾经出现过 `weekly_learning_stats` 缺 `updated_at` 的情况：

   ```sql
   USE demo2;
   ALTER TABLE weekly_learning_stats
     ADD COLUMN created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
     ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP;
   ```

   不确定表在哪个库可以先查：`SELECT TABLE_SCHEMA FROM information_schema.TABLES WHERE TABLE_NAME = '表名';`

### Q: AI 生成笔记功能不工作 / 卡在某个进度

1. 确认 `DEEPSEEK_API_KEY` 已设置且账号有余额
2. 确认 AI 代理服务（`server/`）正在运行（`http://localhost:3001`）
3. 第一次生成可能需要 30-60 秒，属于正常的 AI 处理时间

### Q: 想重置数据库到初始状态

```sql
DROP DATABASE demo2;
CREATE DATABASE demo2 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

然后重启后端，表会重新自动建好。

---

## API 接口

主要接口（详见 Controller 注释）：

- **认证**：`/api/auth/register`、`/api/auth/login`
- **用户**：`/api/users/profile`
- **学科**：`/api/subjects`
- **笔记**：`/api/notes`
- **考试**：`/api/exams`
- **群组**：`/api/groups`
- **AI**：`/api/ai/chat`、`/api/ai/generate-note`、`/api/ai/generate-exam`