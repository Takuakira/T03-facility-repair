# T03 数据库设计

数据库采用 MySQL 8 和 InnoDB，表结构使用 `utf8mb4`。在空库按 `schema.sql`、`seed.sql` 的顺序初始化。日志、创建和关闭时间均采用 `DATETIME(3)`，应用和数据库连接使用 UTC。

## ER 图

```mermaid
erDiagram
    SYS_USER ||--o{ WORK_ORDER : submits
    SYS_USER o|--o{ WORK_ORDER : handles
    FACILITY_CATEGORY ||--o{ FACILITY : classifies
    FACILITY ||--o{ WORK_ORDER : referenced_by
    WORK_ORDER ||--o{ REPAIR_RECORD : contains
    SYS_USER ||--o{ REPAIR_RECORD : completes
    WORK_ORDER ||--o{ WORK_ORDER_STATUS_LOG : records
    SYS_USER ||--o{ WORK_ORDER_STATUS_LOG : operates
```

## 字段与索引

| 表 | 关键字段 | 外键、唯一约束与索引 | 模拟行数 |
| --- | --- | --- | ---: |
| `sys_user` | `username`, `password_hash`, `display_name`, `role`, `enabled` | 用户名唯一。角色与启用状态联合索引用于派工员选择维修员 | 10 |
| `facility_category` | `code`, `name`, `enabled` | 分类编码唯一 | 10 |
| `facility` | `category_id`, `code`, `name`, `location`, `enabled` | 分类外键，设施编码唯一，分类与启用状态联合索引 | 10 |
| `work_order` | `request_id`, `reporter_id`, `facility_id`, `assignee_id`, `title`, `description`, `status`, `repair_round`, `version`, `created_at`, `updated_at`, `closed_at` | 报修人、维修员和设施外键。报修人和请求 ID 唯一。按角色数据范围、状态、日期与设施建立查询索引 | 12 |
| `repair_record` | `work_order_id`, `technician_id`, `round_no`, `summary`, `finished_at` | 工单和维修员外键。工单与轮次唯一，维修员索引 | 11 |
| `work_order_status_log` | `work_order_id`, `operator_id`, `from_status`, `to_status`, `note`, `changed_at` | 工单和操作者外键。按工单及时间构建时间线索引，按目标状态、时间和工单索引统计返工 | 62 |

- 外键保留历史数据所需的关联，设施和分类通过 `enabled` 控制可选性。
- 待派工工单的维修员为空，指派后必须有维修员。待派工和已派工的轮次为 0，首次维修开始后从 1 起计。仅已关闭工单有 `closed_at`。
- 用户角色、工单状态和并发计数由服务层维护，角色、工单状态及字段一致性由脚本中的 `CHECK` 约束辅助保护。

## 模拟数据

可用账号为 `requester1` 至 `requester6`、`dispatcher1` 至 `dispatcher2`、`technician1` 至 `technician2`。初始化账号统一使用公开的模拟口令 `DemoRepair2026#`，SQL 中仅保存 BCrypt 哈希。模拟工单建立于 2026-11-20 至 2026-11-23 UTC。

工单 1 为正常关闭样本，2 和 12 为返工后关闭，8 为待返工，11 为待派工。按日期筛选演示数据时可使用 `[2026-11-20T00:00:00Z, 2026-11-24T00:00:00Z)`。
