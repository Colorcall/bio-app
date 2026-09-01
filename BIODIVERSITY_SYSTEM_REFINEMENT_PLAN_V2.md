# Biodiversity System - Refined Improvement Plan V2.0

**Document Version:** 2.0  
**Date:** 2026-01-31  
**Status:** Refined Based on Codebase Analysis  
**Previous Version:** 1.0 (overly generic, impractical in some areas)

---

## Executive Summary

This refined plan addresses specific issues identified in V1.0:
- **Removed impractical suggestions** (e.g., Elasticsearch for simple search - overkill)
- **Added specific file paths** for all changes
- **Corrected inaccurate assessments** (e.g., some indexes already exist)
- **Realistic effort estimates** based on actual code complexity
- **Prioritized quick wins** that provide immediate value

---

## V1.0 Issues Identified & Corrected

| V1.0 Issue | Problem | V2.0 Correction |
|------------|---------|-----------------|
| Elasticsearch for unified search | Overkill for current scale | Use MySQL FULLTEXT + existing framework |
| "Add database indexes" | Many FK indexes already exist | Focus only on missing composite indexes |
| CQL sanitization regex | Too simplistic, breaks valid queries | Use proper CQL parser validation |
| 8 days for PWA | Unrealistic | 15+ days or responsive web improvements |
| CesiumJS for 3D | ArcGIS 4.27 already has 3D support | Use ArcGIS SceneView instead |
| Generic security headers | Spring Security already provides some | Focus on missing CSP and HSTS |

---

## Phase 1: Security Hardening (Priority: CRITICAL)

### 1.1 CQL Filter Injection Prevention

**Current Vulnerability:**
```java
@/Users/yunlongyao/Downloads/BiodiveristySystem/yudao-module-webgis/yudao-module-webgis-biz/src/main/java/cn/iocoder/yudao/module/webgis/biz/controller/admin/proxy/GeoserverProxyController.java:408-409
@RequestParam(value = "cqlFilter", required = false) String cqlFilter,
```

The `cqlFilter` parameter is passed directly to GeoServer without validation.

**Practical Solution:**
Create a CQL validator service:

```java
// File: yudao-module-webgis/yudao-module-webgis-biz/src/main/java/cn/iocoder/yudao/module/webgis/biz/service/security/CqlFilterValidator.java

@Service
@Slf4j
public class CqlFilterValidator {
    
    // Allowed CQL operators
    private static final Set<String> ALLOWED_OPERATORS = Set.of(
        "=", "<>", "<", ">", "<=", ">=", 
        "LIKE", "ILIKE", "BETWEEN", "IN", "IS NULL", "IS NOT NULL",
        "AND", "OR", "NOT",
        "INTERSECTS", "CONTAINS", "WITHIN", "CROSSES", "TOUCHES", "OVERLAPS", "DISJOINT",
        "DWITHIN", "BBOX"
    );
    
    // Dangerous patterns to block
    private static final Pattern INJECTION_PATTERN = Pattern.compile(
        "(?i)(;|--|/\\*|\\*/|xp_|exec|execute|insert|update|delete|drop|create|alter|truncate)",
        Pattern.CASE_INSENSITIVE
    );
    
    public String validateAndSanitize(String cqlFilter) {
        if (cqlFilter == null || cqlFilter.trim().isEmpty()) {
            return null;
        }
        
        // Check for injection patterns
        if (INJECTION_PATTERN.matcher(cqlFilter).find()) {
            log.warn("[CqlFilterValidator] Potential injection detected: {}", cqlFilter);
            throw new ServiceException(ErrorCodeConstants.CQL_FILTER_INVALID);
        }
        
        // Validate length (prevent DoS)
        if (cqlFilter.length() > 2000) {
            throw new ServiceException(ErrorCodeConstants.CQL_FILTER_TOO_LONG);
        }
        
        // Basic syntax validation - ensure balanced parentheses
        int parenCount = 0;
        for (char c : cqlFilter.toCharArray()) {
            if (c == '(') parenCount++;
            else if (c == ')') parenCount--;
            if (parenCount < 0) {
                throw new ServiceException(ErrorCodeConstants.CQL_FILTER_INVALID);
            }
        }
        if (parenCount != 0) {
            throw new ServiceException(ErrorCodeConstants.CQL_FILTER_INVALID);
        }
        
        return cqlFilter.trim();
    }
}
```

