package cn.iocoder.yudao.module.webgis.biz.service.datasource.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.*;
import cn.iocoder.yudao.module.webgis.biz.convert.datasource.DatasourceConvert;
import cn.iocoder.yudao.module.webgis.biz.dal.dataobject.datasource.DatasourceDO;
import cn.iocoder.yudao.module.webgis.biz.dal.mysql.datasource.DatasourceMapper;
import cn.iocoder.yudao.module.webgis.biz.service.datasource.DatasourceService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import static cn.iocoder.yudao.module.webgis.biz.framework.cache.WebGISCacheConstants.*;

import javax.annotation.Resource;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;

import static java.util.Collections.singletonList;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.webgis.api.enums.ErrorCodeConstants.*;

/**
 * WebGIS 数据源 Service 实现类
 *
 * @author Cascade
 */
@Service
@Validated
@Slf4j
public class DatasourceServiceImpl implements DatasourceService {

    private static final List<String> GEO_SERVER_PROBE_PATHS = Arrays.asList(
            "rest/about/version.json",
            "ows?service=WMS&request=GetCapabilities",
            "wms?service=WMS&request=GetCapabilities"
    );

    @Resource
    private DatasourceMapper datasourceMapper;

    @Override
    @CacheEvict(value = DATASOURCE_LIST, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId()")
    public Long createDatasource(DatasourceCreateReqVO createReqVO) {
        // 校验同名数据源
        validateDatasourceNameUnique(null, createReqVO.getName());
        
        // 插入
        DatasourceDO datasource = DatasourceConvert.INSTANCE.convert(createReqVO);
        // 默认启用
        if (datasource.getEnabled() == null) {
            datasource.setEnabled(true);
        }
        // 为不同类型的数据源设置默认测试查询
        if (datasource.getTestQuery() == null) {
            datasource.setTestQuery(getDefaultTestQuery(datasource.getType()));
        }
        datasourceMapper.insert(datasource);
        log.debug("[createDatasource] Created datasource id={}, evicted list cache for tenant={}", 
                datasource.getId(), TenantContextHolder.getTenantId());
        
        // 返回
        return datasource.getId();
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = DATASOURCE_BY_ID, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId() + ':' + #updateReqVO.id"),
            @CacheEvict(value = DATASOURCE_LIST, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId()")
    })
    public void updateDatasource(DatasourceUpdateReqVO updateReqVO) {
        // 校验存在
        validateDatasourceExists(updateReqVO.getId());
        // 校验同名数据源
        validateDatasourceNameUnique(updateReqVO.getId(), updateReqVO.getName());
        
        // 更新
        DatasourceDO updateObj = DatasourceConvert.INSTANCE.convert(updateReqVO);
        if (StringUtils.isBlank(updateObj.getTestQuery())) {
            updateObj.setTestQuery(getDefaultTestQuery(updateObj.getType()));
        }
        datasourceMapper.updateById(updateObj);
        log.debug("[updateDatasource] Updated datasource id={}, evicted caches for tenant={}", 
                updateReqVO.getId(), TenantContextHolder.getTenantId());
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = DATASOURCE_BY_ID, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId() + ':' + #id"),
            @CacheEvict(value = DATASOURCE_LIST, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId()")
    })
    public void deleteDatasource(Long id) {
        // 校验存在
        validateDatasourceExists(id);
        // 删除
        datasourceMapper.deleteById(id);
        log.debug("[deleteDatasource] Deleted datasource id={}, evicted caches for tenant={}", 
                id, TenantContextHolder.getTenantId());
    }

    private void validateDatasourceExists(Long id) {
        if (datasourceMapper.selectById(id) == null) {
            throw exception(DATASOURCE_NOT_EXISTS);
        }
    }

    /**
     * 计算最终用于测试连接的 SQL，确保旧数据也能获得默认语句
     */
    private String getEffectiveTestQuery(DatasourceDO datasource) {
        if ("geoserver".equalsIgnoreCase(datasource.getType())) {
            return null;
        }
        String query = StringUtils.defaultIfBlank(datasource.getTestQuery(), getDefaultTestQuery(datasource.getType()));
        if (StringUtils.isBlank(query)) {
            query = "SELECT 1";
        }
        return query;
    }
    
    private void validateDatasourceNameUnique(Long id, String name) {
        // 查询数据源
        DatasourceDO datasource = datasourceMapper.selectOne(DatasourceDO::getName, name);
        if (datasource == null) {
            return;
        }
        // 如果 id 为空，说明不用比较是否为相同 id
        if (id == null) {
            throw exception(DATASOURCE_NAME_DUPLICATE);
        }
        if (!datasource.getId().equals(id)) {
            throw exception(DATASOURCE_NAME_DUPLICATE);
        }
    }

    @Override
    @Cacheable(value = DATASOURCE_BY_ID, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId() + ':' + #id", unless = "#result == null")
    public DatasourceRespVO getDatasource(Long id) {
        log.debug("[getDatasource] Cache miss, loading datasource id={} from DB", id);
        DatasourceDO datasource = datasourceMapper.selectById(id);
        return DatasourceConvert.INSTANCE.convert(datasource);
    }

    @Override
    public PageResult<DatasourceRespVO> getDatasourcePage(DatasourcePageReqVO pageReqVO) {
        PageResult<DatasourceDO> pageResult = datasourceMapper.selectPage(pageReqVO);
        return DatasourceConvert.INSTANCE.convertPage(pageResult);
    }

    @Override
    @Cacheable(value = DATASOURCE_LIST, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId()", unless = "#result == null || #result.isEmpty()")
    public List<DatasourceRespVO> getDatasourceList() {
        log.debug("[getDatasourceList] Cache miss, loading datasource list from DB for tenant={}", TenantContextHolder.getTenantId());
        List<DatasourceDO> list = datasourceMapper.selectList();
        return DatasourceConvert.INSTANCE.convertList(list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = DATASOURCE_LIST, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId()")
    public DatasourceImportRespVO importDatasourceList(List<DatasourceImportExcelVO> importDatasources, boolean isUpdateSupport) {
        if (CollUtil.isEmpty(importDatasources)) {
            throw exception(DATASOURCE_IMPORT_LIST_IS_EMPTY);
        }

        DatasourceImportRespVO respVO = DatasourceImportRespVO.builder().createNames(new ArrayList<>())
                .updateNames(new ArrayList<>()).failureNames(new LinkedHashMap<>()).build();
        
        for (DatasourceImportExcelVO importDatasource : importDatasources) {
            try {
                // 判断是否存在
                DatasourceDO existDatasource = datasourceMapper.selectOne(DatasourceDO::getName, importDatasource.getName());
                
                if (existDatasource == null) {
                    // 不存在，创建
                    DatasourceDO datasource = DatasourceDO.builder()
                            .name(importDatasource.getName())
                            .type(importDatasource.getType())
                            .url(importDatasource.getUrl())
                            .username(importDatasource.getUsername())
                            .password(importDatasource.getPassword())
                            .config(importDatasource.getConfig())
                            .testQuery(importDatasource.getTestQuery())
                            .build();
                    
                    // 处理启用状态
                    if (StrUtil.equalsAnyIgnoreCase(importDatasource.getEnabled(), "true", "是", "启用", "1")) {
                        datasource.setEnabled(true);
                    } else {
                        datasource.setEnabled(false);
                    }
                    
                    if (StrUtil.isBlank(datasource.getTestQuery())) {
                        datasource.setTestQuery(getDefaultTestQuery(datasource.getType()));
                    }
                    
                    datasourceMapper.insert(datasource);
                    respVO.getCreateNames().add(importDatasource.getName());
                } else {
                    // 存在，判断是否更新
                    if (isUpdateSupport) {
                        DatasourceDO updateObj = DatasourceDO.builder()
                                .id(existDatasource.getId())
                                .name(importDatasource.getName())
                                .type(importDatasource.getType())
                                .url(importDatasource.getUrl())
                                .username(importDatasource.getUsername())
                                .password(importDatasource.getPassword())
                                .config(importDatasource.getConfig())
                                .testQuery(importDatasource.getTestQuery())
                                .build();
                        
                        // 处理启用状态
                        if (StrUtil.equalsAnyIgnoreCase(importDatasource.getEnabled(), "true", "是", "启用", "1")) {
                            updateObj.setEnabled(true);
                        } else if (StrUtil.equalsAnyIgnoreCase(importDatasource.getEnabled(), "false", "否", "禁用", "停用", "0")) {
                            updateObj.setEnabled(false);
                        }
                        
                        if (StrUtil.isBlank(updateObj.getTestQuery())) {
                            updateObj.setTestQuery(getDefaultTestQuery(updateObj.getType()));
                        }
                        
                        datasourceMapper.updateById(updateObj);
                        respVO.getUpdateNames().add(importDatasource.getName());
                    } else {
                        respVO.getFailureNames().put(importDatasource.getName(), "数据源已存在");
                    }
                }
            } catch (Exception e) {
                respVO.getFailureNames().put(importDatasource.getName(), e.getMessage());
            }
        }
        return respVO;
    }


    @Override
    public boolean testConnection(Long id) {
        log.debug("Testing connection for datasource id={}", id);
        DatasourceDO datasource = datasourceMapper.selectById(id);
        if (datasource == null) {
            throw exception(DATASOURCE_NOT_EXISTS);
        }
        log.debug("Datasource loaded: name={}, type={}, url={}", 
                datasource.getName(), datasource.getType(), datasource.getUrl());
        // GeoServer 数据源使用 HTTP 方式测试连接
        if ("geoserver".equalsIgnoreCase(datasource.getType())) {
            log.debug("Detected GeoServer type, calling testGeoServerConnection");
            return testGeoServerConnection(datasource);
        }
        log.debug("Processing non-GeoServer datasource, type: {}", datasource.getType());
        
        Connection conn = null;
        Statement stmt = null;
        String effectiveTestQuery = getEffectiveTestQuery(datasource);
        try {
            // 根据数据源类型加载对应的驱动
            loadDriverForDatasourceType(datasource.getType());
            
            // 尝试建立连接
            conn = DriverManager.getConnection(
                    datasource.getUrl(),
                    datasource.getUsername(),
                    datasource.getPassword()
            );
            
            // 执行测试查询
            stmt = conn.createStatement();
            stmt.execute(effectiveTestQuery);
            
            return true;
        } catch (Exception e) {
            log.error("测试数据源连接失败", e);
            throw exception(DATASOURCE_CONNECT_FAILED);
        } finally {
            // 关闭资源
            try {
                if (stmt != null) {
                    stmt.close();
                }
                if (conn != null) {
                    conn.close();
                }
            } catch (SQLException e) {
                log.error("关闭数据库连接资源失败", e);
            }
        }
    }

    /**
     * 使用 HTTP 请求测试 GeoServer 数据源连接
     */
    private boolean testGeoServerConnection(DatasourceDO datasource) {
        String rawUrl = StringUtils.trimToNull(datasource.getUrl());
        if (rawUrl == null) {
            log.error("GeoServer 数据源 URL 为空，datasource={}", datasource.getName());
            throw exception(DATASOURCE_CONNECT_FAILED);
        }

        List<String> probeUrls = buildGeoServerProbeUrls(rawUrl);
        log.info("测试 GeoServer 连接，datasource={}, url={}, 将尝试以下探测路径: {}", 
                datasource.getName(), rawUrl, probeUrls);
        
        IOException lastException = null;
        int attemptCount = 0;
        for (String probeUrl : probeUrls) {
            attemptCount++;
            try {
                log.info("尝试 GeoServer 探测 (attempt {}/{}): {}", attemptCount, probeUrls.size(), probeUrl);
                if (executeGeoServerProbe(probeUrl, datasource)) {
                    log.info("GeoServer 连接成功，url={}", probeUrl);
                    return true;
                }
            } catch (IOException ex) {
                lastException = ex;
                String errorDetails = ex.getMessage();
                if (ex.getCause() != null) {
                    errorDetails += " (原因: " + ex.getCause().getMessage() + ")";
                }
                log.warn("GeoServer 探测失败 (attempt {}/{}), url={}, 错误: {}", 
                        attemptCount, probeUrls.size(), probeUrl, errorDetails);
            }
        }

        // 构建详细的错误消息
        StringBuilder errorMsg = new StringBuilder("测试 GeoServer 数据源连接失败。");
        errorMsg.append("\n基础URL: ").append(rawUrl);
        errorMsg.append("\n已尝试 ").append(probeUrls.size()).append(" 个探测路径:");
        for (int i = 0; i < probeUrls.size(); i++) {
            errorMsg.append("\n  ").append(i + 1).append(". ").append(probeUrls.get(i));
        }
        
        if (lastException != null) {
            errorMsg.append("\n最后一次错误: ").append(lastException.getMessage());
            if (lastException.getCause() != null) {
                errorMsg.append(" (").append(lastException.getCause().getMessage()).append(")");
            }
            
            // 根据异常类型提供更具体的建议
            String exceptionType = lastException.getClass().getSimpleName();
            if (exceptionType.contains("UnknownHost")) {
                errorMsg.append("\n建议: 请检查服务器地址是否正确，确保网络连通");
            } else if (exceptionType.contains("ConnectException")) {
                errorMsg.append("\n建议: 无法连接到服务器，请确认 GeoServer 正在运行且端口号正确");
            } else if (exceptionType.contains("SocketTimeoutException")) {
                errorMsg.append("\n建议: 连接超时，请检查网络状况或增加超时时间");
            } else if (lastException.getMessage() != null && lastException.getMessage().contains("401")) {
                errorMsg.append("\n建议: 认证失败，请检查用户名和密码是否正确");
            } else if (lastException.getMessage() != null && lastException.getMessage().contains("403")) {
                errorMsg.append("\n建议: 权限不足，请确认账号有访问权限");
            } else if (lastException.getMessage() != null && lastException.getMessage().contains("404")) {
                errorMsg.append("\n建议: 路径不存在，请检查 GeoServer URL 是否正确");
            }
        } else {
            errorMsg.append("\n未能得到有效响应");
        }
        
        log.error(errorMsg.toString());
        if (lastException != null) {
            log.error("详细堆栈信息:", lastException);
        }
        
        throw exception(DATASOURCE_CONNECT_FAILED);
    }

    private boolean executeGeoServerProbe(String targetUrl, DatasourceDO datasource) throws IOException {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(targetUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000); // 增加超时时间到10秒
            connection.setReadTimeout(10000);
            
            // 添加User-Agent头，避免某些服务器拒绝请求
            connection.setRequestProperty("User-Agent", "WebGIS-DatasourceTest/1.0");

            // 基本认证
            boolean hasAuth = StringUtils.isNotBlank(datasource.getUsername());
            if (hasAuth) {
                String auth = datasource.getUsername() + ":" + StringUtils.defaultString(datasource.getPassword());
                String encoded = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
                connection.setRequestProperty("Authorization", "Basic " + encoded);
                log.debug("添加了基本认证，username={}", datasource.getUsername());
            } else {
                log.debug("未配置认证信息");
            }

            // 尝试连接并获取响应码
            int responseCode = connection.getResponseCode();
            String responseMessage = connection.getResponseMessage();
            log.info("GeoServer 探测响应，url={}, status={}, message={}", 
                    targetUrl, responseCode, responseMessage);
            
            // 成功状态码范围：200-399
            if (responseCode >= 200 && responseCode < 400) {
                log.info("GeoServer 探测成功");
                return true;
            }
            
            // 构建详细的错误信息
            String errorDetail = String.format("HTTP %d %s", responseCode, responseMessage);
            if (responseCode == 401) {
                errorDetail += " - 认证失败，请检查用户名和密码";
            } else if (responseCode == 403) {
                errorDetail += " - 权限不足，账号可能没有访问权限";
            } else if (responseCode == 404) {
                errorDetail += " - 路径不存在，请检查 GeoServer URL";
            } else if (responseCode == 500) {
                errorDetail += " - 服务器内部错误";
            } else if (responseCode == 502 || responseCode == 503) {
                errorDetail += " - 服务不可用";
            }
            
            throw new IOException(errorDetail);
        } catch (java.net.UnknownHostException e) {
            throw new IOException("无法解析主机名: " + e.getMessage() + "。请检查 URL 中的域名或 IP 地址是否正确", e);
        } catch (java.net.ConnectException e) {
            throw new IOException("连接被拒绝: " + e.getMessage() + "。请确认 GeoServer 正在运行且端口正确", e);
        } catch (java.net.SocketTimeoutException e) {
            throw new IOException("连接超时: " + e.getMessage() + "。请检查网络连接或增加超时时间", e);
        } catch (IOException e) {
            // 如果已经是我们格式化的IOException，直接抛出
            if (e.getMessage() != null && e.getMessage().startsWith("HTTP ")) {
                throw e;
            }
            // 否则包装一下
            throw new IOException("连接失败: " + e.getMessage(), e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private List<String> buildGeoServerProbeUrls(String baseUrl) {
        String normalizedBase = normalizeBaseUrl(baseUrl);
        if (normalizedBase.contains("?")) {
            return singletonList(normalizedBase);
        }

        LinkedHashSet<String> candidates = new LinkedHashSet<>();
        candidates.add(normalizedBase);

        String geoServerRoot = extractGeoServerRootBase(normalizedBase);
        if (geoServerRoot != null) {
            candidates.add(geoServerRoot);
        }

        List<String> snapshot = new ArrayList<>(candidates);
        for (String base : snapshot) {
            for (String path : GEO_SERVER_PROBE_PATHS) {
                candidates.add(joinUrl(base, path));
            }
        }
        return new ArrayList<>(candidates);
    }

    private String normalizeBaseUrl(String url) {
        String trimmed = StringUtils.trim(url);
        if (trimmed == null) {
            return "";
        }
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private String extractGeoServerRootBase(String normalizedBase) {
        try {
            URI uri = new URI(normalizedBase);
            String path = StringUtils.defaultString(uri.getPath(), "");
            String lowerPath = path.toLowerCase();
            int idx = lowerPath.indexOf("/geoserver");
            if (idx < 0) {
                return null;
            }
            String rootPath = path.substring(0, idx + "/geoserver".length());
            if (!rootPath.endsWith("/")) {
                rootPath = rootPath + "/";
            }
            URI rebuilt = new URI(uri.getScheme(), uri.getUserInfo(), uri.getHost(), uri.getPort(), rootPath, null, null);
            String rebuiltStr = rebuilt.toString();
            return rebuiltStr.endsWith("/") ? rebuiltStr.substring(0, rebuiltStr.length() - 1) : rebuiltStr;
        } catch (URISyntaxException e) {
            log.warn("无法解析 GeoServer URL={}, error={}", normalizedBase, e.getMessage());
            return null;
        }
    }

    private String joinUrl(String base, String path) {
        if (StringUtils.isBlank(path)) {
            return base;
        }
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        return base + normalizedPath;
    }
    
    /**
     * 根据数据源类型加载相应的驱动
     *
     * @param type 数据源类型
     * @throws ClassNotFoundException 如果找不到对应的驱动类
     */
    private void loadDriverForDatasourceType(String type) throws ClassNotFoundException {
        switch (type) {
            case "postgis":
            case "postgresql":
                Class.forName("org.postgresql.Driver");
                break;
            case "mysql":
                Class.forName("com.mysql.cj.jdbc.Driver");
                break;
            case "oracle":
                Class.forName("oracle.jdbc.driver.OracleDriver");
                break;
            case "sqlserver":
                Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
                break;
            case "geoserver":
                // GeoServer 使用 HTTP 方式进行连接测试，不需要加载 JDBC 驱动
                return;
            default:
                throw new ClassNotFoundException("不支持的数据源类型: " + type);
        }
    }
    
    /**
     * 获取不同数据源类型的默认测试查询语句
     *
     * @param type 数据源类型
     * @return 默认测试查询语句
     */
    private String getDefaultTestQuery(String type) {
        switch (type) {
            case "postgis":
                return "SELECT postgis_version()";
            case "postgresql":
            case "mysql":
            case "sqlserver":
                return "SELECT 1";
            case "oracle":
                return "SELECT 1 FROM DUAL";
            case "geoserver":
                // GeoServer 通过 HTTP 方式测试，无需 SQL
                return null;
            default:
                return "SELECT 1";
        }
    }
    
    @Override
    public long getDatasourceCount() {
        return datasourceMapper.selectCount();
    }
}
