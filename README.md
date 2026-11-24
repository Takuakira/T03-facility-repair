# T03 设施报修与派工平台

面向校园设施的模拟报修系统。报修人提交并验收，派工员分派并关闭，维修员处理工单并提交维修结果。验收失败时工单回到原维修员，可重复返工。

## 核查入口

| 核查内容 | 文件 |
| --- | --- |
| 功能、角色、七状态流程与统计口径 | [需求说明](docs/requirements.md) |
| 三服务、代码分层、权限和事务边界 | [系统架构](docs/architecture.md) |
| 六张表、ER 图、索引与种子数据 | [数据库设计](docs/database-design.md) |
| 27 个规划业务接口、健康检查与计数方式 | [接口清单](docs/api-doc/README.md) |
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

## 选择启动方式

可各自在电脑上运行一套开发环境。仓库里的 `schema.sql` 和 `seed.sql` 提供相同的表结构和初始数据，各自运行后产生的数据保存在自己的数据库中。用 Navicat 查看数据时，连接该电脑正在运行的 MySQL。

日常开发可采用下文的本机 MySQL 和 IntelliJ IDEA。需要联启前端、后端和数据库时，可以选择 Docker Compose。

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
- 当前 Compose 配置让后端通过容器网络访问 MySQL。从本机 Navicat 直连容器时，需要为数据库服务额外配置本机端口映射，例如将容器的 `3306` 映射到空闲的 `127.0.0.1:3308`，然后使用 `.env` 中的数据库账号连接。

## 本地打包与启动

### 首次配置

1. 准备 Java 21、Maven 和本地 MySQL 8。
2. 在 Navicat 或其他数据库客户端建立 MySQL 连接，填写本机地址、实际端口和数据库账号。用有权限的账号建空库 `facility_repair`，先导入 `database/schema.sql`，再导入 `database/seed.sql`。
3. 建立后端开发账号并授予项目库权限。在 IDEA 导入 `backend/pom.xml`，将 `DB_URL`、`DB_USER`、`DB_PASSWORD`、`JWT_SECRET` 配置到 `FacilityRepairApplication` 的本地运行配置。生成一次 JWT 密钥并保存在本地配置。

项目库初始化完成后，平时启动服务会继续使用已有数据。新增或修改表结构时，按团队约定执行对应的数据库变更。

### 日常开发

MySQL 运行时可直接在 Navicat 查看表和数据。需要调试接口时，在 IDEA 中用已有配置运行或调试 `FacilityRepairApplication`。后端仍在运行时可继续请求接口；修改 Java 代码后按需在 IDEA 中重新运行。编辑代码或文档时可按需要启动服务。

### 从命令行验证交付包

需要验证打包产物时，在项目根目录执行以下命令。将示例端口和账号换成实际值。环境变量设置在当前 PowerShell 会话，Compose 的 `.env` 由 Compose 读取。

```powershell
$env:DB_URL = 'jdbc:mysql://127.0.0.1:3306/facility_repair?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true'
$env:DB_USER = 'repair_app'
$env:DB_PASSWORD = Read-Host '输入本机数据库密码' -MaskInput
$env:JWT_SECRET = Read-Host '输入已保存的本地 JWT 密钥' -MaskInput
mvn -f backend/pom.xml package
java -jar backend/target/facility-repair.jar
```

首次生成 JWT 密钥时使用 `[Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32))`，并将结果仅保存在本地。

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
