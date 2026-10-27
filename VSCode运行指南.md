# 在 VSCode 里运行本项目（保姆级教程）

> 适用对象：第一次跑这个项目的同学
> 项目结构：前后端分离
> - 前端 `repair-system-frontend/`（Vue3 + Vite，端口 5173）
> - 后端 `repair-system-backend/`（Spring Boot，端口 8080）
> - 数据库 `sql/schema.sql`（MySQL，库名 `repair_system`）

---

## 第 0 步：用 VSCode 打开项目

1. 打开 VSCode。
2. 菜单 `文件 → 打开文件夹`，选择 `E:\毕业设计`（注意选的是整个目录，不是 frontend 或 backend 子目录）。
3. 右下角如果弹出"是否安装推荐扩展"，点 **安装**（Vue 官方插件 Volar + Java 扩展包）。

**检查点**：左侧资源管理器能看到 `repair-system-backend`、`repair-system-frontend`、`sql`、几个 `.bat` 文件。

---

## 第 1 步：准备数据库（只需一次）

方式 A（推荐，脚本自动做）：
双击根目录 `setup_backend.bat`，按提示输入 MySQL root 密码，脚本会自动建库并导入 `sql/schema.sql`。

方式 B（手动，用 Navicat / phpMyAdmin / 命令行）：
```sql
CREATE DATABASE repair_system DEFAULT CHARACTER SET utf8mb4;
```
然后把 `sql/schema.sql` 整个文件执行一遍。

**检查点**：在 MySQL 里执行 `USE repair_system; SHOW TABLES;` 能看到 8 张表（sys_user、building、room、repair_category、repair_order、repair_log、notification、sys_config）。

> 如果你的 MySQL root 密码不是 `123456`，打开
> `repair-system-backend/src/main/resources/application.yml`，
> 把 `spring.datasource.password` 改成你自己的密码。

---

## 第 2 步：安装后端环境（只需一次）

双击 `setup_backend.bat`（或在 VSCode 里 `Ctrl+Shift+B` 之外用终端菜单运行任务"后端: 首次环境安装"）。

脚本会自动：
1. 找到你电脑上的 JDK（找不到会提示安装 JDK 8）；
2. 下载并解压 Maven 3.9.9 到 `tools\` 目录（走阿里云镜像）；
3. 检测 MySQL 并导入数据库（第 1 步已做可跳过，直接回车）；
4. 预下载后端所有 Maven 依赖（**第一次要 5~15 分钟**，看到进度条不要关窗口）。

**检查点**：最后打印 `Setup finished. Run start_backend.bat now.`

---

## 第 3 步：启动后端

双击 `start_backend.bat`。

窗口里会滚动大量日志，等到出现这一行才算成功：

```
Started RepairApplication in x.xxx seconds
```

**这个窗口不能关**，关了后端就停了。

**检查点**：浏览器打开 http://localhost:8080/api/auth/login 会返回一段 JSON（哪怕是报错 JSON 也说明服务活着）。

---

## 第 4 步：启动前端

另开一个窗口，双击 `start_dev.bat`（依赖之前已装好，直接启动）。

**检查点**：窗口出现

```
VITE vx.x.x  ready in xxx ms
➜  Local:   http://localhost:5173/
```

---

## 第 5 步：登录使用

浏览器打开 http://localhost:5173 ，用默认管理员账号登录：

- 账号：`admin`
- 密码：`admin123`

前端所有 `/api` 请求会由 Vite 代理转发到 `http://localhost:8080`，这就是前后端分离的联调方式。

---

## 在 VSCode 里用任务代替双击（可选）

`Ctrl+Shift+P` → 输入 `Tasks: Run Task`（运行任务）→ 选择：

| 任务 | 作用 |
|---|---|
| 后端: 首次环境安装 (setup_backend) | 相当于双击 setup_backend.bat |
| 后端: 启动 (start_backend) | 相当于双击 start_backend.bat |
| 前端: 安装依赖 (install_deps2) | 重装前端依赖 |
| 前端: 启动 (start_dev) | 启动 Vite 开发服务器 |

日志都显示在 VSCode 内置终端里，不用来回切窗口。

---

## 常见问题排查

| 现象 | 原因 | 解决 |
|---|---|---|
| 后端启动报 `Access denied for user 'root'` | application.yml 里密码不对 | 改成你本机 MySQL root 密码 |
| 后端启动报 `Unknown database 'repair_system'` | 没导入数据库 | 回到第 1 步 |
| `Port 8080 was already in use` | 8080 被占用 | 改 application.yml 里 `server.port`，同时改 `repair-system-frontend/vite.config.js` 代理目标端口 |
| 第一次 mvn 卡很久 | 在下载依赖 | 正常，等 5~15 分钟 |
| 前端页面能开但登录报网络错误 | 后端没启动 | 先跑 start_backend.bat |
| `'java' 不是内部或外部命令` | JDK 没装或没配 PATH | 安装 JDK 8 后重开窗口 |
| MinIO 相关报错 | 没装 MinIO 文件服务 | 不影响登录和基本功能，可先忽略 |

---

## 日常开发只需要两个窗口

1. `start_backend.bat`（后端，保持开着）
2. `start_dev.bat`（前端，保持开着）

改前端代码保存后浏览器自动热更新；改后端代码需要重启后端窗口。
