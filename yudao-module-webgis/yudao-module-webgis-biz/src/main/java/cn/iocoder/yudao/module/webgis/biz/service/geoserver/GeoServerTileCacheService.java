package cn.iocoder.yudao.module.webgis.biz.service.geoserver;

import cn.iocoder.yudao.module.webgis.biz.framework.cache.WebGISCacheConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;

/**
 * Optional Redis-backed cache for GeoServer tile responses.
 */
@Service
@Slf4j
public class GeoServerTileCacheService {

    private final StringRedisTemplate redisTemplate;

    public GeoServerTileCacheService(ObjectProvider<StringRedisTemplate> redisTemplateProvider) {
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
    }

    public String buildKey(Long tenantId, Long datasourceId, String service, Map<String, String> params) {
        TreeMap<String, String> normalized = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        params.forEach((key, value) -> {
            if (key != null && value != null) {
                normalized.put(key.toUpperCase(), value);
            }
        });
        String canonical = service + "|" + normalized;
        String hash = sha256Hex(canonical);
        return WebGISCacheConstants.GEOSERVER_TILE + ":" + tenantId + ":" + datasourceId + ":"
                + service.toLowerCase() + ":" + hash;
    }

    public byte[] get(String key) {
        if (redisTemplate == null) {
            return null;
        }
        try {
            String value = redisTemplate.opsForValue().get(key);
            return value == null ? null : Base64.getDecoder().decode(value);
        } catch (Exception e) {
            log.debug("[GeoServerTileCache] read failed for key={}: {}", key, e.getMessage());
            return null;
        }
    }

    public void put(String key, byte[] body) {
        if (redisTemplate == null || body == null || body.length == 0) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(key, Base64.getEncoder().encodeToString(body),
                    Duration.ofSeconds(WebGISCacheConstants.GEOSERVER_TILE_CACHE_TTL_SECONDS));
        } catch (Exception e) {
            log.debug("[GeoServerTileCache] write failed for key={}: {}", key, e.getMessage());
        }
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            return Integer.toHexString(value.hashCode());
        }
    }
}
