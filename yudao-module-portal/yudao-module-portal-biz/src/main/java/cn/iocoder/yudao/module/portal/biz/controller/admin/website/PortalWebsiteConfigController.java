package cn.iocoder.yudao.module.portal.biz.controller.admin.website;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.portal.biz.controller.admin.website.vo.PortalWebsiteConfigRespVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.website.vo.PortalWebsiteConfigSaveReqVO;
import cn.iocoder.yudao.module.portal.biz.service.website.PortalWebsiteConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 门户网站配置 Controller
 *
 * @author 曾祥军
 */
@Tag(name = "管理后台 - 门户网站配置")
@RestController
@RequestMapping("/portal/website-config")
@Validated
public class PortalWebsiteConfigController {

    @Resource
    private PortalWebsiteConfigService configService;

    @GetMapping("/get")
    @Operation(summary = "获取网站配置")
    @PreAuthorize("@ss.hasPermission('portal:website-config:query')")
    public CommonResult<PortalWebsiteConfigRespVO> getConfig() {
        return success(configService.getConfig());
    }

    @PostMapping("/save")
    @Operation(summary = "保存网站配置")
    @PreAuthorize("@ss.hasPermission('portal:website-config:update')")
    public CommonResult<Boolean> saveConfig(@Valid @RequestBody PortalWebsiteConfigSaveReqVO saveReqVO) {
        configService.saveConfig(saveReqVO);
        return success(true);
    }

}
