package cn.iocoder.yudao.module.bio.service.ai.impl;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.bio.service.ai.BioAiService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import javax.annotation.PostConstruct;
import java.net.URI;
import java.util.*;

/**
 * Bio AI Service 实现类
 *
 * 通过 HTTP 调用 bio-ai-service（Python FastAPI 服务）
 * 提供 PDF 报告生成和 AI 分析能力
 */
@Service
@Slf4j
public class BioAiServiceImpl implements BioAiService {

    @Value("${bio.ai.service.url:http://localhost:8082}")
    private String bioAiServiceUrl;

    @Value("${bio.ai.service.api-key:}")
    private String apiKey;

    private RestTemplate restTemplate;
    private ObjectMapper objectMapper;

    @PostConstruct
    public void init() {
        log.info("[BioAiService] Initializing Bio AI Service client, url={}", bioAiServiceUrl);

        // 初始化 RestTemplate（使用连接池）
        org.apache.http.impl.client.CloseableHttpClient httpClient =
            org.apache.http.impl.client.HttpClientBuilder.create()
                .setMaxConnTotal(50)
                .setMaxConnPerRoute(10)
                .build();

        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory(httpClient);
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(30000);

        this.restTemplate = new RestTemplate(factory);
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public byte[] generatePdfReport(String title, String templateId, Map<String, Object> variables,
                                    BioStatisticsOverviewRespVO statistics) {
        try {
            String endpoint = "/api/v1/reports/generate";
            String url = UriComponentsBuilder.fromHttpUrl(bioAiServiceUrl)
                    .path(endpoint)
                    .toUriString();

            // 构建请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("title", StrUtil.isEmpty(title) ? "生物多样性统计报告" : title);
            requestBody.put("template_id", templateId);
            requestBody.put("variables", variables != null ? variables : new HashMap<>());
            requestBody.put("statistics_data", convertStatisticsToMap(statistics));

            HttpHeaders headers = createHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

            ResponseEntity<byte[]> response = restTemplate.postForEntity(url, request, byte[].class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                log.info("[BioAiService] PDF report generated successfully, size={} bytes", response.getBody().length);
                return response.getBody();
            } else {
                log.warn("[BioAiService] PDF report generation failed, status={}", response.getStatusCode());
                return generateFallbackPdfReport(title, statistics);
            }

        } catch (Exception e) {
            log.warn("[BioAiService] Failed to call bio-ai-service for PDF generation, using fallback", e);
            return generateFallbackPdfReport(title, statistics);
        }
    }

    @Override
    public String generateAnalysisReport(String reportType, Map<String, Object> parameters) {
        try {
            String endpoint = "/api/v1/analysis/generate";
            String url = UriComponentsBuilder.fromHttpUrl(bioAiServiceUrl)
                    .path(endpoint)
                    .toUriString();

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("report_type", reportType);
            requestBody.put("parameters", parameters != null ? parameters : new HashMap<>());

            HttpHeaders headers = createHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                return (String) response.getBody().get("html_content");
            }

        } catch (Exception e) {
            log.warn("[BioAiService] Failed to generate analysis report", e);
        }

        return generateFallbackAnalysisReport(reportType, parameters);
    }

    @Override
    public String getDataInsights(BioStatisticsOverviewRespVO statistics, String insightType) {
        try {
            String endpoint = "/api/v1/insights/generate";
            String url = UriComponentsBuilder.fromHttpUrl(bioAiServiceUrl)
                    .path(endpoint)
                    .toUriString();

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("insight_type", insightType);
            requestBody.put("statistics_data", convertStatisticsToMap(statistics));

            HttpHeaders headers = createHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                return (String) response.getBody().get("insight_text");
            }

        } catch (Exception e) {
            log.warn("[BioAiService] Failed to generate data insights", e);
        }

