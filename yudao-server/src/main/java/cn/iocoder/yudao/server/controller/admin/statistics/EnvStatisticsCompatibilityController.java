package cn.iocoder.yudao.server.controller.admin.statistics;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/env/statistics")
@Validated
@Tag(name = "管理后台 - 环境监测统计兼容接口")
@ConditionalOnProperty(value = "yudao.compatibility.statistics.enabled", havingValue = "true")
public class EnvStatisticsCompatibilityController {

    @Resource
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/overview")
    @Operation(summary = "获取环境监测统计概览")
    public CommonResult<EnvStatisticsOverviewRespVO> getOverview() {
        // shuizhi_water_quality is the actual water quality table in this DB
        Long waterQualityCount = safeQueryCount("shuizhi_water_quality");
        // hydrology / meteorology tables not yet migrated — return 0
        Long hydrologyCount   = 0L;
        Long meteorologyCount = 0L;
        Long stationCount     = safeQueryCount("webgis_environmental_monitoring_station");

        return success(EnvStatisticsOverviewRespVO.builder()
                .waterQualityRecordCount(waterQualityCount)
                .hydrologyRecordCount(hydrologyCount)
                .meteorologyRecordCount(meteorologyCount)
                .totalRecords(waterQualityCount + hydrologyCount + meteorologyCount)
                .stationCount(stationCount)
                .build());
    }

    @GetMapping("/monthly-trend")
    @Operation(summary = "获取环境月度监测趋势")
    public CommonResult<EnvMonthlyTrendRespVO> getMonthlyTrend(
            @RequestParam(required = false, defaultValue = "12")
            @Parameter(name = "months", description = "返回月份数，默认 12 个月", example = "12") Integer months) {
        if (months == null || months <= 0) {
            months = 12;
        }

        List<String> monthList = new ArrayList<>();
        YearMonth current = YearMonth.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");
        for (int i = months - 1; i >= 0; i--) {
            monthList.add(current.minusMonths(i).format(formatter));
        }

        Timestamp startTime = Timestamp.valueOf(current.minusMonths(months - 1).atDay(1).atStartOfDay());

        // Only water quality has data; hydrology/meteorology tables are absent
        List<Timestamp> wqDates = safeQueryDates("shuizhi_water_quality", startTime);
        List<Long> zeros = new ArrayList<>();
        for (int z = 0; z < monthList.size(); z++) zeros.add(0L);

        Map<String, Long> wqByMonth = zeroMap(monthList);
        accumulate(wqDates, wqByMonth, formatter);

        List<Long> wqTrends = new ArrayList<>();
        for (String month : monthList) {
            wqTrends.add(wqByMonth.get(month));
        }

        return success(EnvMonthlyTrendRespVO.builder()
                .months(monthList)
                .waterQualityRecords(wqTrends)
                .hydrologyRecords(new ArrayList<>(zeros))
                .meteorologyRecords(new ArrayList<>(zeros))
                .build());
    }

    @GetMapping("/recent-activities")
    @Operation(summary = "获取最近环境监测活动")
    public CommonResult<List<EnvRecentActivityRespVO>> getRecentActivities(
            @RequestParam(required = false, defaultValue = "10")
            @Parameter(name = "limit", description = "返回数量限制，默认 10 条", example = "10") Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 10;
        }
        // Only water quality records available; station_name not in table — use placeholder
        List<EnvRecentActivityRespVO> activities = safeQueryWaterQualityActivities(limit);
        return success(activities);
    }

    // ---- helpers ----

    private Long safeQueryCount(String table) {
        try {
            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM `" + table + "` WHERE deleted = 0", Long.class);
            return count != null ? count : 0L;
        } catch (Exception e) {
            return 0L;
        }
    }

    private List<Timestamp> safeQueryDates(String table, Timestamp startTime) {
        try {
            return jdbcTemplate.query(
                    "SELECT record_date FROM `" + table + "` WHERE deleted = 0 AND record_date >= ? ORDER BY record_date ASC",
                    (rs, rowNum) -> rs.getTimestamp("record_date"),
                    startTime);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private List<EnvRecentActivityRespVO> safeQueryWaterQualityActivities(int limit) {
        try {
            return jdbcTemplate.query(
                    "SELECT id, record_date FROM shuizhi_water_quality WHERE deleted = 0 ORDER BY record_date DESC LIMIT ?",
                    (rs, rowNum) -> EnvRecentActivityRespVO.builder()
                            .id(rs.getLong("id"))
                            .siteName("水质监测站")
                            .type("water_quality")
                            .typeName("水质监测")
                            .monitorTime(rs.getTimestamp("record_date") != null
                                    ? rs.getTimestamp("record_date").toLocalDateTime() : null)
                            .build(),
                    limit);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private Map<String, Long> zeroMap(List<String> months) {
        Map<String, Long> map = new HashMap<>();
        for (String m : months) {
            map.put(m, 0L);
        }
        return map;
    }

    private void accumulate(List<Timestamp> dates, Map<String, Long> countByMonth, DateTimeFormatter formatter) {
        for (Timestamp ts : dates) {
            if (ts != null) {
                String month = ts.toLocalDateTime().format(formatter);
                if (countByMonth.containsKey(month)) {
                    countByMonth.put(month, countByMonth.get(month) + 1);
                }
            }
        }
    }

    // ---- inner VOs ----

    @Schema(description = "管理后台 - 环境监测统计概览 Response VO")
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class EnvStatisticsOverviewRespVO {
        @Schema(description = "水质监测记录数") private Long waterQualityRecordCount;
        @Schema(description = "水文监测记录数") private Long hydrologyRecordCount;
        @Schema(description = "气象监测记录数") private Long meteorologyRecordCount;
        @Schema(description = "总记录数")      private Long totalRecords;
        @Schema(description = "监测站点总数")  private Long stationCount;
    }

    @Schema(description = "管理后台 - 环境月度监测趋势 Response VO")
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class EnvMonthlyTrendRespVO {
        @Schema(description = "月份列表")         private List<String> months;
        @Schema(description = "水质监测记录数量") private List<Long> waterQualityRecords;
        @Schema(description = "水文监测记录数量") private List<Long> hydrologyRecords;
        @Schema(description = "气象监测记录数量") private List<Long> meteorologyRecords;
    }

    @Schema(description = "管理后台 - 最近环境监测活动 Response VO")
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class EnvRecentActivityRespVO {
        @Schema(description = "记录 ID")      private Long id;
        @Schema(description = "监测站点名称") private String siteName;
        @Schema(description = "监测类型")     private String type;
        @Schema(description = "监测类型名称") private String typeName;
        @Schema(description = "监测时间")     private LocalDateTime monitorTime;
    }
}
