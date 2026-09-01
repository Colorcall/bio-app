package cn.iocoder.yudao.server.controller;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.security.PermitAll;
import java.util.HashMap;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 健康检查 Controller
 * 用于监控系统各组件的健康状态
 */
@Tag(name = "健康检查")
@RestController
@RequestMapping("/health")
@Validated
@Slf4j
public class HealthController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 基础健康检查
     */
    @GetMapping("")
    @PermitAll
    @Operation(summary = "基础健康检查")
    public CommonResult<Map<String, Object>> health() {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "UP");
        result.put("timestamp", System.currentTimeMillis());
        return success(result);
    }

    /**
     * 数据库健康检查
     */
    @GetMapping("/db")
    @PermitAll
    @Operation(summary = "数据库健康检查")
    public CommonResult<Map<String, Object>> checkDatabase() {
        Map<String, Object> result = new HashMap<>();
        try {
            Integer queryResult = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            result.put("mysql", queryResult != null && queryResult == 1);
            result.put("status", "UP");
        } catch (Exception e) {
            log.error("MySQL健康检查失败", e);
            result.put("mysql", false);
            result.put("status", "DOWN");
            result.put("error", e.getMessage());
        }
        result.put("timestamp", System.currentTimeMillis());
        return success(result);
    }

    /**
     * Redis健康检查
     */
    @GetMapping("/redis")
    @PermitAll
    @Operation(summary = "Redis健康检查")
    public CommonResult<Map<String, Object>> checkRedis() {
        Map<String, Object> result = new HashMap<>();
        try {
            RedisConnectionFactory connectionFactory = stringRedisTemplate.getConnectionFactory();
            if (connectionFactory != null) {
                // Use try-with-resources to properly close the connection
                org.springframework.data.redis.connection.RedisConnection connection = connectionFactory.getConnection();
                try {
                    String pong = connection.ping();
                    result.put("redis", "PONG".equals(pong));
                    result.put("status", "UP");
                } finally {
                    connection.close();
                }
            } else {
                result.put("redis", false);
                result.put("status", "DOWN");
                result.put("error", "Redis connection factory is null");
            }
        } catch (Exception e) {
            log.error("Redis健康检查失败", e);
            result.put("redis", false);
            result.put("status", "DOWN");
            result.put("error", e.getMessage());
        }
        result.put("timestamp", System.currentTimeMillis());
        return success(result);
    }

    /**
     * 完整健康检查（MySQL + Redis）
     */
    @GetMapping("/full")
    @PermitAll
    @Operation(summary = "完整健康检查", description = "检查MySQL和Redis连接状态")
    public CommonResult<Map<String, Object>> checkFull() {
        Map<String, Object> result = new HashMap<>();
        boolean allHealthy = true;

        // MySQL检查
        try {
            Integer queryResult = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            result.put("mysql", queryResult != null && queryResult == 1);
        } catch (Exception e) {
            log.error("MySQL健康检查失败", e);
            result.put("mysql", false);
            result.put("mysql_error", e.getMessage());
            allHealthy = false;
        }

        // Redis检查
        try {
            RedisConnectionFactory connectionFactory = stringRedisTemplate.getConnectionFactory();
            if (connectionFactory != null) {
                org.springframework.data.redis.connection.RedisConnection connection = connectionFactory.getConnection();
                try {
                    String pong = connection.ping();
                    result.put("redis", "PONG".equals(pong));
                } finally {
                    connection.close();
                }
            } else {
                result.put("redis", false);
                allHealthy = false;
            }
        } catch (Exception e) {
            log.error("Redis健康检查失败", e);
            result.put("redis", false);
            result.put("redis_error", e.getMessage());
            allHealthy = false;
        }

        result.put("status", allHealthy ? "UP" : "DEGRADED");
        result.put("timestamp", System.currentTimeMillis());
        return success(result);
    }
}
