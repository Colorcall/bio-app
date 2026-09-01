package cn.iocoder.yudao.module.system.service.tenant;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bio-AI 租户数据库用户服务
 * 调用 bio-ai-service 创建租户专属数据库用户
 */
@Service
@Slf4j
public class BioAiTenantDbUserService {

    @Value("${bio-ai.service.url:http://localhost:8100}")
    private String bioAiServiceUrl;

    @Value("${bio-ai.service.target-databases:ruoyi-vue-pro}")
    private String targetDatabases;

    private RestTemplate restTemplate;

    @PostConstruct
    public void init() {
        this.restTemplate = new RestTemplate();
    }

    /**
     * 为租户创建数据库用户
     *
     * @param tenantId 租户ID
     * @return 创建结果
     */
    public CreateDbUserResult createTenantDbUser(Long tenantId) {
        String url = bioAiServiceUrl + "/ai-api/v1/tenant-db-users";
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("tenant-id", String.valueOf(tenantId));
            
            // 请求体 - 使用默认配置自动生成用户名和密码
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("privileges", "SELECT,INSERT,UPDATE,DELETE");
            requestBody.put("db_host", "%");
            // 授权的目标数据库列表
            List<String> dbList = Arrays.asList(targetDatabases.split(","));
            requestBody.put("target_databases", dbList);
            
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            
            @SuppressWarnings("rawtypes")
            ResponseEntity<Map> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                Map.class
            );
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                @SuppressWarnings("unchecked")
                Map<String, Object> body = response.getBody();
                Integer code = (Integer) body.get("code");
                
