package cn.iocoder.yudao.module.bio.framework.tenant.config;

import cn.iocoder.yudao.framework.tenant.config.TenantProperties;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * 生物多样性模块 租户配置
 */
@AutoConfiguration
@EnableConfigurationProperties(TenantProperties.class)
public class BioBizTenantConfig {

    /**
     * 初始化生物多样性模块的多租户配置
     * 
     * 默认情况下，所有表都开启多租户的功能，所以生物模块的表已经自动支持租户隔离
     * 我们只需要碰到希望忽略租户隔离的表时，才需要添加配置
     */
    public BioBizTenantConfig(TenantProperties tenantProperties) {
        // 我们不需要添加需要租户隔离的表，因为默认所有表都开启多租户功能
        // 但是需要确保生物模块的表已经添加了tenant_id字段
        
        // 如果有需要忽略租户隔离的表，可以添加到ignoreTables集合中
        // 例如：一些公共的分类或字典表，可能不需要租户隔离
        // tenantProperties.getIgnoreTables().add("bio_dictionary");
        
        // 添加需要忽略租户隔离的URL，主要是模板下载相关的接口
        tenantProperties.getIgnoreUrls().add("/admin-api/bio/species/animals/get-import-template");
        tenantProperties.getIgnoreUrls().add("/admin-api/bio/species/plants/get-import-template");
        // 通配符匹配所有模板下载接口
        tenantProperties.getIgnoreUrls().add("/admin-api/**/get-import-template");
    }

}
