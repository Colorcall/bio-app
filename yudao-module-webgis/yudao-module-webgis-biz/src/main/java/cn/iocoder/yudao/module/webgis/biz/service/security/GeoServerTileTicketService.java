package cn.iocoder.yudao.module.webgis.biz.service.security;

import cn.iocoder.yudao.module.webgis.biz.config.WebgisGeoServerProperties;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * Issues short-lived opaque tickets for image-based GeoServer requests.
 *
 * <p>Browser image elements cannot attach the normal API authorization header.
 * The ticket is issued only after a regular authenticated permission check and
 * is bound to one tenant plus a layer or datasource. It is deliberately not a
 * general-purpose access token.</p>
 */
@Service
public class GeoServerTileTicketService {

    private static final String REDIS_KEY_PREFIX = "webgis:geoserver:tile-ticket:";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;
    private final WebgisGeoServerProperties properties;

    public GeoServerTileTicketService(ObjectProvider<StringRedisTemplate> redisTemplateProvider,
                                      WebgisGeoServerProperties properties) {
        this.redisTemplateProvider = redisTemplateProvider;
        this.properties = properties;
    }

    public String issue(Long tenantId, Long userId, Long layerId, Long datasourceId) {
        if (!properties.isTileTicketEnabled()) {
            throw new IllegalStateException("GeoServer tile tickets are disabled");
        }
        if (tenantId == null || userId == null || (layerId == null && datasourceId == null)) {
            throw new IllegalArgumentException("A tenant, user, and layer or datasource are required");
        }

        String ticket = newTicket();
        String value = tenantId + ":" + userId + ":" + nullToZero(layerId) + ":" + nullToZero(datasourceId);
        redis().opsForValue().set(REDIS_KEY_PREFIX + ticket, value,
                properties.getTileTicketTtlSeconds(), TimeUnit.SECONDS);
        return ticket;
    }

    public TileTicket require(String ticket) {
        if (!properties.isTileTicketEnabled()) {
            throw new AccessDeniedException("GeoServer tile ticket protection is disabled");
        }
        if (StringUtils.isBlank(ticket)) {
            throw new AccessDeniedException("GeoServer tile ticket is required");
        }
        String value = redis().opsForValue().get(REDIS_KEY_PREFIX + ticket);
        if (StringUtils.isBlank(value)) {
            throw new AccessDeniedException("GeoServer tile ticket is invalid or expired");
        }

        String[] parts = value.split(":", -1);
        if (parts.length != 4) {
            throw new AccessDeniedException("GeoServer tile ticket is malformed");
        }
        try {
            return new TileTicket(Long.parseLong(parts[0]), Long.parseLong(parts[1]),
                    zeroToNull(parts[2]), zeroToNull(parts[3]));
        } catch (NumberFormatException ex) {
            throw new AccessDeniedException("GeoServer tile ticket is malformed");
        }
    }

    public void validateResource(TileTicket ticket, Long layerId, Long datasourceId) {
        if (ticket.getLayerId() != null && !ticket.getLayerId().equals(layerId)) {
            throw new AccessDeniedException("GeoServer tile ticket does not grant this layer");
        }
        if (ticket.getDatasourceId() != null && !ticket.getDatasourceId().equals(datasourceId)) {
            throw new AccessDeniedException("GeoServer tile ticket does not grant this datasource");
        }
    }

    private StringRedisTemplate redis() {
        StringRedisTemplate redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            throw new IllegalStateException("Redis is required for GeoServer tile tickets");
        }
        return redis;
    }

    private static String newTicket() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static long nullToZero(Long value) {
        return value == null ? 0L : value;
    }

    private static Long zeroToNull(String value) {
        long parsed = Long.parseLong(value);
        return parsed == 0L ? null : parsed;
    }

    @Getter
    @AllArgsConstructor
    public static class TileTicket {
        private final Long tenantId;
        private final Long userId;
        private final Long layerId;
        private final Long datasourceId;
    }
}
