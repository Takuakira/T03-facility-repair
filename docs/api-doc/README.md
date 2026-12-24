# T03 接口清单

课程 4.4 要求至少 25 个 RESTful 接口，覆盖登录、基础数据管理、工单创建和查询、状态流转、异常处理与统计。T03 的联调版本已实现 **27 个业务接口**，另有 1 个健康接口。

## 接口计数

| 业务范围 | 编号 | 数量 |
| --- | --- | ---: |
| 注册、登录、当前账号和派工候选人 | #2–5 | 4 |
| 设施及分类的列表、详情、新增、编辑和启停 | #6–15 | 10 |
| 工单创建、列表、详情、状态日志和维修记录 | #16–20 | 5 |
| 派工、开工、完工、验收通过、退回、关单 | #21–26 | 6 |
| 处理指标与状态分布 | #27–28 | 2 |
| **业务接口合计** | **#2–28** | **27** |

按 HTTP 方法与路径的组合计数。同一路径的 GET 和 POST 分别对应查询与创建。列表的筛选条件、角色差异、分页及响应码共用该接口，首次开工和返工开工也共用 #22。

第 26 项是派工员在验收通过后关闭工单的入口。第 27 项按关闭时间和返工事件时间计算平均处理时长和返工单数，第 28 项按创建时间筛选工单并展示当前状态分布。这三项各自对应既定的流程或统计需求。

## 方法路径与负责人

`R` 为报修人，`D` 为派工员，`T` 为维修员。对工单的可见范围统一按原报修人、当前维修员、派工员全量三种规则处理。

| # | 方法和路径 | 角色 | 请求、结果或动作 | 负责人 |
| ---: | --- | --- | --- | --- |
| 1 | `GET /api/health` | 公开 | 应用状态 | A |
| 2 | `POST /api/auth/register` | 公开 | username、password、displayName，返回账户视图 | A |
| 3 | `POST /api/auth/login` | 公开 | username、password，返回 token、expiresAt、账户视图 | A |
| 4 | `GET /api/auth/me` | R/D/T | 当前账户视图 | A |
| 5 | `GET /api/users/technicians` | D | 启用的维修员列表，可传 `categoryId` 获取派工推荐 | B |
| 6 | `GET /api/facility-categories` | R/D/T | 分类分页，按 keyword、enabled 过滤 | A |
| 7 | `GET /api/facility-categories/{id}` | R/D/T | 分类详情 | A |
| 8 | `POST /api/facility-categories` | D | code、name，默认启用 | A |
| 9 | `PUT /api/facility-categories/{id}` | D | 修改 code、name | A |
| 10 | `PATCH /api/facility-categories/{id}/enabled` | D | enabled | A |
| 11 | `GET /api/facilities` | R/D/T | 设施分页，按 categoryId、keyword、enabled 过滤 | C |
| 12 | `GET /api/facilities/{id}` | R/D/T | 设施详情 | C |
| 13 | `POST /api/facilities` | D | categoryId、code、name、location，默认启用 | C |
| 14 | `PUT /api/facilities/{id}` | D | 修改 categoryId、code、name、location | C |
| 15 | `PATCH /api/facilities/{id}/enabled` | D | enabled | C |
| 16 | `POST /api/work-orders` | R | requestId、facilityId、title、description，返回新单详情 | A |
| 17 | `GET /api/work-orders` | R/D/T | 按 status、facilityId、keyword、from、to 分页查询 | C |
| 18 | `GET /api/work-orders/{id}` | R/D/T | 联表详情，含状态、轮次和版本 | C |
| 19 | `GET /api/work-orders/{id}/status-logs` | R/D/T | 状态日志，按变更时间及 ID 升序 | B |
| 20 | `GET /api/work-orders/{id}/repair-records` | R/D/T | 维修记录，按轮次升序 | B |
| 21 | `POST /api/work-orders/{id}/assign` | D | version、technicianId、可选 note | B |
| 22 | `POST /api/work-orders/{id}/start` | T | version、可选 note，首次开工或返工开工 | B |
| 23 | `POST /api/work-orders/{id}/finish` | T | version、summary、可选 note | B |
| 24 | `POST /api/work-orders/{id}/accept` | R | version、可选 note | A |
| 25 | `POST /api/work-orders/{id}/reject` | R | version、必填 reason | A |
| 26 | `POST /api/work-orders/{id}/close` | D | version、可选 note | B |
| 27 | `GET /api/statistics/summary` | D | from、to，返回 averageHandlingMinutes、reworkedOrders | C |
| 28 | `GET /api/statistics/status-distribution` | D | from、to，返回每个状态的数量 | C |

负责人指接口入口和该接口用例的开发责任。A 负责 11 个业务接口及健康检查，B 负责 7 个业务接口，C 负责 9 个业务接口。A 的工单创建、验收和退回入口调用 B 的统一写入服务。B 负责派工候选人查询和指派校验，两者共用维修员可派条件。C 的工单列表与详情复用 B 定义的数据范围，并实现对应的查询 SQL。类级边界见[分工表](../contribution-table.md)。

## 派工时如何推荐维修员

