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
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/animal/statistics")
@Validated
@Tag(name = "管理后台 - 动物监测统计兼容接口")
@ConditionalOnProperty(value = "yudao.compatibility.statistics.enabled", havingValue = "true")
public class AnimalStatisticsCompatibilityController {

    @Resource
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/monthly-trend")
    @Operation(summary = "获取动物月度监测趋势")
    public CommonResult<AnimalMonthlyTrendRespVO> getMonthlyTrend(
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

        LocalDateTime startTime = current.minusMonths(months - 1).atDay(1).atStartOfDay();
        List<Timestamp> mammalDates = jdbcTemplate.query(
                "SELECT survey_date FROM monitor_record_main WHERE deleted = 0 AND survey_date >= ? ORDER BY survey_date ASC",
                (rs, rowNum) -> rs.getTimestamp("survey_date"),
                Timestamp.valueOf(startTime)
        );
        List<Date> birdDates = jdbcTemplate.query(
                "SELECT event_date FROM bird_observation_event WHERE deleted = 0 AND event_date >= ? ORDER BY event_date ASC",
                (rs, rowNum) -> rs.getDate("event_date"),
                Date.valueOf(startTime.toLocalDate())
        );

        Map<String, Long> mammalCountByMonth = new HashMap<>();
        Map<String, Long> birdCountByMonth = new HashMap<>();
        for (String month : monthList) {
            mammalCountByMonth.put(month, 0L);
            birdCountByMonth.put(month, 0L);
        }

        for (Timestamp surveyDate : mammalDates) {
            if (surveyDate != null) {
                String month = surveyDate.toLocalDateTime().format(formatter);
                if (mammalCountByMonth.containsKey(month)) {
                    mammalCountByMonth.put(month, mammalCountByMonth.get(month) + 1);
                }
            }
        }

        for (Date eventDate : birdDates) {
            if (eventDate != null) {
                String month = eventDate.toLocalDate().format(formatter);
                if (birdCountByMonth.containsKey(month)) {
                    birdCountByMonth.put(month, birdCountByMonth.get(month) + 1);
                }
            }
        }

        List<Long> mammalTrends = new ArrayList<>();
        List<Long> birdTrends = new ArrayList<>();
        for (String month : monthList) {
            mammalTrends.add(mammalCountByMonth.get(month));
            birdTrends.add(birdCountByMonth.get(month));
        }

        return success(AnimalMonthlyTrendRespVO.builder()
                .months(monthList)
                .mammalRecords(mammalTrends)
                .birdRecords(birdTrends)
                .build());
    }

    @GetMapping("/recent-activities")
    @Operation(summary = "获取最近动物监测活动")
    public CommonResult<List<AnimalRecentActivityRespVO>> getRecentActivities(
            @RequestParam(required = false, defaultValue = "10")
            @Parameter(name = "limit", description = "返回数量限制，默认 10 条", example = "10") Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 10;
        }

        List<AnimalRecentActivityRespVO> activities = new ArrayList<>(jdbcTemplate.query(
                "SELECT id, survey_location, survey_date, note_taker FROM monitor_record_main WHERE deleted = 0 ORDER BY survey_date DESC LIMIT ?",
                (rs, rowNum) -> AnimalRecentActivityRespVO.builder()
                        .id(rs.getLong("id"))
                        .siteName(rs.getString("survey_location"))
                        .type("mammal")
                        .typeName("兽类")
                        .monitorTime(rs.getTimestamp("survey_date") != null ? rs.getTimestamp("survey_date").toLocalDateTime() : null)
                        .monitorUser(rs.getString("note_taker"))
                        .build(),
                limit
        ));
        activities.addAll(jdbcTemplate.query(
                "SELECT id, location_name, event_date, observer FROM bird_observation_event WHERE deleted = 0 ORDER BY event_date DESC LIMIT ?",
                (rs, rowNum) -> AnimalRecentActivityRespVO.builder()
                        .id(rs.getLong("id"))
                        .siteName(rs.getString("location_name"))
                        .type("bird")
                        .typeName("鸟类")
                        .monitorTime(rs.getDate("event_date") != null ? rs.getDate("event_date").toLocalDate().atStartOfDay() : null)
                        .monitorUser(rs.getString("observer"))
                        .build(),
                limit
        ));

        return success(activities.stream()
                .sorted(Comparator.comparing(AnimalRecentActivityRespVO::getMonitorTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limit)
                .collect(Collectors.toList()));
    }

    @Schema(description = "管理后台 - 动物月度监测趋势 Response VO")
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnimalMonthlyTrendRespVO {

        @Schema(description = "月份列表", example = "[\"2025-01\", \"2025-02\", \"2025-03\"]")
        private List<String> months;

        @Schema(description = "兽类监测记录数量", example = "[10, 15, 20]")
        private List<Long> mammalRecords;

        @Schema(description = "鸟类监测记录数量", example = "[5, 8, 12]")
        private List<Long> birdRecords;
    }

    @Schema(description = "管理后台 - 最近动物监测活动 Response VO")
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnimalRecentActivityRespVO {

        @Schema(description = "记录 ID", example = "1")
        private Long id;

        @Schema(description = "监测地点名称", example = "样地 A")
        private String siteName;

        @Schema(description = "监测类型", example = "mammal")
        private String type;

        @Schema(description = "监测类型名称", example = "兽类")
        private String typeName;

        @Schema(description = "监测时间")
        private LocalDateTime monitorTime;

        @Schema(description = "监测人员", example = "张三")
        private String monitorUser;
    }
}
