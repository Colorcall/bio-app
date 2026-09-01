package cn.iocoder.yudao.module.webgis.biz.framework.web;

import cn.iocoder.yudao.module.webgis.biz.config.JacksonConfig;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Import;

/**
 * Minimal Spring Boot configuration for WebGIS JSON-focused tests.
 */
@SpringBootConfiguration
@Import(JacksonConfig.class)
public class WebgisJsonTestApplication {
}