派工员打开待派工工单时，页面将详情中的 `categoryId` 传给 #5。例如，供电类工单请求 `GET /api/users/technicians?categoryId=2`。不传该参数时，接口仍按编号升序返回 `id`、`username`、`displayName`。传入正整数时，每位启用的维修员多返回两项统计。

| 字段 | 统计范围 | 排序规则 |
| --- | --- | --- |
| `activeOrderCount` | 该维修员名下所有分类中已派工、维修中、待返工的工单数 | 越少越靠前 |
| `categoryCompletedCount` | 按设施当前分类统计该维修员已关闭的同类工单，每张工单只计一次 | 当前任务数相同时，越多越靠前 |

没有历史工单的维修员也会列出，计数为 0。两项都相同时按维修员编号升序展示。若多人并列第一，页面会显示并列人数。刷新工单可重新查询。派工员可选任意启用的维修员，点击“指派维修员”后才调用 #21，原有角色、工单状态和版本校验保持不变。

## C 模块联调契约

- **A 的 JWT 拦截器。** 校验 Token 签名、有效期和账号状态后，通过 `request.setAttribute(CurrentUser.ATTRIBUTE, new CurrentUser(userId, role))` 提供服务端身份，`role` 使用项目的 `Role` 枚举。C 的接口从该请求属性取身份，缺少身份返回 `401 UNAUTHORIZED`。A 的全局异常处理就绪后复用 `ApiException.status()`、`code()` 和 `getMessage()` 生成 `Result.error(...)`，并接替当前仅作用于 C Controller 的 `QueryApiExceptionHandler`。
- **A 的设施分类。** C 直接关联 `facility_category`，读取 `id`、`name`、`enabled`。A 的启停操作更新 `enabled`，C 即可按该值联动设施可见性和可报修性。分类 CRUD 接口可并行开发。
- **B 的工单写入与历史。** 请确认工单归属和时间仍使用 `reporter_id`、`assignee_id`、`created_at`、`closed_at` 和日志的 `to_status`、`changed_at`。列表、计数、详情和历史记录采用同一可见规则，报修人按本人 `reporter_id`，维修员按本人 `assignee_id`，派工员可查全量。B 建单时可调用 `FacilityService.requireReportable(facilityId)`；关单写 `closed_at`，退回写 `to_status='REWORK_REQUIRED'` 及 `changed_at`，供统计读取。
- **C 的响应。** 设施包含 `enabled` 和 `categoryEnabled`。工单列表和详情返回设施、分类、报修人与维修员名称，待派工工单的维修员字段为空，响应中的工单日期为 UTC。状态分布返回七项 `{status,count}`，缺失状态补零。

## 提交验收

- 启动三分支联调版本后，访问 `http://127.0.0.1:8080/doc.html` 查看 Knife4j，访问 `http://127.0.0.1:8080/v3/api-docs` 获取实时 OpenAPI。应用使用其他地址或端口时替换相应部分。
- 2026-12-06 在 A `5d47886`、B `d60f549`、C `dc78761` 的组合版本上核对，两处文档入口均返回 `200`，28 组 HTTP 方法和路径与上表逐项一致。离线文件由实时接口导出，服务地址采用相对路径，并补充了 JWT Bearer 认证标记。健康检查、注册和登录标为公开。[OpenAPI 导出](openapi.json)
- 主流程、返工、越权和统计的实测结果可在接口联调记录中查阅。按接口编号能定位到 Postman 中的对应请求。[联调运行记录](../api-test/run-results.md)

## 联调约定

- 受保护接口接收 `Authorization: Bearer <token>`。身份从服务端认证上下文读取。主数据的停用条目只对派工员可见。
- 成功响应采用 `{code, message, data}`，`code` 为 `OK`。创建返回 HTTP 201，其他成功请求返回 200。流转动作成功返回更新后的 `id`、`status`、`version`、`repairRound`。
- 分页参数为 `page`、`size`，默认 1 和 20，每页至多 100。分页数据使用 `records`、`total`、`page`、`size`。
- 时间输入使用带时区的 ISO 8601 字符串。范围是左闭右开。查询过滤可单独指定起点或终点，统计接口要求两者都提供。
- 各入口负责人在 DTO 和参数约束中校验 ID、版本、页码和请求字段。工单标题、说明、维修内容、备注或退回原因的长度与 SQL 字段对齐。A 维护全局异常处理与统一错误响应。
- 业务异常响应的 `data` 为 `null`，敏感字段和内部堆栈不进入响应。

| HTTP | 业务码 | 场景 |
| ---: | --- | --- |
| 400 | `VALIDATION_ERROR` | 字段或时间范围不合法，设施或维修员不可选 |
| 401 | `UNAUTHORIZED` | 登录失败，Token 缺失、无效或过期 |
| 403 | `FORBIDDEN` | 当前角色无权限执行该动作 |
| 404 | `NOT_FOUND` | 记录不存在，或不在当前账号可见范围 |
| 409 | `DUPLICATE_REQUEST` | 同一报修人重复使用 requestId |
| 409 | `DUPLICATE_KEY` | 用户名、设施编码或分类编码重复 |
| 409 | `INVALID_TRANSITION` | 当前状态不接受请求动作 |
| 409 | `VERSION_CONFLICT` | 本客户端数据过期或并发更新失败 |
| 500 | `INTERNAL_ERROR` | 未预期的系统异常 |
