package cn.iocoder.yudao.module.bio.controller.admin.index;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.bio.service.index.BioIndexService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 生物多样性指数计算
 */
@Tag(name = "管理后台 - 生物多样性指数计算")
@RestController
@RequestMapping("/bio/index")
@Validated
@Slf4j
public class BioIndexController {

    @Resource
    private BioIndexService bioIndexService;

    @GetMapping("/shannon")
    @Operation(summary = "计算香农 - 威纳指数")
    @Parameter(name = "abundances", description = "物种丰度列表（逗号分隔）", example = "10,20,30,40,50", required = true)
    @PreAuthorize("@ss.hasPermission('bio:index:calculate')")
    public CommonResult<Double> calculateShannonIndex(
            @RequestParam String abundances) {
        List<Integer> abundanceList = parseAbundances(abundances);
        return success(bioIndexService.calculateShannonIndex(abundanceList));
    }

    @GetMapping("/simpson")
    @Operation(summary = "计算辛普森指数")
    @Parameter(name = "abundances", description = "物种丰度列表（逗号分隔）", example = "10,20,30,40,50", required = true)
    @PreAuthorize("@ss.hasPermission('bio:index:calculate')")
    public CommonResult<Double> calculateSimpsonIndex(
            @RequestParam String abundances) {
        List<Integer> abundanceList = parseAbundances(abundances);
        return success(bioIndexService.calculateSimpsonIndex(abundanceList));
    }

    @GetMapping("/pielou")
    @Operation(summary = "计算 Pielou 均匀度指数")
    @Parameter(name = "abundances", description = "物种丰度列表（逗号分隔）", example = "10,20,30,40,50", required = true)
    @PreAuthorize("@ss.hasPermission('bio:index:calculate')")
    public CommonResult<Double> calculatePielouEvenness(
            @RequestParam String abundances) {
        List<Integer> abundanceList = parseAbundances(abundances);
        return success(bioIndexService.calculatePielouEvenness(abundanceList));
    }

    @GetMapping("/margalef")
    @Operation(summary = "计算 Margalef 丰富度指数")
    @Parameter(name = "abundances", description = "物种丰度列表（逗号分隔）", example = "10,20,30,40,50", required = true)
    @PreAuthorize("@ss.hasPermission('bio:index:calculate')")
    public CommonResult<Double> calculateMargalefRichness(
            @RequestParam String abundances) {
        List<Integer> abundanceList = parseAbundances(abundances);
        return success(bioIndexService.calculateMargalefRichness(abundanceList));
    }

    @GetMapping("/all")
    @Operation(summary = "计算所有生物多样性指数")
    @Parameter(name = "abundances", description = "物种丰度列表（逗号分隔）", example = "10,20,30,40,50", required = true)
    @PreAuthorize("@ss.hasPermission('bio:index:calculate')")
    public CommonResult<Map<String, Double>> calculateAllIndices(
            @RequestParam String abundances) {
        List<Integer> abundanceList = parseAbundances(abundances);
        return success(bioIndexService.calculateAllIndices(abundanceList));
    }

    @GetMapping("/evaluate")
    @Operation(summary = "评估多样性等级")
    @Parameter(name = "shannonIndex", description = "香农指数", example = "2.5", required = true)
    @PreAuthorize("@ss.hasPermission('bio:index:calculate')")
    public CommonResult<String> evaluateDiversityLevel(
            @RequestParam Double shannonIndex) {
        return success(bioIndexService.evaluateDiversityLevel(shannonIndex));
    }

    // ========== Helper Methods ==========

    /**
     * 解析物种丰度列表
     */
    private List<Integer> parseAbundances(String abundances) {
        if (abundances == null || abundances.trim().isEmpty()) {
            return Arrays.asList();
        }
        return Arrays.stream(abundances.split("[,，]"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Integer::parseInt)
                .toList();
    }

}
