package cn.iocoder.yudao.module.webgis.biz.service.geocode;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.geocode.vo.GeocodeResultVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import javax.annotation.Resource;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * WebGIS 地理编码服务实现（使用 Nominatim）
 */
@Service
@Slf4j
public class GeocodeServiceImpl implements GeocodeService {

    @Value("${webgis.geocode.nominatim-url:https://nominatim.openstreetmap.org}")
    private String nominatimUrl;

    @Value("${webgis.geocode.user-agent:BiodiversitySystem/1.0}")
    private String userAgent;

    @Resource
    private ObjectMapper objectMapper;

    private RestTemplate restTemplate = new RestTemplate();

    @Override
    public List<GeocodeResultVO> search(String query, Integer limit) {
        List<GeocodeResultVO> results = new ArrayList<>();
        try {
            URI uri = UriComponentsBuilder.fromHttpUrl(nominatimUrl)
                    .path("/search")
                    .queryParam("q", query)
                    .queryParam("format", "json")
                    .queryParam("addressdetails", 1)
                    .queryParam("limit", limit != null ? limit : 10)
                    .build()
                    .encode(StandardCharsets.UTF_8)
                    .toUri();

            log.info("[search] Calling Nominatim: url={}, userAgent={}", uri, userAgent);

            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("User-Agent", userAgent);
            headers.set("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
            headers.set("Accept", "application/json");
            headers.set("Referer", "https://nominatim.openstreetmap.org/");
            org.springframework.http.HttpEntity<String> entity = new org.springframework.http.HttpEntity<>(headers);

            org.springframework.http.ResponseEntity<String> response = restTemplate.exchange(
                    uri, org.springframework.http.HttpMethod.GET, entity, String.class);

            String body = response.getBody();
            String preview = body == null ? "<null>" : body.substring(0, Math.min(body.length(), 400));
            log.info("[search] Nominatim response: status={}, bodyPreview={}", response.getStatusCodeValue(), preview);

            if (body != null) {
                JsonNode arrayNode = objectMapper.readTree(body);
                for (JsonNode node : arrayNode) {
                    results.add(parseNominatimResult(node));
                }
            }
        } catch (Exception e) {
            log.error("[search] Geocoding error for query: {}", query, e);
            throw new ServiceException(500, "地址搜索服务不可用，请检查 webgis.geocode.nominatim-url 配置或网络连通性");
        }
        return results;
    }

    @Override
    public GeocodeResultVO reverse(Double longitude, Double latitude) {
        try {
            URI uri = UriComponentsBuilder.fromHttpUrl(nominatimUrl)
                    .path("/reverse")
                    .queryParam("lon", longitude)
                    .queryParam("lat", latitude)
                    .queryParam("format", "json")
                    .queryParam("addressdetails", 1)
                    .build()
                    .encode(StandardCharsets.UTF_8)
                    .toUri();

            log.info("[reverse] Calling Nominatim: url={}, userAgent={}", uri, userAgent);

            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("User-Agent", userAgent);
            headers.set("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
            headers.set("Accept", "application/json");
            headers.set("Referer", "https://nominatim.openstreetmap.org/");
            org.springframework.http.HttpEntity<String> entity = new org.springframework.http.HttpEntity<>(headers);

            org.springframework.http.ResponseEntity<String> response = restTemplate.exchange(
                    uri, org.springframework.http.HttpMethod.GET, entity, String.class);

            String body = response.getBody();
            String preview = body == null ? "<null>" : body.substring(0, Math.min(body.length(), 400));
            log.info("[reverse] Nominatim response: status={}, bodyPreview={}", response.getStatusCodeValue(), preview);

            if (body != null) {
                JsonNode node = objectMapper.readTree(body);
                return parseNominatimResult(node);
            }
        } catch (Exception e) {
            log.error("[reverse] Reverse geocoding error for: {}, {}", longitude, latitude, e);
            throw new ServiceException(500, "反查地址服务不可用，请检查 webgis.geocode.nominatim-url 配置或网络连通性");
        }
        return null;
    }

    private GeocodeResultVO parseNominatimResult(JsonNode node) {
        GeocodeResultVO result = new GeocodeResultVO();

        if (node.has("lon")) {
            result.setLongitude(node.get("lon").asDouble());
        }
        if (node.has("lat")) {
            result.setLatitude(node.get("lat").asDouble());
        }
        if (node.has("display_name")) {
            result.setDisplayName(node.get("display_name").asText());
        }
        if (node.has("type")) {
            result.setType(node.get("type").asText());
        }
        if (node.has("importance")) {
            result.setImportance(node.get("importance").asDouble());
        }

        if (node.has("boundingbox")) {
            JsonNode bbox = node.get("boundingbox");
            if (bbox.isArray() && bbox.size() >= 4) {
                result.setBoundingBox(new Double[]{
                        bbox.get(2).asDouble(),
                        bbox.get(0).asDouble(),
                        bbox.get(3).asDouble(),
                        bbox.get(1).asDouble()
                });
            }
        }

        if (node.has("address")) {
            JsonNode addr = node.get("address");
            if (addr.has("country")) {
                result.setCountry(addr.get("country").asText());
            }
            if (addr.has("state")) {
                result.setProvince(addr.get("state").asText());
            }
            if (addr.has("city")) {
                result.setCity(addr.get("city").asText());
            } else if (addr.has("town")) {
                result.setCity(addr.get("town").asText());
            } else if (addr.has("county")) {
                result.setCity(addr.get("county").asText());
            }
            if (addr.has("suburb")) {
                result.setDistrict(addr.get("suburb").asText());
            } else if (addr.has("district")) {
                result.setDistrict(addr.get("district").asText());
            }
            if (addr.has("road")) {
                result.setStreet(addr.get("road").asText());
            }
            if (addr.has("house_number")) {
                result.setHouseNumber(addr.get("house_number").asText());
            }
            if (addr.has("postcode")) {
                result.setPostcode(addr.get("postcode").asText());
            }
        }

        return result;
    }
}
