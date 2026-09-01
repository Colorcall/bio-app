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
     * 连接超时时间（毫秒）
     */
    private Integer connectTimeoutMs = 5000;

    /**
     * 读取超时时间（毫秒）
     */
    private Integer readTimeoutMs = 15000;
}
