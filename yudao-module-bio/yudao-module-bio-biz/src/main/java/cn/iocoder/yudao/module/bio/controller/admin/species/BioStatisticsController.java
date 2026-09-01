package cn.iocoder.yudao.module.bio.controller.admin.species;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioMediaStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioProtectionLevelRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioRecentSpeciesRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.bio.service.statistics.BioStatisticsService;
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
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 生物多样性统计
 */
@Tag(name = "管理后台 - 生物多样性统计")
@RestController
@RequestMapping("/bio/statistics")
@Validated
@Slf4j
public class BioStatisticsController {

    @Resource
    private BioStatisticsService bioStatisticsService;

    @GetMapping("/overview")
    @Operation(summary = "获取物种统计概览")
    @PermitAll
    public CommonResult<BioStatisticsOverviewRespVO> getOverview() {
        return success(bioStatisticsService.getOverview());
    }

    @GetMapping("/media-overview")
    @Operation(summary = "获取媒体统计概览")
    @PermitAll
    public CommonResult<BioMediaStatisticsOverviewRespVO> getMediaOverview() {
        return success(bioStatisticsService.getMediaOverview());
    }

    @GetMapping("/protection-levels")
    @Operation(summary = "获取保护级别分布统计")
    @Parameter(name = "speciesType", description = "物种类型（plant/animal/fungi），为空则统计全部", example = "plant")
    @PermitAll
    public CommonResult<BioProtectionLevelRespVO> getProtectionLevels(
            @RequestParam(required = false) String speciesType) {
        return success(bioStatisticsService.getProtectionLevels(speciesType));
    }

    @GetMapping("/recent-species")
    @Operation(summary = "获取最近添加的物种列表")
    @Parameter(name = "limit", description = "返回数量限制", example = "6")
    @PermitAll
    public CommonResult<List<BioRecentSpeciesRespVO>> getRecentSpecies(
            @RequestParam(required = false, defaultValue = "6") Integer limit) {
        return success(bioStatisticsService.getRecentSpecies(limit));
    }

    @GetMapping("/dashboard-overview")
    @Operation(summary = "获取统一仪表盘数据（聚合植物、动物、环境、WebGIS 所有模块）")
    @PermitAll
    public CommonResult<BioStatisticsOverviewRespVO> getDashboardOverview() {
        return success(bioStatisticsService.getDashboardOverview());
    }

}