        return generateFallbackInsight(statistics, insightType);
    }

    // ========== Helper Methods ==========

    /**
     * 将统计数据转换为 Map 格式
     */
    private Map<String, Object> convertStatisticsToMap(BioStatisticsOverviewRespVO statistics) {
        if (statistics == null) {
            return new HashMap<>();
        }

        Map<String, Object> map = new HashMap<>();
        map.put("plantCount", statistics.getPlantCount());
        map.put("animalCount", statistics.getAnimalCount());
        map.put("fungiCount", statistics.getFungiCount());
        map.put("totalSpecies", statistics.getTotalSpecies());
        map.put("plantRecordCount", statistics.getPlantRecordCount());
        map.put("animalRecordCount", statistics.getAnimalRecordCount());
        map.put("envTotalRecords", statistics.getEnvTotalRecords());
        map.put("webgisLayerCount", statistics.getWebgisLayerCount());

        // 趋势数据
        List<Map<String, Object>> trends = new ArrayList<>();
        if (statistics.getPlantTrend() != null) {
            Map<String, Object> trend = new HashMap<>();
            trend.put("name", "植物监测");
            trend.put("value", statistics.getPlantTrend());
            trends.add(trend);
        }
        if (statistics.getAnimalTotalTrend() != null) {
            Map<String, Object> trend = new HashMap<>();
            trend.put("name", "动物监测");
            trend.put("value", statistics.getAnimalTotalTrend());
            trends.add(trend);
        }
        if (statistics.getEnvTotalTrend() != null) {
            Map<String, Object> trend = new HashMap<>();
            trend.put("name", "环境监测");
            trend.put("value", statistics.getEnvTotalTrend());
            trends.add(trend);
        }
        map.put("trends", trends);

        return map;
    }

    /**
     * 创建 HTTP 请求头
     */
    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        if (StrUtil.isNotBlank(apiKey)) {
            headers.set("Authorization", "Bearer " + apiKey);
        }
        headers.set("Accept", "application/json");
        return headers;
    }

    /**
     * 生成 PDF 报告的降级实现（当 bio-ai-service 不可用时）
     */
    private byte[] generateFallbackPdfReport(String title, BioStatisticsOverviewRespVO statistics) {
        log.info("[BioAiService] Using fallback PDF generation");

        // 简单的 HTML 报告（实际应用中可以使用 iText 或 Apache PDFBox 生成 PDF）
        StringBuilder html = new StringBuilder();
        html.append("<html><head><title>").append(title).append("</title></head><body>");
        html.append("<h1>").append(title).append("</h1>");
        html.append("<h2>物种统计</h2>");
        html.append("<p>植物物种：").append(statistics.getPlantCount()).append(" 种</p>");
        html.append("<p>动物物种：").append(statistics.getAnimalCount()).append(" 种</p>");
        html.append("<p>真菌物种：").append(statistics.getFungiCount()).append(" 种</p>");
        html.append("<p>总计：").append(statistics.getTotalSpecies()).append(" 种</p>");
        html.append("</body></html>");

        return html.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    /**
     * 生成分析报告的降级实现
     */
    private String generateFallbackAnalysisReport(String reportType, Map<String, Object> parameters) {
        return "<html><body><h1>分析报告</h1><p>报告类型：" + reportType + "</p><p>bio-ai-service 暂时不可用，已返回降级内容。</p></body></html>";
    }

    /**
     * 生成数据洞察的降级实现
     */
    private String generateFallbackInsight(BioStatisticsOverviewRespVO statistics, String insightType) {
        StringBuilder insight = new StringBuilder();
        insight.append("【系统生成】根据当前数据统计：");
        insight.append("植物物种 ").append(statistics.getPlantCount()).append(" 种，");
        insight.append("动物物种 ").append(statistics.getAnimalCount()).append(" 种，");
        insight.append("真菌物种 ").append(statistics.getFungiCount()).append(" 种，");
        insight.append("总计 ").append(statistics.getTotalSpecies()).append(" 种。");

        if ("trends".equals(insightType)) {
            insight.append(" 各项监测指标运行正常。");
        } else if ("recommendations".equals(insightType)) {
            insight.append(" 建议继续加强生物多样性监测工作。");
        }

        return insight.toString();
    }

}
