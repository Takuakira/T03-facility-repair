# T03 系统架构

```mermaid
flowchart LR
    U["报修人 / 派工员 / 维修员"]
    F["Frontend · Nginx 静态演示页"]
    C["Backend · Spring MVC Controller"]
    S["Service · 权限和事务"]
    M["Mapper · MyBatis-Plus"]
    D["Database · MySQL 8"]
    U --> F -->|同源 REST /api| C --> S --> M --> D
    U -->|Apifox / Knife4j| C
```

## 服务与分层

| 位置 | 设计 |
| --- | --- |
| Frontend | HTML、CSS、JavaScript。Nginx 提供静态文件并反向代理 `/api/`，演示工具可直连后端 |
| Backend | Java 21、Spring Boot 3、Maven、MyBatis-Plus、JJWT、BCrypt、Knife4j。按 Controller、Service、Mapper 分层 |
| Database | MySQL 8，InnoDB、外键、唯一约束和状态相关索引。SQL 脚本由部署或本地建库过程导入 |

Controller 使用 `@Valid` 和请求 DTO，封装为 `Result<VO>`。Service 根据当前用户和业务规则决定读写，声明多表操作事务。Mapper 使用 MyBatis-Plus 完成常规查询，联表、并发条件更新与统计使用 XML 中可审阅的 SQL。Entity 映射库表，VO 明确投影给客户端的字段。

工单 HTTP 入口按职责划分。A 负责报修创建、验收通过和退回。B 负责可派维修员查询、派工、开工、完工、关单和历史记录，并维护所有工单写入共用的事务服务。C 负责工单列表、详情及对应联表查询。各入口使用相同的认证身份与数据权限规则。A 维护设施分类，C 的设施查询和可报修校验同时检查设施与分类的启用状态。

## 认证和权限边界

1. 登录成功签发有有效期的 JWT，签名密钥由环境变量注入。启用账号密码比对使用 BCrypt。注册只创建 `REQUESTER`。
2. 拦截器校验 JWT 签名和有效期，根据用户 ID 查询当前账号及角色。白名单仅设 `GET /api/health` 和注册、登录两个指定 POST 路径。Knife4j 位于 `/api/**` 业务拦截范围之外。
3. 接口角色由服务端判定，工单查询和写入再验证数据范围。报修人按 `reporter_id` 查询，维修员按 `assignee_id` 查询。列表、详情、日志、维修记录和操作接口复用同一权限规则。
4. 关键操作日志记录操作者 ID、工单 ID、动作及结果。密码、哈希、JWT、密钥和认证请求体均排除在响应和日志字段之外。

## 事务和并发

- 创建工单时，`requestId` 由客户端生成 UUID 并在网络重试时复用。工单和首次状态日志在同一事务中插入。并发冲突由 `(reporter_id, request_id)` 唯一键兜底，重复请求返回 `409 DUPLICATE_REQUEST`。仅该唯一键的冲突转换成此错误码。
- 流转时读取当前状态与授权数据，按 ID、旧状态和请求版本执行条件更新，并将 `version` 加 1。SQL 更新行数为 0 时返回 `409 VERSION_CONFLICT`。读取时已发现不匹配的请求版本也返回同一错误码。
- 更新工单后，在同一事务内追加状态日志。提交维修结果时还会增加一条维修记录。若日志或维修记录写入失败，前面的工单更新随事务一起回滚。一次流转使用同一个时间值，记录与日志关联到同一工单。
- 维修记录以 `(work_order_id, round_no)` 保证每轮一条。返工开工时才增加轮次，旧记录可继续检索。

## 查询与错误处理

- 工单列表连接设施、分类和相关用户后投影成 VO，单次分页数据查询加一次计数查询。角色范围参与 SQL 筛选，分页排序固定为 `created_at DESC, id DESC`。
- 状态、设施、标题、创建时间使用绑定变量。各筛选项可组合，单页最多 100 条。
- 统计通过 `AVG`、`COUNT(DISTINCT ...)`、`GROUP BY` 完成。日志和维修记录采用各自的子资源接口查询，按稳定次序返回。
- 全局异常处理区分参数错误、业务错误和服务异常。HTTP 状态和业务错误码定义见[接口清单](api-doc/README.md)。
