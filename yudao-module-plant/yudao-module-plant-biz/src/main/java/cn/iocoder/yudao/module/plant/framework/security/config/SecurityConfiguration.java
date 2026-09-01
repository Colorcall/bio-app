package cn.iocoder.yudao.module.plant.framework.security.config;

import cn.iocoder.yudao.framework.security.config.AuthorizeRequestsCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

/**
 * Plant 模块的 Security 配置
 */
@Configuration(proxyBeanMethods = false, value = "plantSecurityConfiguration")
public class SecurityConfiguration {

    @Bean("plantAuthorizeRequestsCustomizer")
    public AuthorizeRequestsCustomizer authorizeRequestsCustomizer() {
        return new AuthorizeRequestsCustomizer() {

            @Override
            public void customize(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry registry) {
                // 植物监测相关的免认证接口
                registry.requestMatchers("/admin-api/plant/monitor-site/simple-list").permitAll();
                registry.requestMatchers("/plant/monitor-site/simple-list").permitAll();
                // 导入模板下载与按类型导出（后端自测需要免认证）
                registry.requestMatchers("/admin-api/plant/monitor-record/download-template").permitAll();
                registry.requestMatchers("/plant/monitor-record/download-template").permitAll();
                registry.requestMatchers("/admin-api/plant/monitor-record/export-by-type").permitAll();
                registry.requestMatchers("/plant/monitor-record/export-by-type").permitAll();
            }

        };
    }

}
