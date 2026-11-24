# T03 设施报修与派工平台

面向校园设施的模拟报修系统。报修人提交并验收，派工员分派并关闭，维修员处理工单并提交维修结果。验收失败时工单回到原维修员，可重复返工。

## 核查入口

| 核查内容 | 文件 |
| --- | --- |
| 功能、角色、七状态流程与统计口径 | [需求说明](docs/requirements.md) |
| 三服务、代码分层、权限和事务边界 | [系统架构](docs/architecture.md) |
| 六张表、ER 图、索引与种子数据 | [数据库设计](docs/database-design.md) |
| 28 个拟建接口及联调约定 | [接口清单](docs/api-doc/README.md) |
| 三人分工、依赖、集成顺序与贡献登记 | [贡献与分工](docs/contribution-table.md) |
| 演示场景、验证证据与最终提交物 | [流程验证](docs/business-flow-record.md) · [交付清单](docs/submission-checklist.md) |

当前阶段是开工骨架。后端已有 Maven 工程、统一响应、健康接口、角色和状态枚举、MyBatis-Plus 分页配置以及 Knife4j 入口。前端已有健康联通页，数据库已有建表和模拟数据。登录、权限与工单业务由三位成员按接口清单实现。

## 仓库结构

```text
T03-facility-repair/
├── backend/                 Java 21 后端、Maven 配置与 Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/edu/course/facilityrepair/
│       │   ├── controller/  HTTP 接口
│       │   ├── service/     权限、业务规则、事务
│       │   ├── mapper/      数据访问接口
│       │   ├── entity/      表映射与枚举
│       │   ├── dto/         请求对象
│       │   ├── vo/          响应视图
│       │   ├── common/      响应与公共错误
│       │   ├── config/      框架配置
│       │   └── security/    JWT、登录身份和拦截器
│       └── resources/      配置和 Mapper XML
├── frontend/                静态联通页与 Nginx 配置
├── database/                schema.sql 与 seed.sql
├── docs/                    设计、接口、测试证据、分工与交付
├── compose.yml              Frontend + Backend + MySQL
└── .env.example             Docker Compose 环境变量示例
```

## Docker Compose 启动

在项目根目录复制配置，编辑 `.env`，为两个数据库账号分别填写本机开发密码，并生成 JWT 签名密钥。

```powershell
Copy-Item .env.example .env
[Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
docker compose up --build -d
docker compose ps
```

- 前端联通页访问 `http://localhost:8081/`。
- 后端健康接口访问 `http://localhost:8080/api/health`。
- Knife4j 访问 `http://localhost:8080/doc.html`，原始 OpenAPI JSON 位于 `/v3/api-docs`。
- MySQL 在数据卷首次初始化时依次执行 `schema.sql` 与 `seed.sql`。已有数据卷需另行执行所需的数据库变更。

## 本地打包与启动

准备 Java 21、Maven 和本地 MySQL 8。用数据库客户端建空库 `facility_repair`，先导入 `database/schema.sql`，再导入 `database/seed.sql`。用户名对应的数据库账号需要已经创建并获得该库的权限。

在项目根目录执行以下命令。环境变量设置在当前 PowerShell 会话，`.env` 由 Compose 读取，本地 Maven 和 Java 使用进程环境变量。

```powershell
$env:DB_URL = 'jdbc:mysql://127.0.0.1:3306/facility_repair?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true'
$env:DB_USER = 'repair_app'
$env:DB_PASSWORD = Read-Host '输入本机数据库密码' -MaskInput
$env:JWT_SECRET = [Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
mvn -f backend/pom.xml package
java -jar backend/target/facility-repair.jar
```

| 环境变量 | 用途 |
| --- | --- |
| `DB_URL`、`DB_USER`、`DB_PASSWORD` | 后端 JDBC 地址与账号，由运行环境注入 |
| `JWT_SECRET` | Base64 编码且解码后至少 32 字节，供 JWT 模块使用 |
| `JWT_TTL_MINUTES` | JWT 有效分钟数，默认 120 |
| `SERVER_PORT` | 本地启动端口，默认 8080 |
| `API_DOCS_ENABLED` | 本地与答辩环境默认开启，按运行环境调整 |
| `DB_NAME`、`MYSQL_ROOT_PASSWORD` | Compose 初始化数据库用 |
| `FRONTEND_PORT`、`BACKEND_PORT` | Compose 映射到本机的端口 |

工单和日志时间以 UTC 存储，展示层可转为当地时间。健康接口用于检查应用存活，数据库初始化由独立数据库探针或导入验证确认。

## 课程依据

以项目上级目录的《期末选题题库及要求.md》和《期末考察方案.md》为准。报告按老师的《7.课程设计报告（模板）.docx》填写，正式提交要求和证据路径见[交付清单](docs/submission-checklist.md)。
