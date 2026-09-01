package cn.iocoder.yudao.module.webgis.biz.controller.admin.statistics;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.statistics.vo.WebGISStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.webgis.biz.service.statistics.WebGISStatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.annotation.security.PermitAll;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - WebGIS统计
 */
@Tag(name = "管理后台 - WebGIS统计")
@RestController
@RequestMapping("/webgis/statistics")
@Validated
@Slf4j
public class WebGISStatisticsController {

    @Resource
    private WebGISStatisticsService webGISStatisticsService;

    @GetMapping("/overview")
    @Operation(summary = "获取WebGIS统计概览")
    @PermitAll
    public CommonResult<WebGISStatisticsOverviewRespVO> getOverview() {
        return success(webGISStatisticsService.getOverview());
    }

}
