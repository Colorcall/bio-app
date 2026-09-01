package cn.iocoder.yudao.module.bio.framework.security.config;

import cn.iocoder.yudao.framework.security.config.AuthorizeRequestsCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

/**
 * Bio 模块的安全配置
 */
@Configuration("bioBizSecurityConfiguration")
public class SecurityConfiguration {

    @Bean("bioBizAuthorizeRequestsCustomizer")
    public AuthorizeRequestsCustomizer authorizeRequestsCustomizer() {
        return new AuthorizeRequestsCustomizer() {

            @Override
            public void customize(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry registry) {
                // 放行 API 接口的访问
                // 注意：生物模块的接口前缀为/admin-api/bio/
                registry.requestMatchers("/admin-api/bio/**").permitAll();
            }

        };
    }

}
