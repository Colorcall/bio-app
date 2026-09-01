package cn.iocoder.yudao.module.infra.controller.admin.statistics;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.infra.controller.admin.statistics.vo.ApiAccessSummaryRespVO;
import cn.iocoder.yudao.module.infra.service.statistics.ApiAccessStatisticsService;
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

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - API访问统计
 */
@Tag(name = "管理后台 - API访问统计")
@RestController
@RequestMapping("/infra/statistics")
@Validated
@Slf4j
public class ApiAccessStatisticsController {

    @Resource
    private ApiAccessStatisticsService apiAccessStatisticsService;

    @GetMapping("/api-access-summary")
    @Operation(summary = "获取API访问统计摘要")
    @Parameter(name = "days", description = "统计最近天数", example = "7")
    @PermitAll
    public CommonResult<ApiAccessSummaryRespVO> getApiAccessSummary(
            @RequestParam(required = false, defaultValue = "7") Integer days) {
        return success(apiAccessStatisticsService.getAccessSummary(days));
    }

}
