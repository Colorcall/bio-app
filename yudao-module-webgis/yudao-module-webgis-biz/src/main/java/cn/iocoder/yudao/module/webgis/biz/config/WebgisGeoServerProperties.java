package cn.iocoder.yudao.module.webgis.biz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * WebGIS GeoServer 配置属性
 *
 * 绑定 application-module-webgis.yaml 中的 webgis.geoserver 配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "webgis.geoserver")
public class WebgisGeoServerProperties {

    /**
     * GeoServer 基础地址，例如：http://localhost:8080/geoserver
     */
    private String baseUrl;

    /**
     * 默认用户名，可被数据源级配置覆盖
     */
    private String username;

    /**
     * 默认密码，可被数据源级配置覆盖
     */
    private String password;

    /**
     * Importer 专用管理用户名。为空时沿用当前 GeoServer 数据源账号。
     * 建议仅通过环境变量注入，不要写入数据库或源码。
     */
    private String importerUsername;

    /**
     * Importer 专用管理密码。为空时沿用当前 GeoServer 数据源密码。
     */
    private String importerPassword;

    /**
     * 连接超时时间（毫秒）
     */
    private Integer connectTimeoutMs = 5000;

    /**
     * 读取超时时间（毫秒）
     */
    private Integer readTimeoutMs = 15000;

    /**
     * Require opaque, short-lived tickets for browser WMS/legend image requests.
     */
    private boolean tileTicketEnabled = true;

    /**
     * Lifetime for an image ticket. Keep this aligned with no-store response headers.
     */
    private long tileTicketTtlSeconds = 300;
}
