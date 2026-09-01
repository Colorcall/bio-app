package cn.iocoder.yudao.module.plant.controller.admin.species;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.plant.controller.admin.species.vo.*;
import cn.iocoder.yudao.module.plant.service.species.PlantSpeciesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 植物物种管理")
@RestController
// 注意：此处不包含 '/admin-api' 前缀，统一由 Spring Boot context-path 负责添加
@RequestMapping("/plant/species")
@Validated
public class PlantSpeciesController {

    @Resource
    private PlantSpeciesService plantSpeciesService;

    @GetMapping("/search")
    @Operation(summary = "搜索植物物种")
    @Parameter(name = "keyword", description = "搜索关键字(中文名或拉丁名)", required = true)
    public CommonResult<List<PlantSpeciesRespVO>> searchPlantSpecies(@RequestParam("keyword") String keyword) {
        List<PlantSpeciesRespVO> list = plantSpeciesService.searchPlantSpecies(keyword);
        return success(list);
    }

    @PostMapping("/find-or-create")
    @Operation(summary = "查找或创建植物物种")
    public CommonResult<PlantSpeciesRespVO> findOrCreatePlantSpecies(
            @Valid @RequestBody PlantSpeciesFindOrCreateReqVO reqVO) {
        PlantSpeciesRespVO species = plantSpeciesService.findOrCreatePlantSpecies(reqVO.getChineseName(),
                reqVO.getLatinName());
        return success(species);
    }

    @PostMapping("/batch-find-or-create")
    @Operation(summary = "批量查找或创建植物物种")
    public CommonResult<List<PlantSpeciesRespVO>> batchFindOrCreatePlantSpecies(
            @Valid @RequestBody List<PlantSpeciesFindOrCreateReqVO> reqVOList) {
        List<PlantSpeciesRespVO> list = plantSpeciesService.batchFindOrCreatePlantSpecies(reqVOList);
        return success(list);
    }

    @GetMapping("/get")
    @Operation(summary = "获取植物物种详情")
    @Parameter(name = "id", description = "物种ID", required = true)
    public CommonResult<PlantSpeciesDetailRespVO> getPlantSpecies(@RequestParam("id") Long id) {
        PlantSpeciesDetailRespVO species = plantSpeciesService.getPlantSpeciesDetail(id);
        return success(species);
    }
}
