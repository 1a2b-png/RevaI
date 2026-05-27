# MySQL 启动指南 & Navicat 连接教程

## 📋 当前状态检查

**MySQL 服务状态：** `Stopped`（已停止）

你的系统上已安装 MySQL80 服务，但需要启动。

---

## 🚀 方式 1：使用 Navicat 连接（推荐）

### 步骤 1：启动 MySQL 服务

#### 方式 A：使用 Windows 服务管理器（推荐）

1. **打开 Windows 服务管理器**
   - 按 `Win + R`
   - 输入 `services.msc` 按回车

2. **找到并启动 MySQL80**
   - 在服务列表中找到 `MySQL80`
   - 右键点击 → 选择 `启动`
   - 等待状态变为 `已启动`

#### 方式 B：使用 PowerShell（需要管理员权限）

```powershell
# 以管理员身份打开 PowerShell，然后运行：
Start-Service MySQL80

# 验证启动是否成功
Get-Service MySQL80
```

#### 方式 C：从命令行直接启动

```bash
# 查找 MySQL 安装路径
mysql --version

# 如果能显示版本号，说明已添加到 PATH，可以使用
# 启动 MySQL 服务（可能需要管理员权限）
mysqld --install MySQL80
net start MySQL80
```

### 步骤 2：打开 Navicat 并创建连接

1. **打开 Navicat**

2. **创建新连接**
   - 左上角点击 `连接` → `MySQL`
   - 或右键 `MySQL` → `新连接`

3. **填写连接信息**
   ```
   连接名称: demo2 (或其他名称)
   主机名: localhost 或 127.0.0.1
   端口: 3306
   用户名: root
   密码: <你的 MySQL 密码>
   ```

4. **测试连接**
   - 点击 `测试连接` 按钮
   - 如果成功，会显示 `连接成功`

5. **点击 `确定` 保存连接**

### 步骤 3：检查数据库和表结构

1. **展开连接**
   - 双击或展开刚才创建的连接

2. **查看 demo2 数据库**
   - 应该能看到 `demo2` 数据库

3. **检查表**
   - 展开 `demo2` 数据库
   - 验证以下表是否存在：
     - `users`
     - `subjects`
     - `notes`
     - `groups`
     - `group_members`
     - `note_edit_history` （新表，如果已执行迁移）
     - `note_permissions` （新表，如果已执行迁移）

---

## 🔧 方式 2：通过 Navicat 执行数据库迁移

如果你刚添加的新功能需要新表，可以通过 Navicat 执行 SQL 脚本：

### 步骤 1：打开查询窗口

1. 在 Navicat 中右键 `demo2` 数据库
2. 选择 `新建查询` 或 `查询`

### 步骤 2：执行迁移脚本

1. 打开文件：`src/main/resources/add_group_note_features.sql`
2. 复制所有 SQL 内容
3. 粘贴到 Navicat 的查询窗口
4. 点击运行（`F8` 或工具栏运行按钮）

### 步骤 3：验证迁移成功

```sql
-- 在 Navicat 中执行以下查询验证表结构
SHOW TABLES;

-- 检查新字段是否已添加到 notes 表
DESCRIBE notes;

-- 检查 note_edit_history 表是否存在
DESCRIBE note_edit_history;

-- 检查 note_permissions 表是否存在
DESCRIBE note_permissions;
```

---

## 🐛 常见问题排查

### 问题 1：Navicat 连接失败 - "连接被拒绝"

**原因：** MySQL 服务未启动

**解决方案：**
```powershell
# 检查服务状态
Get-Service MySQL80

# 如果状态是 Stopped，启动它
Start-Service MySQL80 -ErrorAction Stop

# 等待几秒钟让 MySQL 完全启动
Start-Sleep -Seconds 3

# 再次检查状态
Get-Service MySQL80
```

### 问题 2：Navicat 连接失败 - "无法连接到主机"

**原因：** MySQL 端口未监听或被防火墙阻止

**解决方案：**
```powershell
# 检查 3306 端口是否开放
netstat -ano | findstr :3306

# 如果有显示 LISTENING，说明端口正常

# 检查防火墙是否阻止 MySQL
# 打开 Windows Defender 防火墙 → 允许应用通过防火墙
# 确保 MySQL 在允许列表中
```

### 问题 3：Navicat 登录失败 - "密码错误"

**原因：** 用户名或密码不正确

**解决方案：**
```bash
# 在命令行中测试 MySQL 登录
mysql -h localhost -u root -p

# 输入你的密码后，如果看到 mysql> 提示符，说明密码正确

# 查看你在 application.properties 中设置的密码
# 默认可能是在这里：
# src/main/resources/application.properties
```

### 问题 4：Navicat 连接成功，但看不到 demo2 数据库

**原因：** 数据库尚未初始化

**解决方案：**
```sql
-- 在 Navicat 中执行，创建数据库
CREATE DATABASE IF NOT EXISTS demo2 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 然后执行 schema.sql 脚本创建表
-- 1. 在 Navicat 中创建新查询
-- 2. 打开 src/main/resources/schema.sql
-- 3. 复制内容到查询窗口
-- 4. 执行
```

---

## ✅ 启动后的验证步骤

### 步骤 1：验证 MySQL 连接

```bash
# 在命令行中测试
mysql -h localhost -u root -p -e "SELECT VERSION();"

# 输入密码后，应该看到 MySQL 版本号
```

### 步骤 2：验证数据库和表

```sql
-- 在 Navicat 查询窗口中执行
SELECT DATABASE();
SHOW TABLES;
SELECT COUNT(*) FROM users;
```

### 步骤 3：启动 Spring Boot 应用

```bash
cd "e:\软件设计与实作\RevaI-main (1)\RevaI-main"
mvn spring-boot:run
```

---

## 📌 快速参考

| 操作 | 命令/步骤 |
|------|---------|
| 查看 MySQL 状态 | `Get-Service MySQL80` |
| 启动 MySQL | `Start-Service MySQL80` |
| 停止 MySQL | `Stop-Service MySQL80` |
| 测试连接 | `mysql -h localhost -u root -p` |
| Navicat 连接 | 主机: `localhost`, 端口: `3306`, 用户: `root` |

---

## 📞 获取更多帮助

如果以上步骤仍未解决问题，请检查：

1. ✅ MySQL 是否已安装：`mysql --version`
2. ✅ MySQL 服务是否运行：`Get-Service MySQL80`
3. ✅ 端口 3306 是否开放：`netstat -ano | findstr :3306`
4. ✅ 防火墙是否允许 MySQL：Windows Defender 防火墙设置
5. ✅ 用户名和密码是否正确
6. ✅ `application.properties` 中的数据库配置是否正确

