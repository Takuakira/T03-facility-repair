# T03 接口测试证据

此目录由 A 汇总 Apifox 或 Postman 测试集合、环境变量示例和执行结果。A、B、C 按[流程验证记录](../business-flow-record.md)提交各自的请求、断言和结果。B 补充并发及回滚的集成测试或执行结果，C 补充与固定数据对照的查询和统计结果。

导出前清除测试工具环境中的账号密码和 Token。每个集合用例应能标出请求、预期 HTTP 状态与业务码，涉及写操作时补充数据库验证。联调后由 A 在可复现的测试环境运行汇总集合，记录实际结果和使用的 Git 版本。

## C 模块 MySQL 测试

在独立 MySQL 8 测试库依次导入 `database/schema.sql`、`database/seed.sql`，设置该库的 `DB_URL`、`DB_USER` 和 `DB_PASSWORD`。测试在 MockMvc 里传入服务端 `CurrentUser`，验证 Controller、Service、Mapper 和 MySQL，测试事务结束后自动回滚。JWT 签发和拦截器需在 A 的实现合并后用真实 Token 复验。

```powershell
$env:T03_MYSQL_TEST = 'true'
mvn -f backend/pom.xml -Dtest=FacilityAndReportingIntegrationTest test
Remove-Item Env:T03_MYSQL_TEST
```