                if (code != null && code == 0) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) body.get("data");
                    CreateDbUserResult result = new CreateDbUserResult();
                    result.setSuccess(true);
                    result.setDbUsername((String) data.get("db_username"));
                    result.setDbPassword((String) data.get("db_password"));
                    result.setDbHost((String) data.get("db_host"));
                    result.setMessage("租户数据库用户创建成功");
                    
                    log.info("[createTenantDbUser] 租户 {} 数据库用户创建成功: {}", tenantId, result.getDbUsername());
                    return result;
                } else {
                    String msg = (String) body.get("msg");
                    log.error("[createTenantDbUser] 租户 {} 数据库用户创建失败: {}", tenantId, msg);
                    return CreateDbUserResult.fail("创建失败: " + msg);
                }
            }
            
            log.error("[createTenantDbUser] 租户 {} 数据库用户创建失败: HTTP {}", tenantId, response.getStatusCode());
            return CreateDbUserResult.fail("HTTP请求失败: " + response.getStatusCode());
            
        } catch (Exception e) {
            log.error("[createTenantDbUser] 租户 {} 数据库用户创建异常: {}", tenantId, e.getMessage(), e);
            return CreateDbUserResult.fail("创建异常: " + e.getMessage());
        }
    }

    /**
     * 获取租户的数据库用户列表（包含解密密码）
     *
     * @param tenantId 租户ID
     * @return 用户列表
     */
    @SuppressWarnings("unchecked")
    public List<DbUserInfo> getTenantDbUsers(Long tenantId) {
        String url = bioAiServiceUrl + "/ai-api/v1/tenant-db-users";
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("tenant-id", String.valueOf(tenantId));
            
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            
            ResponseEntity<Map> response = restTemplate.exchange(
                url, HttpMethod.GET, entity, Map.class
            );
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                Integer code = (Integer) body.get("code");
                
                if (code != null && code == 0) {
                    Map<String, Object> data = (Map<String, Object>) body.get("data");
                    List<Map<String, Object>> users = (List<Map<String, Object>>) data.get("users");
                    List<DbUserInfo> result = new java.util.ArrayList<>();
                    
                    if (users != null) {
                        for (Map<String, Object> u : users) {
                            DbUserInfo info = new DbUserInfo();
                            info.setId(u.get("id") != null ? ((Number) u.get("id")).longValue() : null);
                            info.setDbUsername((String) u.get("db_username"));
                            info.setDbHost((String) u.get("db_host"));
                            info.setPrivileges((String) u.get("privileges"));
                            info.setStatus((String) u.get("status"));
                            result.add(info);
                        }
                    }
                    return result;
                }
            }
            return java.util.Collections.emptyList();
        } catch (Exception e) {
            log.error("[getTenantDbUsers] 租户 {} 获取数据库用户列表异常: {}", tenantId, e.getMessage());
            return java.util.Collections.emptyList();
        }
    }

    /**
     * 获取租户数据库用户详情（包含解密密码）
     *
     * @param tenantId 租户ID
     * @param userId   用户记录ID
     * @return 用户详情
     */
    @SuppressWarnings("unchecked")
    public DbUserInfo getTenantDbUserDetail(Long tenantId, Long userId) {
        String url = bioAiServiceUrl + "/ai-api/v1/tenant-db-users/" + userId;
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("tenant-id", String.valueOf(tenantId));
            
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            
            ResponseEntity<Map> response = restTemplate.exchange(
                url, HttpMethod.GET, entity, Map.class
            );
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                Integer code = (Integer) body.get("code");
                
                if (code != null && code == 0) {
                    Map<String, Object> data = (Map<String, Object>) body.get("data");
                    DbUserInfo info = new DbUserInfo();
                    info.setId(data.get("id") != null ? ((Number) data.get("id")).longValue() : null);
                    info.setDbUsername((String) data.get("db_username"));
                    info.setDbPassword((String) data.get("db_password"));
                    info.setDbHost((String) data.get("db_host"));
                    info.setPrivileges((String) data.get("privileges"));
                    info.setStatus((String) data.get("status"));
                    return info;
                }
            }
            return null;
        } catch (Exception e) {
            log.error("[getTenantDbUserDetail] 租户 {} 用户 {} 获取详情异常: {}", tenantId, userId, e.getMessage());
            return null;
        }
    }

    /**
     * 更新租户数据库用户权限
     *
     * @param tenantId   租户ID
     * @param userId     用户记录ID
     * @param privileges 新权限字符串
     * @return 是否成功
     */
    @SuppressWarnings("unchecked")
    public boolean updateTenantDbUserPrivileges(Long tenantId, Long userId, String privileges) {
        String url = bioAiServiceUrl + "/ai-api/v1/tenant-db-users/" + userId;
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("tenant-id", String.valueOf(tenantId));
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("privileges", privileges);
            List<String> dbList = Arrays.asList(targetDatabases.split(","));
            requestBody.put("target_databases", dbList);
            
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            
            ResponseEntity<Map> response = restTemplate.exchange(
                url, HttpMethod.PUT, entity, Map.class
            );
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                Integer code = (Integer) body.get("code");
                if (code != null && code == 0) {
                    log.info("[updateTenantDbUserPrivileges] 租户 {} 用户 {} 权限更新成功: {}", tenantId, userId, privileges);
                    return true;
                }
                String msg = (String) body.get("msg");
                log.error("[updateTenantDbUserPrivileges] 更新失败: {}", msg);
            }
            return false;
        } catch (Exception e) {
            log.error("[updateTenantDbUserPrivileges] 租户 {} 用户 {} 更新异常: {}", tenantId, userId, e.getMessage());
            return false;
        }
    }

    /**
     * 删除租户数据库用户（同时删除MySQL用户）
     *
     * @param tenantId 租户ID
     * @param userId   用户记录ID
     * @return 是否成功
     */
    @SuppressWarnings("unchecked")
    public boolean deleteTenantDbUser(Long tenantId, Long userId) {
        String url = bioAiServiceUrl + "/ai-api/v1/tenant-db-users/" + userId + "?drop_mysql_user=true";
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("tenant-id", String.valueOf(tenantId));
            
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            
            ResponseEntity<Map> response = restTemplate.exchange(
                url, HttpMethod.DELETE, entity, Map.class
            );
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                Integer code = (Integer) body.get("code");
                if (code != null && code == 0) {
                    log.info("[deleteTenantDbUser] 租户 {} 用户 {} 删除成功", tenantId, userId);
                    return true;
                }
                String msg = (String) body.get("msg");
                log.error("[deleteTenantDbUser] 删除失败: {}", msg);
            }
            return false;
        } catch (Exception e) {
            log.error("[deleteTenantDbUser] 租户 {} 用户 {} 删除异常: {}", tenantId, userId, e.getMessage());
            return false;
        }
    }

    @Data
    public static class CreateDbUserResult {
        private boolean success;
        private String dbUsername;
        private String dbPassword;
        private String dbHost;
        private String message;

        public static CreateDbUserResult fail(String message) {
            CreateDbUserResult result = new CreateDbUserResult();
            result.setSuccess(false);
            result.setMessage(message);
            return result;
        }
    }

    @Data
    public static class DbUserInfo {
        private Long id;
        private String dbUsername;
        private String dbPassword;
        private String dbHost;
        private String privileges;
        private String status;
    }
}
