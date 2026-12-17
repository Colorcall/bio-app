package cn.iocoder.yudao.server.appsubmission.service;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.mybatis.core.handler.DefaultDBFieldHandler;
import cn.iocoder.yudao.framework.tenant.config.TenantProperties;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.tenant.core.db.TenantDatabaseInterceptor;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.server.appsubmission.controller.vo.AppDataSubmissionCreateReqVO;
import cn.iocoder.yudao.server.appsubmission.dal.AppDataSubmissionMapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/** Opt-in, standalone local MySQL only. Requires a new empty schema and never loads application settings. */
@EnabledIfEnvironmentVariable(named = "FIELD_TEST_MYSQL_PORT", matches = "[1-9][0-9]{4}")
class AppDataSubmissionMySqlTest {
    private AppDataSubmissionCreateReqVO request(String id, String station) {
        var value = new AppDataSubmissionCreateReqVO();
        value.setModuleType("ENV_METEOROLOGY");
        value.setClientRecordId(id);
        value.setBizTitle("气象监测");
        value.setBizSummary(station);
        value.setPayload(Map.of("stationName", station, "recordDate", "2026-12-17 00:00:00"));
        return value;
    }

    @Test
    void concurrentCreatesResolveToOneReceiptPerTenantAndSubmitter() throws Exception {
        int port = Integer.parseInt(System.getenv("FIELD_TEST_MYSQL_PORT"));
        String schema = System.getenv("FIELD_TEST_MYSQL_DB");
        assertTrue(schema != null && schema.matches("field_qa_[a-f0-9]{12}"));
        var source = new DriverManagerDataSource("jdbc:mysql://127.0.0.1:" + port + "/" + schema +
                "?connectTimeout=5000&socketTimeout=15000&sslMode=REQUIRED",
                "field_qa", System.getenv("FIELD_TEST_MYSQL_PASSWORD"));
        var sql = new JdbcTemplate(source);
        assertEquals(0, sql.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()", Integer.class));
        Path ddl = Path.of("..", "sql", "app_submission_review.sql");
        if (!Files.exists(ddl)) ddl = Path.of("sql", "app_submission_review.sql");
        String script = Files.readString(ddl);
        int start = script.indexOf("CREATE TABLE IF NOT EXISTS `app_data_submission`");
        sql.execute(script.substring(start, script.indexOf(';', start)));

        var plugin = new MybatisPlusInterceptor();
        plugin.addInnerInterceptor(new TenantLineInnerInterceptor(new TenantDatabaseInterceptor(new TenantProperties())));
        var config = new MybatisConfiguration();
        var global = GlobalConfigUtils.defaults();
        global.setMetaObjectHandler(new DefaultDBFieldHandler());
        GlobalConfigUtils.setGlobalConfig(config, global);
        config.addMapper(AppDataSubmissionMapper.class);
        var bean = new MybatisSqlSessionFactoryBean();
        bean.setDataSource(source);
        bean.setGlobalConfig(global);
        bean.setConfiguration(config);
        bean.setPlugins(plugin);
        var mapper = new SqlSessionTemplate(bean.getObject()).getMapper(AppDataSubmissionMapper.class);
        var service = new AppDataSubmissionServiceImpl();
        ReflectionTestUtils.setField(service, "mapper", mapper);
        ReflectionTestUtils.setField(service, "adminUserApi", mock(AdminUserApi.class));

        String key = "QA-" + UUID.randomUUID();
        var req = request(key, "EMU");
        int parallel = 12;
        var pool = Executors.newFixedThreadPool(parallel);
        var ready = new CountDownLatch(parallel);
        var startTogether = new CountDownLatch(1);
        var results = new ArrayList<Future<Long>>();
        try {
            TenantContextHolder.setTenantId(71L);
            assertEquals(0L, service.receipt(req, 7101L));
            for (int n = 0; n < parallel; n++) {
                results.add(pool.submit(() -> {
                    try {
                        TenantContextHolder.setTenantId(71L);
                        ready.countDown();
                        assertTrue(startTogether.await(15, TimeUnit.SECONDS));
                        return service.create(request(key, "EMU"), 7101L);
                    } finally {
                        TenantContextHolder.clear();
                    }
                }));
            }
            assertTrue(ready.await(15, TimeUnit.SECONDS));
            startTogether.countDown();
            Long receipt = results.get(0).get(30, TimeUnit.SECONDS);
            assertTrue(receipt > 0);
            for (var future : results) assertEquals(receipt, future.get(30, TimeUnit.SECONDS));
            assertEquals(1, sql.queryForObject("SELECT COUNT(*) FROM app_data_submission", Integer.class));
            assertEquals(receipt, service.receipt(req, 7101L));
            var different = request(key, "DIFFERENT");
            assertEquals(1_009_001_010, assertThrows(ServiceException.class, () -> service.receipt(different, 7101L)).getCode());
            assertEquals(1_009_001_010, assertThrows(ServiceException.class, () -> service.create(different, 7101L)).getCode());
            assertEquals(0L, service.receipt(req, 7202L));
            Long second = service.create(req, 7202L);
            assertNotEquals(receipt, second);
            assertEquals(second, service.receipt(req, 7202L));
            TenantContextHolder.setTenantId(72L);
            assertEquals(0L, service.receipt(req, 7101L));
            Long third = service.create(req, 7101L);
            assertNotEquals(receipt, third);
            assertEquals(third, service.receipt(req, 7101L));
            assertEquals(3, sql.queryForObject("SELECT COUNT(*) FROM app_data_submission", Integer.class));
            System.out.println("PASS MySQL 12 concurrent requests, 1 row, 1 receipt, hash conflicts rejected, 3 independent owners.");
        } finally {
            startTogether.countDown();
            pool.shutdownNow();
            TenantContextHolder.clear();
        }
    }
}
