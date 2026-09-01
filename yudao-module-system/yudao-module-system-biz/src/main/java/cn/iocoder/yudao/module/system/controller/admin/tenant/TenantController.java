package cn.iocoder.yudao.module.system.controller.admin.tenant;

import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.system.controller.admin.tenant.vo.tenant.TenantPageReqVO;
import cn.iocoder.yudao.module.system.controller.admin.tenant.vo.tenant.TenantRespVO;
import cn.iocoder.yudao.module.system.controller.admin.tenant.vo.tenant.TenantSaveReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.tenant.TenantDO;
import cn.iocoder.yudao.module.system.service.tenant.BioAiTenantDbUserService;
import cn.iocoder.yudao.module.system.service.tenant.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.annotation.security.PermitAll;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.List;

import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.EXPORT;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList;
 

@Tag(name = "管理后台 - 租户")
@RestController
@RequestMapping("/system/tenant")
public class TenantController {

    @Resource
    private TenantService tenantService;
    
    @Resource
    private BioAiTenantDbUserService bioAiTenantDbUserService;

    @GetMapping("/get-id-by-name")
    @PermitAll
    @Operation(summary = "使用租户名，获得租户编号", description = "登录界面，根据用户的租户名，获得租户编号")
    @Parameter(name = "name", description = "租户名", required = true, example = "1024")
    public CommonResult<Long> getTenantIdByName(@RequestParam("name") String name) {
        TenantDO tenant = tenantService.getTenantByName(name);
        return success(tenant != null ? tenant.getId() : null);
    }

    @GetMapping({ "simple-list" })
    @PermitAll
    @Operation(summary = "获取租户精简信息列表", description = "只包含被开启的租户，用于【首页】功能的选择租户选项")
    public CommonResult<List<TenantRespVO>> getTenantSimpleList() {
        List<TenantDO> list = tenantService.getTenantListByStatus(CommonStatusEnum.ENABLE.getStatus());
        return success(convertList(list, tenantDO ->
                new TenantRespVO().setId(tenantDO.getId()).setName(tenantDO.getName()).setLogo(tenantDO.getLogo())));
    }

    @GetMapping("/get-by-website")
    @PermitAll
    @Operation(summary = "使用域名，获得租户信息", description = "登录界面，根据用户的域名，获得租户信息")
    @Parameter(name = "website", description = "域名", required = true, example = "www.iocoder.cn")
    public CommonResult<TenantRespVO> getTenantByWebsite(@RequestParam("website") String website) {
        TenantDO tenant = tenantService.getTenantByWebsite(website);
        if (tenant == null || CommonStatusEnum.isDisable(tenant.getStatus())) {
            return success(null);
        }
        return success(new TenantRespVO().setId(tenant.getId()).setName(tenant.getName()).setWebsite(tenant.getWebsite()).setLogo(tenant.getLogo()));
    }

    