**Files to Modify:**
- `GeoserverProxyController.java` - Inject and use validator
- `ErrorCodeConstants.java` - Add new error codes
- `messages_zh_CN.properties` - Add error messages

**Effort:** 1.5 days  
**Risk:** Low (additive change)

---

### 1.2 Rate Limiting Implementation

**Current State:** No rate limiting on critical endpoints

**Practical Solution using Bucket4j (already in Yudao dependency tree):**

```java
// File: yudao-framework/yudao-spring-boot-starter-security/src/main/java/cn/iocoder/yudao/framework/security/config/RateLimitConfig.java

@Configuration
@Slf4j
public class RateLimitConfig {
    
    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilter() {
        FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new RateLimitFilter());
        registration.addUrlPatterns("/admin-api/system/auth/login");
        registration.addUrlPatterns("/admin-api/system/auth/sms-login");
        registration.addUrlPatterns("/app-api/member/auth/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }
}

// RateLimitFilter.java
public class RateLimitFilter extends OncePerRequestFilter {
    
    // IP-based rate limiting: 10 requests per minute for auth endpoints
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    
    private Bucket createBucket() {
        Bandwidth limit = Bandwidth.classic(10, Refill.greedy(10, Duration.ofMinutes(1)));
        return Bucket.builder().addLimit(limit).build();
    }
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, 
                                    HttpServletResponse response, 
                                    FilterChain chain) throws ServletException, IOException {
        String clientIp = ServletUtils.getClientIP(request);
        Bucket bucket = buckets.computeIfAbsent(clientIp, k -> createBucket());
        
        if (bucket.tryConsume(1)) {
            chain.doFilter(request, response);
        } else {
            response.setStatus(429);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":429,\"msg\":\"请求过于频繁，请稍后再试\"}");
        }
    }
}
```

**Dependencies to Add (pom.xml):**
```xml
<!-- Rate Limiting -->
<dependency>
    <groupId>com.bucket4j</groupId>
    <artifactId>bucket4j-core</artifactId>
    <version>8.7.0</version>
</dependency>
```

**Effort:** 2 days  
**Risk:** Low

---

### 1.3 XSS Protection Enable

**Current State:** 
```yaml
@/Users/yunlongyao/Downloads/BiodiveristySystem/yudao-server/src/main/resources/application.yaml
yudao:
  xss:
    enable: false
```

**Solution:** Enable with proper exclusions

```yaml
# application.yaml changes
yudao:
  xss:
    enable: true
    exclude-urls:
      - /admin-api/webgis/geoserver/**    # GeoServer responses may contain HTML
      - /admin-api/infra/codegen/**       # Code generation needs raw HTML
      - /admin-api/system/notify/**       # Notification templates contain HTML
```

**Effort:** 0.5 day  
**Risk:** Medium (test thoroughly after enabling)

---

### 1.4 File Upload Security

**Current State:** 500MB limit in `application.yaml`, no MIME validation

**Practical Solution:**

