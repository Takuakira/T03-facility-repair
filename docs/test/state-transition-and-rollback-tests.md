# 工单状态流转与回滚集成测试

B 模块（工单流转）的集成测试整理稿，源码位于 `backend/src/test/java/edu/course/facilityrepair/`。覆盖状态机全部合法流转、非法流转拒绝、乐观锁版本冲突、多表写入回滚与并发派工。

## 一、按评审意见完成的修改

针对 PR 评审提出的待处理项，本次改动如下：

1. **数据库集成测试加显式启用开关**：B 的两组测试与 C 的测试一致，仅在环境变量 `T03_MYSQL_TEST=true` 时执行；默认 `mvn test` 全部跳过，不加载 Spring 上下文、不连接数据库。
2. **专用测试库连接校验**：新增 `TestDatabaseGuard`，在执行任何清理 SQL、触发器创建/删除之前，先通过 `SELECT DATABASE()` 校验当前连接库在固定白名单内（`facility_repair_test`、`t03_facility_repair_test`）；不在白名单内直接抛 `IllegalStateException` 中止，不做任何写操作。白名单不接受环境变量覆盖。
3. **测试说明补齐准备与运行方法**：见第四节，包含专用库建库导数据、环境变量、默认跳过与显式启用两种执行方式。
4. **分支依赖说明**：本分支只含 B 的代码，测试引用的认证类型、设施校验来自 A、C 分支；单独合入 main 仍需等 A、C 先合入后联调编译，见第六节。

## 二、测试清单

### 1. WorkOrderFlowIntegrationTest（37 项）

类级 `@Transactional`，用例结束自动回滚，不改动种子库。HTTP 用例通过 `requestAttr` 注入 `CurrentUser`，控制器用 `MockMvcBuilders.standaloneSetup` 装配，并挂载 `GlobalExceptionHandler`。

| 编号 | 用例 | 覆盖场景 | 关键断言 |
| --- | --- | --- | --- |
| F1 | `dispatcherCanListEnabledTechniciansOnly` | #5 派工候选 | 只返回启用维修员；停用 technician2 后剩 1 人 |
| F2 | `fullFlowFromAssignToClose` | #21–#24、#26、#19–#20 正常闭环 | 11 号工单 v0→v5 到 `CLOSED`，轮次 1，6 条状态日志、1 条维修记录、`closed_at` 非空；历史接口首条 `fromStatus=null` |
| F3 | `rejectThenReworkProducesSecondRound` | #25 退回返工 | 7 号工单 `REWORK_REQUIRED` 后再次开工，轮次 2、维修记录 2 条、日志 9 条，退回原因落库 |
| F4 | `historyRespectsDataScope` | #19–#20 数据范围 | 原报修人、当前维修员、派工员可查；其他报修人、其他维修员 404 `NOT_FOUND` |
| F5 | `roleAndAuthenticationChecks` | 全接口身份校验 | 无身份 401 `UNAUTHORIZED`；报修人派工、维修员关单 403 `FORBIDDEN` |
| F6 | `invalidTransitionAndVersionConflict` | #22、#26 非法流转 | 待派工关单、已派工完工 409 `INVALID_TRANSITION`；过期 version 409 `VERSION_CONFLICT` |
| F7 | `disabledTechnicianCannotBeAssigned` | #21 指派校验 | 停用维修员 400 `VALIDATION_ERROR` |
| F8 | `createWritesFirstLogAndRejectsDuplicateRequest` | #16 建单幂等 | 首条日志与工单同事务；同 requestId 重复提交 409 `DUPLICATE_REQUEST` |
| F9 | `createRejectsUnavailableFacility` | #16 建单校验 | 不存在设施 400 `VALIDATION_ERROR` |
| F10 | `rejectsActionOutsideSourceStatus`（参数化 28 组） | 状态机矩阵 | assign、start、finish、accept、reject、close 六个动作在非源状态下一律 409 `INVALID_TRANSITION` |

状态机矩阵使用的种子工单与版本：1 `CLOSED` v5、6 `ACCEPTED` v4、7 `PENDING_ACCEPTANCE` v3、9 `REPAIRING` v2、10 `ASSIGNED` v1、11 `PENDING_ASSIGNMENT` v0。

### 2. WorkOrderRollbackIntegrationTest（4 项）

刻意不使用 `@Transactional`：只有业务方法真正提交或回滚，才能验证多表写入的原子性。每个用例前后自行还原 9、11 号工单的种子状态。

| 编号 | 用例 | 注入方式 | 关键断言 |
| --- | --- | --- | --- |
| R1 | `failedRepairRecordRollsBackWorkOrderUpdate` | 预置第 1 轮维修记录，触发 `uk_repair_order_round` 唯一键冲突 | 409 `DUPLICATE_KEY`；工单仍 `REPAIRING` v2，记录数 1、日志数 3 |
| R2 | `statusLogFailureRollsBackOrderAndRepairRecord` | 在 `work_order_status_log` 上建临时触发器 `SIGNAL SQLSTATE '45000'`，让日志写入失败 | 500 `INTERNAL_ERROR`；工单状态、版本、`closed_at` 不变，维修记录 0 条、日志仍 3 条，工单更新与维修记录一并回滚 |
| R3 | `staleVersionAssignLeavesNoSideEffects` | 以过期 version 派工 | 409 `VERSION_CONFLICT`；工单 v0、`assignee_id` 为空、日志仍 1 条 |
| R4 | `concurrentAssignKeepsSingleWinner` | 两个派工员经 `CyclicBarrier` 同时以 v0 派同一张工单 | 恰好 1 个成功、1 个 409 `VERSION_CONFLICT`；最终 v1、只保存一个维修员、只追加 1 条派工日志 |