    @PostMapping("/create")
    @Operation(summary = "创建租户")
    @PreAuthorize("@ss.hasPermission('system:tenant:create')")
    public CommonResult<Long> createTenant(@Valid @RequestBody TenantSaveReqVO createReqVO) {
        return success(tenantService.createTenant(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新租户")
    @PreAuthorize("@ss.hasPermission('system:tenant:update')")
    public CommonResult<Boolean> updateTenant(@Valid @RequestBody TenantSaveReqVO updateReqVO) {
        tenantService.updateTenant(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除租户")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('system:tenant:delete')")
    public CommonResult<Boolean> deleteTenant(@RequestParam("id") Long id) {
        tenantService.deleteTenant(id);
        return success(true);
    }

    @PostMapping("/create-db-user")
    @Operation(summary = "为租户创建数据库用户")
    @Parameter(name = "id", description = "租户编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('system:tenant:update')")
    public CommonResult<BioAiTenantDbUserService.CreateDbUserResult> createTenantDbUser(@RequestParam("id") Long id) {
        // 校验租户存在
        tenantService.validTenant(id);
        // 创建数据库用户
        BioAiTenantDbUserService.CreateDbUserResult result = bioAiTenantDbUserService.createTenantDbUser(id);
        if (!result.isSuccess()) {
            return CommonResult.error(500, result.getMessage());
        }
        return success(result);
    }

    @GetMapping("/db-users")
    @Operation(summary = "获取租户的数据库用户列表")
    @Parameter(name = "id", description = "租户编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('system:tenant:query')")
    public CommonResult<List<BioAiTenantDbUserService.DbUserInfo>> getTenantDbUsers(@RequestParam("id") Long id) {
        // 仅校验租户存在，不校验过期/禁用状态
        if (tenantService.getTenant(id) == null) {
            return CommonResult.error(500, "租户不存在");
        }
        return success(bioAiTenantDbUserService.getTenantDbUsers(id));
    }

    @GetMapping("/db-user-detail")
    @Operation(summary = "获取租户数据库用户详情（含密码）")
    @Parameters({
        @Parameter(name = "tenantId", description = "租户编号", required = true),
        @Parameter(name = "userId", description = "用户记录ID", required = true)
    })
    @PreAuthorize("@ss.hasPermission('system:tenant:query')")
    public CommonResult<BioAiTenantDbUserService.DbUserInfo> getTenantDbUserDetail(
            @RequestParam("tenantId") Long tenantId,
            @RequestParam("userId") Long userId) {
        if (tenantService.getTenant(tenantId) == null) {
            return CommonResult.error(500, "租户不存在");
        }
        BioAiTenantDbUserService.DbUserInfo info = bioAiTenantDbUserService.getTenantDbUserDetail(tenantId, userId);
        if (info == null) {
            return CommonResult.error(500, "用户不存在或获取失败");
        }
        return success(info);
    }

    @PutMapping("/db-user-privileges")
    @Operation(summary = "更新租户数据库用户权限")
    @PreAuthorize("@ss.hasPermission('system:tenant:update')")
    public CommonResult<Boolean> updateTenantDbUserPrivileges(
            @RequestParam("tenantId") Long tenantId,
            @RequestParam("userId") Long userId,
            @RequestParam("privileges") String privileges) {
        if (tenantService.getTenant(tenantId) == null) {
            return CommonResult.error(500, "租户不存在");
        }
        boolean ok = bioAiTenantDbUserService.updateTenantDbUserPrivileges(tenantId, userId, privileges);
        if (!ok) {
            return CommonResult.error(500, "更新权限失败");
        }
        return success(true);
    }

    @DeleteMapping("/db-user")
    @Operation(summary = "删除租户数据库用户")
    @PreAuthorize("@ss.hasPermission('system:tenant:update')")
    public CommonResult<Boolean> deleteTenantDbUser(
            @RequestParam("tenantId") Long tenantId,
            @RequestParam("userId") Long userId) {
        if (tenantService.getTenant(tenantId) == null) {
            return CommonResult.error(500, "租户不存在");
        }
        boolean ok = bioAiTenantDbUserService.deleteTenantDbUser(tenantId, userId);
        if (!ok) {
            return CommonResult.error(500, "删除用户失败");
        }
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得租户")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('system:tenant:query')")
    public CommonResult<TenantRespVO> getTenant(@RequestParam("id") Long id) {
        TenantDO tenant = tenantService.getTenant(id);
        return success(BeanUtils.toBean(tenant, TenantRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得租户分页")
    @PreAuthorize("@ss.hasPermission('system:tenant:query')")
    public CommonResult<PageResult<TenantRespVO>> getTenantPage(@Valid TenantPageReqVO pageVO) {
        PageResult<TenantDO> pageResult = tenantService.getTenantPage(pageVO);
        return success(BeanUtils.toBean(pageResult, TenantRespVO.class));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出租户 Excel")
    @PreAuthorize("@ss.hasPermission('system:tenant:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportTenantExcel(@Valid TenantPageReqVO exportReqVO, HttpServletResponse response) throws IOException {
        exportReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<TenantDO> list = tenantService.getTenantPage(exportReqVO).getList();
        // 导出 Excel
        ExcelUtils.write(response, "租户.xls", "数据", TenantRespVO.class,
                BeanUtils.toBean(list, TenantRespVO.class));
    }

}
