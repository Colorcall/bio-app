package cn.iocoder.yudao.module.animal.controller.admin.statistics;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.animal.controller.admin.statistics.vo.AnimalMonthlyTrendRespVO;
import cn.iocoder.yudao.module.animal.controller.admin.statistics.vo.AnimalRecentActivityRespVO;
import cn.iocoder.yudao.module.animal.controller.admin.statistics.vo.AnimalStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.animal.service.statistics.AnimalStatisticsService;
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
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 动物监测统计
 */
@Tag(name = "管理后台 - 动物监测统计")
@RestController
@RequestMapping("/animal/statistics")
@Validated
@Slf4j
public class AnimalStatisticsController {

    @Resource
    private AnimalStatisticsService animalStatisticsService;

    @GetMapping("/overview")
    @Operation(summary = "获取动物监测统计概览")
    public CommonResult<AnimalStatisticsOverviewRespVO> getOverview() {
        return success(animalStatisticsService.getOverview());
    }

    @GetMapping("/monthly-trend")
    @Operation(summary = "获取动物月度监测趋势")
    @Parameter(name = "months", description = "返回月份数，默认 12 个月", example = "12")
    public CommonResult<AnimalMonthlyTrendRespVO> getMonthlyTrend(
            @RequestParam(required = false, defaultValue = "12") Integer months) {
        return success(animalStatisticsService.getMonthlyTrend(months));
    }

    @GetMapping("/recent-activities")
    @Operation(summary = "获取最近动物监测活动")
    @Parameter(name = "limit", description = "返回数量限制，默认 10 条", example = "10")
    public CommonResult<List<AnimalRecentActivityRespVO>> getRecentActivities(
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        return success(animalStatisticsService.getRecentActivities(limit));
    }

}