R2 对应 `docs/business-flow-record.md` 的「多表事务回滚」，R4 对应「并发派工」，两者此前只有文字预期，没有可执行用例。

## 三、与业务联调场景的对应

| 业务场景 | 验收人 | 对应用例 |
| --- | --- | --- |
| 派工候选人与指派校验 | B | F1、F7 |
| 正常闭环 | B | F2、F4 |
| 返工后二次验收 | B | F3 |
| 非法流转和完工校验 | B | F6、F10 |
| 重复创建 | A（B 提供实现） | F8 |
| 并发派工 | B | R4 |
| 多表事务回滚 | B | R1、R2 |
| 横向越权（工单入口） | A | F4 |

## 四、准备与运行方式

### 4.1 准备专用测试库

在独立 MySQL（不要使用开发库或真实库）上创建专用测试库，并按顺序导入建表脚本与种子数据，六张表应为 10、10、10、12、11、62 行：

```sql
CREATE DATABASE facility_repair_test DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
-- 依次执行 database/schema.sql、database/seed.sql
```

### 4.2 环境变量

| 变量 | 说明 |
| --- | --- |
| `T03_MYSQL_TEST` | 集成测试开关，仅当值为 `true` 时执行数据库测试；不设置或为其他值时默认全部跳过 |
| `DB_URL` | 专用测试库 JDBC 地址，库名必须在测试库白名单内 |
| `DB_USER` / `DB_PASSWORD` | 测试库账号密码 |
| `JWT_SECRET` | Base64 编码的密钥；写明文会在 `JwtService` 构造时抛 `Illegal base64 character` |

```powershell
$env:T03_MYSQL_TEST = 'true'
$env:DB_URL         = 'jdbc:mysql://127.0.0.1:3306/facility_repair_test?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true'
$env:DB_USER        = 'repair_app'
$env:DB_PASSWORD    = '<测试库密码>'
$env:JWT_SECRET     = '<Base64 密钥>'
```

### 4.3 执行命令

默认执行（不设置 `T03_MYSQL_TEST`）：B、C 的数据库集成测试全部跳过，只做编译。

```powershell
mvn -f backend/pom.xml test
```

显式启用后，在专用测试库执行状态流转与回滚两组用例：

```powershell
mvn -f backend/pom.xml -Dtest="WorkOrderFlowIntegrationTest,WorkOrderRollbackIntegrationTest" test
```

执行全部后端测试（含 C 的 4 项）：

```powershell
mvn -f backend/pom.xml test
```

### 4.4 库名守卫说明

`TestDatabaseGuard.requireTestDatabase` 在 `@BeforeEach`（清理/还原之前）和回滚类的 `@AfterEach`（清理 SQL、触发器删除之前）都会执行。白名单固定为 `facility_repair_test`、`t03_facility_repair_test`，不接受任何环境变量覆盖；连接库不在白名单内时测试直接报错中止，不会执行任何 `DELETE`、`UPDATE` 或触发器语句。

## 五、实测结果（2026-12-06）

环境：JDK 21.0.11、Maven 3.9.11、MySQL 8.0.29、专用库 `facility_repair_test` 种子数据。

**默认执行（未设置 `T03_MYSQL_TEST`）**：三组数据库集成测试全部 `Skipped`，未连接数据库、未加载业务上下文。

**显式启用（`T03_MYSQL_TEST=true`，专用测试库）**：

| 测试类 | 数量 | 结果 |
| --- | --- | --- |
| WorkOrderFlowIntegrationTest | 37 | 全部通过 |
| WorkOrderRollbackIntegrationTest | 4 | 全部通过 |
| FacilityAndReportingIntegrationTest（C） | 4 | 全部通过 |
| 合计 | 45 | 失败 0、错误 0 |

**守卫反向验证**：将连接切到非白名单库 `facility_repair` 并启用开关，同时保留旧的 `T03_TEST_DATABASE=facility_repair` 环境变量，B 的两组测试仍在守卫处抛 `IllegalStateException` 中止；对照库工单状态、版本、预置维修记录与日志数量均未被改动，临时触发器未残留。

跑完专用库后数据回到种子状态：9 号工单 `REPAIRING` v2、11 号工单 `PENDING_ASSIGNMENT` v0，维修记录 11 条、状态日志 62 条，临时触发器已删除。

## 六、注意事项

1. 本目录分支 `feature/work-order-flow` 只包含 B 负责的类，测试引用的 `ResultCode`、`BusinessException`、`GlobalExceptionHandler`、`CurrentUser`、`FacilityMapper` 来自 A、C 的代码。在本目录单独执行 `mvn test` 会编译失败，需先合并 A、C 分支；上述结果是在合并后的基线上取得的。
2. 用例依赖种子数据中的固定 ID（工单 1、6、7、9、10、11，用户 1、3、4、5、6、7、8、9、10），删改 `seed.sql` 后需同步调整断言。
3. R1–R4 会真实写库，但均自带前后清理；R2 会创建并删除临时触发器，请务必在专用测试库运行，不要连开发库或真实库。
4. 改动已在本地提交，未推送到远程。
