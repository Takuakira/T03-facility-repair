# T03 接口测试证据

此目录由 A 汇总 Apifox 或 Postman 测试集合、环境变量示例和执行结果。A、B、C 按[流程验证记录](../business-flow-record.md)提交各自的请求、断言和结果。B 补充并发及回滚的集成测试或执行结果，C 补充与固定数据对照的查询和统计结果。

导出前清除测试工具环境中的账号密码和 Token。每个集合用例应能标出请求、预期 HTTP 状态与业务码，涉及写操作时补充数据库验证。联调后由 A 在可复现的测试环境运行汇总集合，记录实际结果和使用的 Git 版本。

## 运行 Postman 集合

1. 在独立测试库导入 [schema.sql](../../database/schema.sql) 和 [seed.sql](../../database/seed.sql)，启动包含 A、B、C 后端代码的应用。统计断言使用种子数据的默认时间窗口。
2. 导入 [接口测试集合](t03.postman_collection.json) 和 [本地环境示例](t03.local.postman_environment.json)，选择该环境。按应用地址修改 `baseUrl`，在本地环境填写两个报修人、一个派工员和一个启用的维修员的测试账号与密码。使用自建测试账号时，同步修改对应的用户名变量。
3. 按文件夹顺序运行整套集合。登录产生的 Token、工单 ID 和版本号由当前运行传给后续请求。每次运行生成独立的分类编码、设施编码和报修请求 ID。

从仓库根目录也可用 Newman 运行。将含测试密码的环境副本保存在仓库外，再把下面的路径替换为实际路径。

```powershell
newman run docs/api-test/t03.postman_collection.json -e 'C:\path\to\t03.local.private.postman_environment.json'
```

[联调运行记录](run-results.md)记录了实测版本、断言结果和数据库核对结果。

## C 模块 MySQL 测试

在独立 MySQL 8 测试库依次导入 `database/schema.sql`、`database/seed.sql`，设置该库的 `DB_URL`、`DB_USER` 和 `DB_PASSWORD`。测试在 MockMvc 里传入服务端 `CurrentUser`，验证 Controller、Service、Mapper 和 MySQL，测试事务结束后自动回滚。JWT 签发和拦截器可用上面的 Postman 集合和真实 Token 核验。

```powershell
$env:T03_MYSQL_TEST = 'true'
mvn -f backend/pom.xml -Dtest=FacilityAndReportingIntegrationTest test
Remove-Item Env:T03_MYSQL_TEST
```
