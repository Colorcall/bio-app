package cn.iocoder.yudao.module.bio.framework.cache;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Bio模块缓存配置
 * 为生物多样性数据提供Redis缓存支持
 */
@Configuration
@EnableCaching
public class BioCacheConfiguration {

    public static final String CACHE_ANIMALS_DETAIL = "bio:animals:detail";
    public static final String CACHE_PLANTS_DETAIL = "bio:plants:detail";
    public static final String CACHE_FUNGI_DETAIL = "bio:fungi:detail";
    public static final String CACHE_TAXONOMY_GENUS = "bio:taxonomy:genus";
    public static final String CACHE_TAXONOMY_FAMILY = "bio:taxonomy:family";
    public static final String CACHE_CLASSIFICATION = "bio:classification";
    public static final String CACHE_STATISTICS = "bio:statistics";
    public static final String CACHE_DASHBOARD = "bio:dashboard";

    @Bean("bioCacheManager")
    public CacheManager bioCacheManager(RedisConnectionFactory factory) {
        // 配置支持Java 8日期时间类型的ObjectMapper
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        objectMapper.activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
        );
        
        GenericJackson2JsonRedisSerializer serializer = new GenericJackson2JsonRedisSerializer(objectMapper);
        
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofHours(2))
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(serializer))
                .disableCachingNullValues();

        Map<String, RedisCacheConfiguration> cacheConfigs = new HashMap<>();
        
        // 分类数据 - 缓存24小时（很少变化）
        cacheConfigs.put(CACHE_TAXONOMY_GENUS, defaultConfig.entryTtl(Duration.ofHours(24)));
        cacheConfigs.put(CACHE_TAXONOMY_FAMILY, defaultConfig.entryTtl(Duration.ofHours(24)));
        cacheConfigs.put(CACHE_CLASSIFICATION, defaultConfig.entryTtl(Duration.ofHours(24)));
        
        // 物种详情 - 缓存2小时
        cacheConfigs.put(CACHE_ANIMALS_DETAIL, defaultConfig.entryTtl(Duration.ofHours(2)));
        cacheConfigs.put(CACHE_PLANTS_DETAIL, defaultConfig.entryTtl(Duration.ofHours(2)));
        cacheConfigs.put(CACHE_FUNGI_DETAIL, defaultConfig.entryTtl(Duration.ofHours(2)));
        
        // 统计数据 - 缓存30分钟
        cacheConfigs.put(CACHE_STATISTICS, defaultConfig.entryTtl(Duration.ofMinutes(30)));

        // 仪表盘统计数据 - 缓存 5 分钟（高频访问，数据变化较快）
        cacheConfigs.put(CACHE_DASHBOARD, defaultConfig.entryTtl(Duration.ofMinutes(5)));

        return RedisCacheManager.builder(factory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(cacheConfigs)
                .transactionAware()
                .build();
    }
}