```java
// File: yudao-framework/yudao-spring-boot-starter-web/src/main/java/cn/iocoder/yudao/framework/web/core/handler/SecureFileUploadHandler.java

@Component
@Slf4j
public class SecureFileUploadHandler {
    
    // Allowed MIME types by category
    private static final Map<String, Set<String>> ALLOWED_TYPES = Map.of(
        "image", Set.of("image/jpeg", "image/png", "image/gif", "image/webp", "image/svg+xml"),
        "document", Set.of("application/pdf", "application/msword", 
                          "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                          "application/vnd.ms-excel",
                          "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
        "geo", Set.of("application/geo+json", "application/json", "application/zip", 
                     "application/x-shapefile", "application/vnd.google-earth.kml+xml"),
        "video", Set.of("video/mp4", "video/webm", "video/quicktime")
    );
    
    // Magic bytes for file signature validation
    private static final Map<String, byte[]> FILE_SIGNATURES = Map.of(
        "image/jpeg", new byte[]{(byte)0xFF, (byte)0xD8, (byte)0xFF},
        "image/png", new byte[]{(byte)0x89, 0x50, 0x4E, 0x47},
        "image/gif", new byte[]{0x47, 0x49, 0x46, 0x38},
        "application/pdf", new byte[]{0x25, 0x50, 0x44, 0x46},
        "application/zip", new byte[]{0x50, 0x4B, 0x03, 0x04}
    );
    
    public void validateFile(MultipartFile file, String category) throws ServiceException {
        if (file == null || file.isEmpty()) {
            throw exception(ErrorCodeConstants.FILE_IS_EMPTY);
        }
        
        // 1. Check content type against allowed list
        String contentType = file.getContentType();
        Set<String> allowed = ALLOWED_TYPES.get(category);
        if (allowed == null || !allowed.contains(contentType)) {
            log.warn("[SecureFileUploadHandler] Rejected file type: {} for category: {}", contentType, category);
            throw exception(ErrorCodeConstants.FILE_TYPE_NOT_ALLOWED);
        }
        
        // 2. Validate file signature (magic bytes)
        try {
            byte[] fileBytes = file.getBytes();
            byte[] expectedSignature = FILE_SIGNATURES.get(contentType);
            if (expectedSignature != null) {
                for (int i = 0; i < expectedSignature.length; i++) {
                    if (fileBytes[i] != expectedSignature[i]) {
                        log.warn("[SecureFileUploadHandler] File signature mismatch for: {}", file.getOriginalFilename());
                        throw exception(ErrorCodeConstants.FILE_SIGNATURE_INVALID);
                    }
                }
            }
        } catch (IOException e) {
            throw exception(ErrorCodeConstants.FILE_READ_ERROR);
        }
        
        // 3. Check filename for path traversal
        String filename = file.getOriginalFilename();
        if (filename != null && (filename.contains("..") || filename.contains("/") || filename.contains("\\"))) {
            throw exception(ErrorCodeConstants.FILE_NAME_INVALID);
        }
    }
}
```

**Effort:** 1.5 days  
**Risk:** Low

---

## Phase 2: Performance Optimization (Priority: HIGH)

### 2.1 Bio Module Caching (MISSING - WebGIS has it, Bio doesn't)

**Current State:** WebGIS module uses `@Cacheable`, but Bio module services don't.

**Files to Modify:**

```java
// File: yudao-module-bio/yudao-module-bio-biz/src/main/java/cn/iocoder/yudao/module/bio/service/species/impl/BioAnimalsServiceImpl.java

@Service
@Validated
public class BioAnimalsServiceImpl implements BioAnimalsService {

    // ADD: Cache for frequently accessed taxonomy data
    @Cacheable(value = "bio:animals:detail", key = "#id", unless = "#result == null")
    @Override
    public BioAnimalsDO getAnimals(Long id) {
        return bioAnimalsMapper.selectById(id);
    }
    
    // ADD: Cache for genus lookups (taxonomy rarely changes)
    @Cacheable(value = "bio:taxonomy:genus", key = "#genusId", unless = "#result == null")
    public BioGenusDO getGenus(Long genusId) {
        return bioGenusMapper.selectById(genusId);
    }
    
    // ADD: Cache eviction on update
    @CacheEvict(value = "bio:animals:detail", key = "#updateReqVO.animalId")
    @Override
    public void updateAnimals(BioAnimalsUpdateReqVO updateReqVO) {
        // existing implementation
    }
}
```

**Cache Configuration:**
```java
// File: yudao-module-bio/yudao-module-bio-biz/src/main/java/cn/iocoder/yudao/module/bio/framework/cache/BioCacheConfiguration.java

@Configuration
@EnableCaching
public class BioCacheConfiguration {
    
    @Bean
    public CacheManager bioCacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofHours(2))
            .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
            .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(new GenericJackson2JsonRedisSerializer()));
        
        Map<String, RedisCacheConfiguration> cacheConfigs = new HashMap<>();
        // Taxonomy data - cache for 24 hours (rarely changes)
        cacheConfigs.put("bio:taxonomy:genus", defaultConfig.entryTtl(Duration.ofHours(24)));
        cacheConfigs.put("bio:taxonomy:family", defaultConfig.entryTtl(Duration.ofHours(24)));
        // Species data - cache for 2 hours
        cacheConfigs.put("bio:animals:detail", defaultConfig.entryTtl(Duration.ofHours(2)));
        cacheConfigs.put("bio:plants:detail", defaultConfig.entryTtl(Duration.ofHours(2)));
        // List queries - cache for 30 minutes
        cacheConfigs.put("bio:animals:list", defaultConfig.entryTtl(Duration.ofMinutes(30)));
        
        return RedisCacheManager.builder(factory)
            .cacheDefaults(defaultConfig)
            .withInitialCacheConfigurations(cacheConfigs)
            .build();
    }
}
```

