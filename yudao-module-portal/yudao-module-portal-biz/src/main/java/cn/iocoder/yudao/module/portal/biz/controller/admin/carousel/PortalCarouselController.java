package cn.iocoder.yudao.module.portal.biz.controller.admin.carousel;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.portal.biz.controller.admin.carousel.vo.PortalCarouselRespVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.carousel.vo.PortalCarouselSaveReqVO;
import cn.iocoder.yudao.module.portal.biz.dal.dataobject.carousel.PortalCarouselDO;
import cn.iocoder.yudao.module.portal.biz.service.carousel.PortalCarouselService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 轮播图管理 Controller
 *
 * @author 曾祥军
 */
@Tag(name = "管理后台 - 轮播图管理")
@RestController
@RequestMapping("/portal/carousel")
@Validated
public class PortalCarouselController {

    @Resource
    private PortalCarouselService carouselService;

    @PostMapping("/create")
    @Operation(summary = "创建轮播图")
    @PreAuthorize("@ss.hasPermission('portal:carousel:create')")
    public CommonResult<Long> createCarousel(@Valid @RequestBody PortalCarouselSaveReqVO createReqVO) {
        return success(carouselService.createCarousel(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新轮播图")
    @PreAuthorize("@ss.hasPermission('portal:carousel:update')")
    public CommonResult<Boolean> updateCarousel(@Valid @RequestBody PortalCarouselSaveReqVO updateReqVO) {
        carouselService.updateCarousel(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除轮播图")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('portal:carousel:delete')")
    public CommonResult<Boolean> deleteCarousel(@RequestParam("id") Long id) {
        carouselService.deleteCarousel(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得轮播图")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('portal:carousel:query')")
    public CommonResult<PortalCarouselRespVO> getCarousel(@RequestParam("id") Long id) {
        PortalCarouselDO carousel = carouselService.getCarousel(id);
        return success(BeanUtils.toBean(carousel, PortalCarouselRespVO.class));
    }

    @GetMapping("/list")
    @Operation(summary = "获得轮播图列表")
    @PreAuthorize("@ss.hasPermission('portal:carousel:query')")
    public CommonResult<List<PortalCarouselRespVO>> getCarouselList() {
        List<PortalCarouselDO> list = carouselService.getCarouselList();
        return success(BeanUtils.toBean(list, PortalCarouselRespVO.class));
    }

}
