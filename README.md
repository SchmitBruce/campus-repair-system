# 高校后勤报修系统 - 智能调度版本

基于 Spring Boot + Vue.js + MySQL 的智能报修管理系统。

## 技术栈

| 层级 | 技术 | 说明 |
|------|------|------|
| **前端** | Vue 3 + Vite + Element Plus | SPA 单页应用 |
| **后端** | Spring Boot 2.7 + MyBatis-Plus | RESTful API |
| **数据库** | MySQL 8.0 + Redis | 关系数据 + 缓存 |
| **AI 服务** | Python FastAPI + Qwen/LLM | 智能分类、优先级、人员匹配 |
| **部署** | Docker Compose | 容器化一键部署 |

## 目录结构

```
E:\毕业设计\
├── repair-system-backend/          # Spring Boot 后端
│   ├── pom.xml                     # Maven 依赖配置
│   └── src/main/java/com/repair/
│       ├── RepairApplication.java  # 启动入口
│       ├── common/                 # 通用类 (Result, PageResult)
│       ├── config/                 # 配置类 (CORS, MyBatis-Plus)
│       ├── entity/                 # 数据库实体类
│       ├── mapper/                 # MyBatis Mapper 接口
│       ├── controller/             # REST API 控制器
│       ├── service/                # 业务逻辑层
│       └── util/                   # 工具类 (JWT)
│
├── repair-system-frontend/         # Vue.js 前端
│   ├── index.html                  # 入口 HTML
│   ├── package.json                # npm 依赖
│   ├── vite.config.js              # Vite 配置 (含代理)
│   └── src/
│       ├── main.js                 # 应用入口
│       ├── App.vue                 # 根组件
│       ├── api/index.js            # Axios 封装 + API 方法
│       ├── router/index.js         # Vue Router 路由表
│       ├── stores/user.js          # Pinia 用户状态
│       └── views/                  # 页面视图组件
│           ├── Login.vue           # 登录页
│           ├── Register.vue        # 注册页
│           ├── Layout.vue          # 主框架 (侧边栏+顶部栏)
│           ├── Dashboard.vue       # 工作台 (统计卡片+快捷入口)
│           ├── OrderSubmit.vue     # 提交报修 (含 AI 预览)
│           ├── MyOrders.vue        # 我的工单列表
│           ├── WorkerOrders.vue    # 维修接单列表
│           ├── AdminUsers.vue      # 用户管理
│           ├── BuildingManage.vue  # 楼栋管理
│           ├── Statistics.vue      # 统计分析 (ECharts 图表)
│           └── Profile.vue         # 个人中心
│
├── sql/schema.sql                  # 数据库建表脚本
├── .gitignore                      # Git 忽略规则
└── README.md                       # 本文件
```

## 快速启动

### 1. 前置环境
- JDK 11+
- Node.js 18+
- MySQL 8.0+
- Redis (可选)

### 2. 初始化数据库
```bash
mysql -u root -p < sql/schema.sql
```

### 3. 启动后端
```bash
cd repair-system-backend
mvn spring-boot:run
# 默认端口: 8080
```

修改 `src/main/resources/application.yml` 中的数据库密码。

### 4. 启动前端
```bash
cd repair-system-frontend
npm install
npm run dev
# 默认端口: 5173
```

### 5. 访问系统
- 前端: http://localhost:5173
- 后端 API: http://localhost:8080/api/...

默认管理员账号: `admin` / `admin123`

## API 接口一览

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| POST | /api/auth/login | 用户登录 | ❌ |
| POST | /api/auth/register | 用户注册 | ❌ |
| GET  | /api/auth/info | 获取当前用户 | ✅ |
| POST | /api/orders | 提交报修工单 | ✅ |
| GET  | /api/orders | 分页查询工单列表 | ✅ |
| GET  | /api/orders/{id} | 工单详情 | ✅ |
| PUT  | /api/orders/{id}/accept | 受理工单 | ✅ |
| PUT  | /api/orders/{id}/assign | 派单给维修人员 | ✅ |
| PUT  | /api/orders/{id}/start | 开始处理 | ✅ |
| PUT  | /api/orders/{id}/complete | 完成工单 | ✅ |
| PUT  | /api/orders/{id}/evaluate | 评价工单 | ✅ |
| PUT  | /api/orders/{id}/cancel | 取消工单 | ✅ |
| GET  | /api/orders/ai/classify | AI自动分类描述 | ✅ |
| GET  | /api/orders/ai/match | AI推荐维修人员 | ✅ |

## 功能模块

### 学生端
- [x] 登录/注册
- [x] 提交报修工单（支持文字描述 + 图片上传）
- [x] AI 自动分类与优先级建议
- [x] 查看自己所有工单
- [x] 取消未受理的工单
- [x] 对已完成工单进行评价

### 维修人员端
- [x] 查看待接单工单列表
- [x] 开始处理 / 完成工单
- [x] 查看工单详细信息

### 管理员端
- [x] 用户管理（添加、编辑、禁用、删除）
- [x] 楼栋管理（添加、编辑、停用）
- [x] 工单全局监控与统计
- [x] ECharts 数据可视化报表

## AI 智能调度

系统内置两层 AI 机制：

1. **NLU 自然语言理解** — 优先调用外部 LLM（Qwen/GLM），失败时自动降级为关键词匹配规则引擎
2. **多维权重匹配** — 根据技能覆盖度、当前负载、地理位置、历史口碑综合评分推荐维修人员

后续可对接真实 AI 微服务提升准确率。

## 开发计划

- [ ] 文件上传至 MinIO/OSS
- [ ] WebSocket 实时推送
- [ ] SSE 服务端事件通知
- [ ] RBAC 细粒度权限控制 (Spring Security)
- [ ] JWT Token 自动续期
- [ ] 单元测试覆盖
- [ ] Docker 容器化打包
- [ ] Uni-app 移动端适配