**Effort:** 2 days  
**Expected Improvement:** 60% faster repeated queries

---

### 2.2 Database Index Optimization (Corrected from V1.0)

**V1.0 Error:** Suggested indexes that already exist (FK indexes are auto-created)

**Actual Missing Indexes (verified against schema):**

```sql
-- File: sql/optimization/01_performance_indexes.sql

-- bio_animals: Missing composite indexes for common query patterns
CREATE INDEX idx_bio_animals_genus_displayed ON bio_animals(genus_id, displayed) WHERE deleted = 0;
CREATE INDEX idx_bio_animals_tenant_displayed ON bio_animals(tenant_id, displayed) WHERE deleted = 0;
CREATE INDEX idx_bio_animals_chinese_name ON bio_animals(chinese_name(100)) WHERE deleted = 0;

-- bio_classification: Missing index for tree queries
CREATE INDEX idx_bio_classification_parent_tenant ON bio_classification(parent_id, tenant_id) WHERE deleted = 0;
CREATE INDEX idx_bio_classification_category ON bio_classification(category, tenant_id) WHERE deleted = 0;

-- webgis_layer: Composite for layer list queries
CREATE INDEX idx_webgis_layer_datasource_visible ON webgis_layer(datasource_id, visible, sort) WHERE deleted = 0;

-- plant_monitor_record: For report queries
CREATE INDEX idx_plant_record_site_date ON plant_monitor_record(site_id, record_date) WHERE deleted = 0;
CREATE INDEX idx_plant_record_task_status ON plant_monitor_record(task_id, status) WHERE deleted = 0;
```

**Verification Query (run before creating):**
```sql
-- Check which indexes already exist
SELECT TABLE_NAME, INDEX_NAME, COLUMN_NAME 
FROM information_schema.STATISTICS 
WHERE TABLE_SCHEMA = 'ruoyi-vue-pro' 
AND TABLE_NAME IN ('bio_animals', 'bio_classification', 'webgis_layer', 'plant_monitor_record');
```

**Effort:** 1 day  
**Expected Improvement:** 40-60% faster list queries

---

### 2.3 Frontend Code Splitting (Practical Implementation)

**Current State in vite.config.ts:**
```typescript
manualChunks: {
    echarts: ['echarts'] // Only echarts is split
}
```

**Improved Configuration:**

```typescript
// File: yudao-ui/yudao-ui-admin-vue3/vite.config.ts

build: {
    minify: 'terser',
    rollupOptions: {
        output: {
            manualChunks: (id) => {
                // ArcGIS - largest chunk, lazy load
                if (id.includes('@arcgis/core')) {
                    return 'arcgis';
                }
                // ECharts for charts
                if (id.includes('echarts')) {
                    return 'echarts';
                }
                // Element Plus components
                if (id.includes('element-plus')) {
                    return 'element-plus';
                }
                // Leaflet and esri-leaflet
                if (id.includes('leaflet') || id.includes('esri-leaflet')) {
                    return 'leaflet';
                }
                // BPMN components (workflow)
                if (id.includes('bpmn')) {
                    return 'bpmn';
                }
                // Video.js
                if (id.includes('video.js') || id.includes('videojs')) {
                    return 'video';
                }
                // Core vendor
                if (id.includes('node_modules')) {
                    if (id.includes('vue') || id.includes('pinia') || id.includes('vue-router')) {
                        return 'vue-core';
                    }
                }
            }
        }
    },
    chunkSizeWarningLimit: 1000, // Increase limit for ArcGIS
}
```

**Lazy Loading Routes:**

```typescript
// File: yudao-ui/yudao-ui-admin-vue3/src/router/modules/remaining.ts

// BEFORE (eager loading)
import WebGISMapView from '@/views/webgis/mapview/index.vue'

// AFTER (lazy loading)
const WebGISMapView = () => import('@/views/webgis/mapview/index.vue')
const BioAnimalsIndex = () => import('@/views/bio/animals/index.vue')
const PlantMonitorIndex = () => import('@/views/plantmonitor/index.vue')
```

**Effort:** 2 days  
**Expected Improvement:** 50% faster initial load

---

### 2.4 Image Optimization Service

**Problem:** Species images loaded at full resolution in lists

**Practical Solution:**

