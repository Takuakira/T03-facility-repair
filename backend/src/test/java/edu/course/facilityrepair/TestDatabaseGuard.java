package edu.course.facilityrepair;

import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 数据库集成测试的连接库守卫。
 *
 * <p>回滚、并发类用例会执行清理 SQL 并在专用测试库上创建/删除触发器，因此在任何破坏性操作之前，
 * 先确认当前连接的是专用测试库，避免误连开发库或真实库导致数据被改写。
 */
final class TestDatabaseGuard {

    /** 允许执行破坏性测试的测试库白名单。 */
    private static final Set<String> ALLOWED_TEST_DATABASES =
            Set.of("facility_repair_test", "t03_facility_repair_test");

    private TestDatabaseGuard() {
    }

    /**
     * 校验当前连接库属于专用测试库；不在白名单内则抛出 {@link IllegalStateException} 中止测试。
     * 也可用环境变量 {@code T03_TEST_DATABASE} 指定本次测试允许的库名。
     */
    static void requireTestDatabase(JdbcTemplate jdbcTemplate) {
        String current = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);
        String expected = System.getenv().getOrDefault("T03_TEST_DATABASE", "facility_repair_test");
        boolean allowed = ALLOWED_TEST_DATABASES.contains(current) || expected.equals(current);
        if (!allowed) {
            throw new IllegalStateException("数据库集成测试只允许连接专用测试库，当前连接库：" + current
                    + "；请连接 " + ALLOWED_TEST_DATABASES + "，或通过 T03_TEST_DATABASE 指定测试库名");
        }
    }
}
