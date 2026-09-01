package cn.iocoder.yudao.module.portal.biz.controller.portal.carousel;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.portal.biz.controller.admin.carousel.vo.PortalCarouselRespVO;
import cn.iocoder.yudao.module.portal.biz.dal.dataobject.carousel.PortalCarouselDO;
import cn.iocoder.yudao.module.portal.biz.service.carousel.PortalCarouselService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.annotation.security.PermitAll;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 轮播图门户端 Controller
 *
 * @author 曾祥军
 */
@Tag(name = "门户端 - 轮播图")
@RestController
@RequestMapping("/portal/carousel/portal")
@Validated
@PermitAll
public class PortalCarouselPortalController {

    @Resource
    private PortalCarouselService carouselService;

    @GetMapping("/list")
    @Operation(summary = "获取轮播图列表")
    @Parameter(name = "type", description = "类型：banner-轮播图,stat-统计卡片", example = "banner")
    public CommonResult<List<PortalCarouselRespVO>> getCarouselList(@RequestParam(value = "type", defaultValue = "banner") String type) {
        List<PortalCarouselDO> list = carouselService.getCarouselListByType(type);
        return success(BeanUtils.toBean(list, PortalCarouselRespVO.class));
    }

}
