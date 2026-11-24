# T03 接口清单

共规划 28 个接口。当前开工版实现第 1 项。联调后在此目录存放从 `/v3/api-docs` 导出的 OpenAPI 文件及所需的 Knife4j 截图。

`R` 为报修人，`D` 为派工员，`T` 为维修员。对工单的可见范围统一按原报修人、当前维修员、派工员全量三种规则处理。

| # | 方法和路径 | 角色 | 请求、结果或动作 | 负责人 |
| ---: | --- | --- | --- | --- |
| 1 | `GET /api/health` | 公开 | 应用状态 | A |
| 2 | `POST /api/auth/register` | 公开 | username、password、displayName，返回账户视图 | A |
| 3 | `POST /api/auth/login` | 公开 | username、password，返回 token、expiresAt、账户视图 | A |
| 4 | `GET /api/auth/me` | R/D/T | 当前账户视图 | A |
| 5 | `GET /api/users/technicians` | D | 启用的维修员选择列表 | A |
| 6 | `GET /api/facility-categories` | R/D/T | 分类分页，按 keyword、enabled 过滤 | C |
| 7 | `GET /api/facility-categories/{id}` | R/D/T | 分类详情 | C |
| 8 | `POST /api/facility-categories` | D | code、name，默认启用 | C |
| 9 | `PUT /api/facility-categories/{id}` | D | 修改 code、name | C |
| 10 | `PATCH /api/facility-categories/{id}/enabled` | D | enabled | C |
| 11 | `GET /api/facilities` | R/D/T | 设施分页，按 categoryId、keyword、enabled 过滤 | C |
| 12 | `GET /api/facilities/{id}` | R/D/T | 设施详情 | C |
| 13 | `POST /api/facilities` | D | categoryId、code、name、location，默认启用 | C |
| 14 | `PUT /api/facilities/{id}` | D | 修改 categoryId、code、name、location | C |
| 15 | `PATCH /api/facilities/{id}/enabled` | D | enabled | C |
| 16 | `POST /api/work-orders` | R | requestId、facilityId、title、description，返回新单详情 | A、B |
| 17 | `GET /api/work-orders` | R/D/T | 按 status、facilityId、keyword、from、to 分页查询 | B、C |
| 18 | `GET /api/work-orders/{id}` | R/D/T | 联表详情，含状态、轮次和版本 | B、C |
| 19 | `GET /api/work-orders/{id}/status-logs` | R/D/T | 状态日志，按变更时间及 ID 升序 | B |
| 20 | `GET /api/work-orders/{id}/repair-records` | R/D/T | 维修记录，按轮次升序 | B |
| 21 | `POST /api/work-orders/{id}/assign` | D | version、technicianId、可选 note | B |
| 22 | `POST /api/work-orders/{id}/start` | T | version、可选 note，首次开工或返工开工 | B |
| 23 | `POST /api/work-orders/{id}/finish` | T | version、summary、可选 note | B |
| 24 | `POST /api/work-orders/{id}/accept` | R | version、可选 note | A、B |
| 25 | `POST /api/work-orders/{id}/reject` | R | version、必填 reason | A、B |
| 26 | `POST /api/work-orders/{id}/close` | D | version、可选 note | B |
| 27 | `GET /api/statistics/summary` | D | from、to，返回 averageHandlingMinutes、reworkedOrders | C |
| 28 | `GET /api/statistics/status-distribution` | D | from、to，返回每个状态的数量 | C |

成员 B 负责工单模块集成，成员 A 实现提交、验收与返工分支服务，成员 C 实现工单列表和详情联表 Mapper。类级边界见[分工表](../contribution-table.md)。

## 联调约定

- 受保护接口接收 `Authorization: Bearer <token>`。身份从服务端认证上下文读取。主数据的停用条目只对派工员可见。
- 成功响应采用 `{code, message, data}`，`code` 为 `OK`。创建返回 HTTP 201，其他成功请求返回 200。流转动作成功返回更新后的 `id`、`status`、`version`、`repairRound`。
- 分页参数为 `page`、`size`，默认 1 和 20，每页至多 100。分页数据使用 `records`、`total`、`page`、`size`。
- 时间输入使用带时区的 ISO 8601 字符串。范围是左闭右开。查询过滤可单独指定起点或终点，统计接口要求两者都提供。
- ID、版本、页码和请求字段由 DTO 校验。工单标题、说明、维修内容、备注或退回原因的长度与 SQL 字段对齐。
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