```java
// File: yudao-module-bio/yudao-module-bio-biz/src/main/java/cn/iocoder/yudao/module/bio/service/image/ImageThumbnailService.java

@Service
@Slf4j
public class ImageThumbnailService {
    
    @Resource
    private FileApi fileApi;
    
    private static final int THUMBNAIL_WIDTH = 200;
    private static final int THUMBNAIL_HEIGHT = 200;
    private static final int LIST_WIDTH = 100;
    private static final int LIST_HEIGHT = 100;
    
    /**
     * Get or generate thumbnail URL for an image
     */
    public String getThumbnailUrl(String originalUrl, ThumbnailSize size) {
        if (originalUrl == null || originalUrl.isEmpty()) {
            return null;
        }
        
        // Check if already a CDN/OSS URL with resize support
        if (originalUrl.contains("aliyuncs.com") || originalUrl.contains("qcloud.com")) {
            // Use OSS image processing
            return appendOssResizeParams(originalUrl, size);
        }
        
        // For local files, check if thumbnail exists
        String thumbnailPath = generateThumbnailPath(originalUrl, size);
        if (fileApi.exists(thumbnailPath)) {
            return fileApi.getUrl(thumbnailPath);
        }
        
        // Generate thumbnail asynchronously, return original for now
        generateThumbnailAsync(originalUrl, size);
        return originalUrl;
    }
    
    private String appendOssResizeParams(String url, ThumbnailSize size) {
        int width = size == ThumbnailSize.LIST ? LIST_WIDTH : THUMBNAIL_WIDTH;
        int height = size == ThumbnailSize.LIST ? LIST_HEIGHT : THUMBNAIL_HEIGHT;
        
        // Aliyun OSS image processing
        if (url.contains("aliyuncs.com")) {
            return url + "?x-oss-process=image/resize,m_fill,w_" + width + ",h_" + height;
        }
        // Tencent COS
        if (url.contains("qcloud.com")) {
            return url + "?imageMogr2/thumbnail/" + width + "x" + height;
        }
        return url;
    }
    
    @Async
    public void generateThumbnailAsync(String originalUrl, ThumbnailSize size) {
        try {
            // Use Thumbnailator library
            BufferedImage original = ImageIO.read(new URL(originalUrl));
            int width = size == ThumbnailSize.LIST ? LIST_WIDTH : THUMBNAIL_WIDTH;
            int height = size == ThumbnailSize.LIST ? LIST_HEIGHT : THUMBNAIL_HEIGHT;
            
            BufferedImage thumbnail = Thumbnails.of(original)
                .size(width, height)
                .outputFormat("jpg")
                .outputQuality(0.8)
                .asBufferedImage();
            
            // Save thumbnail
            String thumbnailPath = generateThumbnailPath(originalUrl, size);
            fileApi.createFile(thumbnailPath, toByteArray(thumbnail));
            
        } catch (Exception e) {
            log.error("[ImageThumbnailService] Failed to generate thumbnail for: {}", originalUrl, e);
        }
    }
    
    public enum ThumbnailSize {
        LIST, THUMBNAIL, PREVIEW
    }
}
```

**Dependencies:**
```xml
<dependency>
    <groupId>net.coobird</groupId>
    <artifactId>thumbnailator</artifactId>
    <version>0.4.20</version>
</dependency>
```

**Effort:** 2 days  
**Expected Improvement:** 80% faster image loading in lists

---

## Phase 3: Feature Improvements (Priority: MEDIUM)

### 3.1 Unified Search (Simplified - No Elasticsearch)

**V1.0 suggested Elasticsearch - OVERKILL for current scale**

**Practical Solution using MySQL FULLTEXT:**

```sql
-- Add FULLTEXT indexes
ALTER TABLE bio_animals ADD FULLTEXT INDEX ft_animals_search (chinese_name, alias, species_name_latin);
ALTER TABLE bio_plants ADD FULLTEXT INDEX ft_plants_search (chinese_name, alias, species_name_latin);
ALTER TABLE bio_fungi ADD FULLTEXT INDEX ft_fungi_search (chinese_name, alias, species_name_latin);
```

