package cn.iocoder.yudao.module.system.controller.admin.tenant;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.system.controller.admin.tenant.vo.activity.TenantActivityRespVO;
import cn.iocoder.yudao.module.system.service.tenant.TenantActivityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 租户活动看板（仅超级管理员可见）
 */
@Tag(name = "管理后台 - 租户活动看板")
@RestController
@RequestMapping("/system/tenant-activity")
@Validated
public class TenantActivityController {

    private static final Long SYSTEM_TENANT_ID = 1L;

    @Resource
    private TenantActivityService tenantActivityService;

    @GetMapping("/list")
    @Operation(summary = "获取所有租户活动概览", description = "仅系统租户（超级管理员）可访问")
    @PreAuthorize("@ss.hasPermission('system:tenant-activity:query')")
    public CommonResult<List<TenantActivityRespVO>> getTenantActivityList() {
        Long currentTenantId = TenantContextHolder.getTenantId();
        if (!SYSTEM_TENANT_ID.equals(currentTenantId)) {
            return CommonResult.error(403, "仅系统租户可查看全部租户活动");
        }
        return success(tenantActivityService.getTenantActivityList());
    }

    @GetMapping("/get-mine")
    @Operation(summary = "获取当前租户活动概览", description = "普通租户访问自己的看板")
    @PreAuthorize("@ss.hasPermission('system:tenant-activity:query')")
    public CommonResult<TenantActivityRespVO> getMyTenantActivity() {
        return success(tenantActivityService.getMyTenantActivity());
    }

    @GetMapping("/detail")
    @Operation(summary = "获取指定租户活动详情（含最近10条操作记录）")
    @Parameter(name = "tenantId", description = "租户ID", required = true)
    @PreAuthorize("@ss.hasPermission('system:tenant-activity:query')")
    public CommonResult<TenantActivityRespVO> getTenantActivityDetail(
            @RequestParam("tenantId") Long tenantId) {
        TenantActivityRespVO detail = tenantActivityService.getTenantActivityDetail(tenantId);
        if (detail == null) {
            return CommonResult.error(500, "租户不存在");
        }
        return success(detail);
    }
}
