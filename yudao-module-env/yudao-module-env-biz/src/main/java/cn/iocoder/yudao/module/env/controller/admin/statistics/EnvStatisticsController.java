package cn.iocoder.yudao.module.env.controller.admin.statistics;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.env.controller.admin.statistics.vo.EnvMonthlyTrendRespVO;
import cn.iocoder.yudao.module.env.controller.admin.statistics.vo.EnvRecentActivityRespVO;
import cn.iocoder.yudao.module.env.controller.admin.statistics.vo.EnvStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.env.service.statistics.EnvStatisticsService;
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
 * 管理后台 - 环境监测统计
 */
@Tag(name = "管理后台 - 环境监测统计")
@RestController
@RequestMapping("/env/statistics")
@Validated
@Slf4j
public class EnvStatisticsController {

    @Resource
    private EnvStatisticsService envStatisticsService;

    @GetMapping("/overview")
    @Operation(summary = "获取环境监测统计概览")
    public CommonResult<EnvStatisticsOverviewRespVO> getOverview() {
        return success(envStatisticsService.getOverview());
    }

    @GetMapping("/monthly-trend")
    @Operation(summary = "获取环境月度监测趋势")
    @Parameter(name = "months", description = "返回月份数，默认 12 个月", example = "12")
    public CommonResult<EnvMonthlyTrendRespVO> getMonthlyTrend(
            @RequestParam(required = false, defaultValue = "12") Integer months) {
        return success(envStatisticsService.getMonthlyTrend(months));
    }

    @GetMapping("/recent-activities")
    @Operation(summary = "获取最近环境监测活动")
    @Parameter(name = "limit", description = "返回数量限制，默认 10 条", example = "10")
    public CommonResult<List<EnvRecentActivityRespVO>> getRecentActivities(
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        return success(envStatisticsService.getRecentActivities(limit));
    }

}