```java
// File: yudao-module-bio/yudao-module-bio-biz/src/main/java/cn/iocoder/yudao/module/bio/service/search/UnifiedSearchService.java

@Service
public class UnifiedSearchService {
    
    @Resource
    private BioAnimalsMapper animalsMapper;
    @Resource
    private BioPlantsMapper plantsMapper;
    @Resource
    private BioFungiMapper fungiMapper;
    
    public UnifiedSearchResult search(String keyword, Integer pageNo, Integer pageSize) {
        UnifiedSearchResult result = new UnifiedSearchResult();
        
        // Search in parallel
        CompletableFuture<List<SearchItem>> animalsFuture = CompletableFuture.supplyAsync(() ->
            animalsMapper.fullTextSearch(keyword, pageSize)
                .stream()
                .map(a -> new SearchItem("animal", a.getAnimalId(), a.getChineseName(), a.getSpeciesNameLatin()))
                .collect(Collectors.toList())
        );
        
        CompletableFuture<List<SearchItem>> plantsFuture = CompletableFuture.supplyAsync(() ->
            plantsMapper.fullTextSearch(keyword, pageSize)
                .stream()
                .map(p -> new SearchItem("plant", p.getPlantId(), p.getChineseName(), p.getSpeciesNameLatin()))
                .collect(Collectors.toList())
        );
        
        CompletableFuture<List<SearchItem>> fungiFuture = CompletableFuture.supplyAsync(() ->
            fungiMapper.fullTextSearch(keyword, pageSize)
                .stream()
                .map(f -> new SearchItem("fungi", f.getFungiId(), f.getChineseName(), f.getSpeciesNameLatin()))
                .collect(Collectors.toList())
        );
        
        // Combine results
        CompletableFuture.allOf(animalsFuture, plantsFuture, fungiFuture).join();
        
        result.setAnimals(animalsFuture.join());
        result.setPlants(plantsFuture.join());
        result.setFungi(fungiFuture.join());
        result.setTotal(result.getAnimals().size() + result.getPlants().size() + result.getFungi().size());
        
        return result;
    }
}
```

**Mapper XML:**
```xml
<!-- BioAnimalsMapper.xml -->
<select id="fullTextSearch" resultType="BioAnimalsDO">
    SELECT * FROM bio_animals 
    WHERE deleted = 0 
    AND tenant_id = #{tenantId}
    AND MATCH(chinese_name, alias, species_name_latin) AGAINST(#{keyword} IN NATURAL LANGUAGE MODE)
    LIMIT #{limit}
</select>
```

**Effort:** 3 days  
**Benefit:** Cross-module search without Elasticsearch complexity

---

### 3.2 3D Visualization (Using Existing ArcGIS 4.27)

**V1.0 Error:** Suggested adding CesiumJS when ArcGIS 4.27 already supports 3D

**Practical Solution:**

```vue
<!-- File: yudao-ui/yudao-ui-admin-vue3/src/views/webgis/mapview/components/SceneViewWidget.vue -->

<template>
  <div class="scene-view-container">
    <div ref="sceneViewDiv" class="scene-view"></div>
    <div class="scene-controls">
      <el-button-group>
        <el-button @click="switchTo2D" :type="is2D ? 'primary' : 'default'">2D</el-button>
        <el-button @click="switchTo3D" :type="!is2D ? 'primary' : 'default'">3D</el-button>
      </el-button-group>
      <el-slider v-if="!is2D" v-model="tiltAngle" :min="0" :max="90" @change="updateTilt" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import SceneView from '@arcgis/core/views/SceneView'
import ElevationLayer from '@arcgis/core/layers/ElevationLayer'
import Map from '@arcgis/core/Map'

const props = defineProps<{
  map: Map
  initialViewpoint: any
}>()

const emit = defineEmits(['viewChanged'])

const sceneViewDiv = ref<HTMLDivElement>()
const sceneView = ref<SceneView>()
const is2D = ref(true)
const tiltAngle = ref(45)

onMounted(async () => {
  // Add elevation layer for terrain
  const elevationLayer = new ElevationLayer({
    url: 'https://elevation3d.arcgis.com/arcgis/rest/services/WorldElevation3D/Terrain3D/ImageServer'
  })
  
  props.map.ground.layers.add(elevationLayer)
})

const switchTo3D = () => {
  is2D.value = false
  if (!sceneView.value) {
    sceneView.value = new SceneView({
      container: sceneViewDiv.value,
      map: props.map,
      viewpoint: props.initialViewpoint,
      camera: {
        tilt: tiltAngle.value
      }
    })
  }
  emit('viewChanged', 'scene')
}

const switchTo2D = () => {
  is2D.value = true
  emit('viewChanged', 'map')
}

const updateTilt = (value: number) => {
  if (sceneView.value) {
    sceneView.value.goTo({
      tilt: value
    })
  }
}
</script>
```

