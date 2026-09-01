package cn.iocoder.yudao.module.portal.biz.controller.portal.website;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.portal.biz.controller.admin.website.vo.PortalWebsiteConfigRespVO;
import cn.iocoder.yudao.module.portal.biz.service.website.PortalWebsiteConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.annotation.security.PermitAll;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 门户前端 - 网站配置 Controller（公开访问）
 *
 * @author 曾祥军
 */
@Tag(name = "门户前端 - 网站配置")
@RestController
@RequestMapping("/portal/website-config/portal")
@Validated
@PermitAll
public class PortalWebsiteConfigPortalController {

    @Resource
    private PortalWebsiteConfigService configService;

    @GetMapping("/get")
    @Operation(summary = "获取网站配置（公开访问）")
    @PermitAll
    public CommonResult<PortalWebsiteConfigRespVO> getConfig() {
        return success(configService.getConfig());
    }

}
