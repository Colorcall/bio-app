package cn.iocoder.yudao.module.plant.controller.admin.statistics;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.plant.controller.admin.statistics.vo.PlantMonthlyTrendRespVO;
import cn.iocoder.yudao.module.plant.controller.admin.statistics.vo.PlantRecentActivityRespVO;
import cn.iocoder.yudao.module.plant.controller.admin.statistics.vo.PlantStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.plant.service.statistics.PlantStatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.annotation.security.PermitAll;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 植物监测统计
 */
@Tag(name = "管理后台 - 植物监测统计")
@RestController
@RequestMapping("/plant/statistics")
@Validated
@Slf4j
public class PlantStatisticsController {

    @Resource
    private PlantStatisticsService plantStatisticsService;

    @GetMapping("/overview")
    @Operation(summary = "获取监测统计概览")
    @PermitAll
    public CommonResult<PlantStatisticsOverviewRespVO> getOverview() {
        return success(plantStatisticsService.getOverview());
    }

    @GetMapping("/monthly-trend")
    @Operation(summary = "获取月度监测趋势")
    @Parameter(name = "months", description = "月份数量", example = "12")
    @PermitAll
    public CommonResult<PlantMonthlyTrendRespVO> getMonthlyTrend(
            @RequestParam(required = false, defaultValue = "12") Integer months) {
        return success(plantStatisticsService.getMonthlyTrend(months));
    }

    @GetMapping("/recent-activities")
    @Operation(summary = "获取最近监测活动")
    @Parameter(name = "limit", description = "返回数量限制", example = "10")
    @PermitAll
    public CommonResult<List<PlantRecentActivityRespVO>> getRecentActivities(
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        return success(plantStatisticsService.getRecentActivities(limit));
    }

}
