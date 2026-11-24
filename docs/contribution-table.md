# T03 三人分工与贡献表

开工时用 A、B、C 代称，确认组员后填写姓名和 GitHub 用户名。表中列出拟负责的类。每人将自己的核心改动提交到团队仓库，联调后根据 Git 记录填写实际类、PR 和提交数。

| 成员 | 后端责任 | 主要类与交付物 | 验收证据 |
| --- | --- | --- | --- |
| A | 注册、登录、JWT、BCrypt、角色权限，全局错误响应，报修提交和报修人验收服务 | `AuthController`、`UserController`、`AuthService`、`UserMapper`、`JwtService`、`JwtInterceptor`、`CurrentUser`、`GlobalExceptionHandler`、`ReporterWorkOrderService` | 登录与令牌校验，重复创建冲突，伪造角色与跨用户访问拒绝，验收退回 |
| B | 工单控制器和业务集成，派工、开工、完工、关单，共享状态检查、权限范围和事务 | `WorkOrderController`、`WorkOrderService`、`WorkOrderAccessService`、`WorkOrderTransitionService`、`WorkOrderMapper`、`RepairRecordMapper`、`WorkOrderStatusLogMapper` | 正常闭环、返工循环、事务回滚、并发派工和非法流转 |
| C | 分类与设施管理、多表查询、工单分页 Mapper、统计、数据库脚本和集成配置 | `FacilityCategoryController`、`FacilityController`、`StatisticsController` 及各自的 Service 和 Mapper、`WorkOrderQueryMapper` 与 XML、数据库脚本与 Compose | 主数据启停，带权限和筛选的联表查询，统计结果与库表核对，空库初始化 |

### 协作边界

- A 交付登录身份和权限入口，B 用该身份做工单归属判断，C 在联表 SQL 中实施由 B 给出的数据范围。Controller 与客户端均使用相同的错误码。
- B 统一维护工单控制器和状态写入服务。A 在自己的服务负责提交工单，验收动作委托 B 的事务服务执行状态变更。A 与 B 共用状态日志写入约定，避免同一文件在两个分支上同时改动。
- C 提供工单分页和详情的 Mapper、设施可报修校验、统计 SQL。B 保持工单写入 Mapper 的责任。数据字段、角色、状态和 REST 路径需要变动时，相关成员同步更新接口表及 SQL。
- 三人分别准备自己负责模块的接口测试和报告证据。报告按后端模块分写，示例数据和演示脚本一起复跑。

### 集成顺序

| 节点 | A | B | C | 合并条件 |
| --- | --- | --- | --- | --- |
| 1 约定冻结 | 确认认证上下文与错误码 | 确认状态、版本和归属规则 | 核对表字段与统计口径 | 接口契约与 SQL 对齐，空库可初始化 |
| 2 并行实现 | 认证、报修创建和验收入口 | 工单状态、日志、事务与并发 | 主数据、联表查询与统计 | 各模块能打包，核心权限、状态或查询可验证 |
| 3 集成演示 | 测登录、角色和越权 | 串联报修、派工、维修、返工与关闭 | 核对统计、补齐查询证据和部署 | 导出接口文档与测试集合，三人复跑演示 |
| 4 冻结提交 | 核对认证说明和个人证据 | 核对业务流程记录和答辩路径 | 核对 SQL、部署、报告和材料 | 完成互审、登记实际提交数，给最终版本打 Git tag |

### Git 协作与贡献登记

经组内核查后建立 GitHub 仓库。三位成员分别从 `main` 创建功能分支，例如 `feature/auth-reporter`、`feature/work-order-flow`、`feature/facility-statistics`，通过 PR 互审并合并，保留各自的提交记录。完成后按实际 Git 记录登记贡献。答辩准备时，每人应能指认自己实现的类、接口、SQL、约束和失败路径。

| 成员 | 姓名 / GitHub 用户名 | 实际负责模块与类 | PR 或提交 SHA | 实际提交数 |
| --- | --- | --- | --- | --- |
| A | 待填 | 待实现 | 待填 | 待统计 |
| B | 待填 | 待实现 | 待填 | 待统计 |
| C | 待填 | 待实现 | 待填 | 待统计 |