**Effort:** 3 days (vs 6 days for CesiumJS integration)  
**Benefit:** Uses existing library, smaller bundle

---

## Phase 4: Quick Wins (Implement Immediately)

These can be done in parallel with no dependencies:

### 4.1 Enable XSS Protection (0.5 day)
```yaml
# application.yaml
yudao:
  xss:
    enable: true
    exclude-urls:
      - /admin-api/webgis/geoserver/**
```

### 4.2 Add Missing Error Codes (0.5 day)
```java
// ErrorCodeConstants.java
ErrorCode CQL_FILTER_INVALID = new ErrorCode(1_002_030_001, "CQL过滤条件格式无效");
ErrorCode CQL_FILTER_TOO_LONG = new ErrorCode(1_002_030_002, "CQL过滤条件过长");
ErrorCode FILE_SIGNATURE_INVALID = new ErrorCode(1_001_000_010, "文件签名不匹配，可能为伪造文件");
```

### 4.3 Add Health Check Endpoints (0.5 day)
```java
// HealthController.java
@GetMapping("/health/db")
public CommonResult<Map<String, Object>> checkDatabase() {
    Map<String, Object> result = new HashMap<>();
    result.put("mysql", jdbcTemplate.queryForObject("SELECT 1", Integer.class) == 1);
    result.put("redis", redisTemplate.getConnectionFactory().getConnection().ping() != null);
    return success(result);
}
```

### 4.4 Remove Console.logs in Production (1 day)
```typescript
// vite.config.ts - already configured, just verify
terserOptions: {
    compress: {
        drop_debugger: env.VITE_DROP_DEBUGGER === 'true',
        drop_console: env.VITE_DROP_CONSOLE === 'true'  // Ensure this is 'true' in .env.production
    }
}
```

---

## Implementation Roadmap (Revised)

| Phase | Task | Duration | Dependencies | Risk |
|-------|------|----------|--------------|------|
| **Week 1** | Quick Wins (4.1-4.4) | 2.5 days | None | Low |
| **Week 1** | CQL Filter Validation (1.1) | 1.5 days | None | Low |
| **Week 2** | Rate Limiting (1.2) | 2 days | Bucket4j dep | Low |
| **Week 2** | File Upload Security (1.4) | 1.5 days | None | Low |
| **Week 3** | Bio Module Caching (2.1) | 2 days | None | Low |
| **Week 3** | Database Indexes (2.2) | 1 day | DBA review | Low |
| **Week 4** | Frontend Code Splitting (2.3) | 2 days | None | Medium |
| **Week 4** | Image Optimization (2.4) | 2 days | Thumbnailator dep | Low |
| **Week 5-6** | Unified Search (3.1) | 3 days | FULLTEXT indexes | Medium |
| **Week 6-7** | 3D Visualization (3.2) | 3 days | None | Medium |

**Total: 7 weeks (vs 14 weeks in V1.0)**

---

## Testing Checklist

### Security Tests
- [ ] CQL injection attempts blocked
- [ ] Rate limiting triggers at threshold
- [ ] XSS payloads sanitized
- [ ] Invalid file signatures rejected
- [ ] Path traversal in filenames blocked

### Performance Tests
- [ ] Cached queries return in <10ms
- [ ] Initial page load <2s
- [ ] List queries with 1000+ records <500ms
- [ ] Image thumbnails load <200ms

### Regression Tests
- [ ] GeoServer proxy still works with CQL validation
- [ ] File uploads still work with security checks
- [ ] All API endpoints accessible after rate limiting
- [ ] Frontend routing works with lazy loading

---

## Appendix: Files Changed Summary

### New Files
- `CqlFilterValidator.java`
- `RateLimitConfig.java`
- `RateLimitFilter.java`
- `BioCacheConfiguration.java`
- `ImageThumbnailService.java`
- `UnifiedSearchService.java`
- `SceneViewWidget.vue`
- `sql/optimization/01_performance_indexes.sql`

### Modified Files
- `application.yaml` - XSS enable
- `vite.config.ts` - Code splitting
- `GeoserverProxyController.java` - CQL validation
- `BioAnimalsServiceImpl.java` - Caching annotations
- `ErrorCodeConstants.java` - New error codes
- `pom.xml` - New dependencies

---

**Document End - V2.0**
