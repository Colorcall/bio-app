package cn.iocoder.yudao.module.portal.biz.controller.admin.species;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.portal.biz.controller.admin.species.vo.PortalSpeciesPageReqVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.species.vo.PortalSpeciesRespVO;
import cn.iocoder.yudao.module.portal.biz.service.species.PortalSpeciesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.annotation.security.PermitAll;
import javax.validation.Valid;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * Portal 物种展示 Controller - 公众访问API（无需登录）
 * 
 * 为React展示网站提供物种数据
 * 
 * @author 系统自动生成
 */
@Tag(name = "Portal - 物种展示（公众）")
@RestController
@RequestMapping("/portal/species")
@Validated
@PermitAll
public class PortalSpeciesController {

    @Resource
    private PortalSpeciesService portalSpeciesService;

    @GetMapping("/page")
    @Operation(summary = "获取物种分页列表")
    public CommonResult<PageResult<PortalSpeciesRespVO>> getSpeciesPage(@Valid PortalSpeciesPageReqVO pageVO) {
        PageResult<PortalSpeciesRespVO> pageResult = portalSpeciesService.getSpeciesPage(pageVO);
        return success(pageResult);
    }

    @GetMapping("/get")
    @Operation(summary = "获取物种详情")
    @Parameter(name = "id", description = "物种ID", required = true)
    @Parameter(name = "type", description = "物种类型: animal, plant, fungi", required = true)
    public CommonResult<PortalSpeciesRespVO> getSpecies(
            @RequestParam("id") Long id,
            @RequestParam("type") String type) {
        PortalSpeciesRespVO species = portalSpeciesService.getSpecies(id, type);
        return success(species);
    }

    @GetMapping("/list-by-category")
    @Operation(summary = "根据分类获取物种列表")
    @Parameter(name = "category", description = "分类: birds, mammals, plants, insects, amphibians, fungi", required = true)
    public CommonResult<PageResult<PortalSpeciesRespVO>> getSpeciesByCategory(
            @RequestParam("category") String category,
            @Valid PortalSpeciesPageReqVO pageVO) {
        PageResult<PortalSpeciesRespVO> pageResult = portalSpeciesService.getSpeciesByCategory(category, pageVO);
        return success(pageResult);
    }

    @GetMapping("/featured")
    @Operation(summary = "获取推荐物种（首页展示）")
    @Parameter(name = "limit", description = "数量限制", required = false)
    public CommonResult<PageResult<PortalSpeciesRespVO>> getFeaturedSpecies(
            @RequestParam(value = "limit", defaultValue = "8") Integer limit) {
        PageResult<PortalSpeciesRespVO> pageResult = portalSpeciesService.getFeaturedSpecies(limit);
        return success(pageResult);
    }
}
