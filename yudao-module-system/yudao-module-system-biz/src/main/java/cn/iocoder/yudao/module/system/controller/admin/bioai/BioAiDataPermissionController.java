package cn.iocoder.yudao.module.system.controller.admin.bioai;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.system.controller.admin.bioai.vo.BioAiDeptPermissionRespVO;
import cn.iocoder.yudao.module.system.api.permission.dto.DeptDataPermissionRespDTO;
import cn.iocoder.yudao.module.system.service.permission.PermissionService;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

import cn.iocoder.yudao.framework.security.core.LoginUser;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * Bio-AI 数据权限 Controller
 * 提供给 Python bio-ai-service 调用，获取当前用户的部门数据权限范围
 *
 * @author bio-ai
 */
@Tag(name = "管理后台 - Bio-AI 数据权限")
@RestController
@RequestMapping("/system/bio-ai/data-permission")
@Validated
@Slf4j
public class BioAiDataPermissionController {

    @Resource
    private PermissionService permissionService;

    @Resource
    private AdminUserService userService;

    @GetMapping("/dept-ids")
    @Operation(summary = "获取当前用户的部门数据权限范围", description = "供 Bio-AI Python 服务调用，用于 Text2SQL 行级权限注入")
    public CommonResult<BioAiDeptPermissionRespVO> getDeptPermission(
            @RequestParam(value = "datasourceId", required = false) Long datasourceId) {
        // 1. 获取当前登录用户
        LoginUser loginUser = SecurityFrameworkUtils.getLoginUser();
        Long userId = loginUser.getId();
        Long tenantId = loginUser.getTenantId();

        // 2. 获取用户部门数据权限
        DeptDataPermissionRespDTO deptPermission = permissionService.getDeptDataPermission(userId);

        // 3. 构建响应
        BioAiDeptPermissionRespVO respVO = new BioAiDeptPermissionRespVO();
        respVO.setTenantId(tenantId);
        respVO.setUserId(userId);

        // 获取用户所属部门
        Long userDeptId = userService.getUser(userId).getDeptId();
        respVO.setDeptId(userDeptId);

        // 判断是否为管理员（all=true 表示可查看全部数据）
        boolean isAdmin = Boolean.TRUE.equals(deptPermission.getAll());
        respVO.setIsAdmin(isAdmin);

        if (isAdmin) {
            // 管理员不需要 deptIds 过滤，但仍限定在本租户
            respVO.setDeptIds(java.util.Collections.emptyList());
        } else {
            // 普通用户返回可访问的部门 ID 列表
            respVO.setDeptIds(new java.util.ArrayList<>(deptPermission.getDeptIds()));
        }

        log.info("[getDeptPermission] userId={}, tenantId={}, isAdmin={}, deptIds.size={}",
                userId, tenantId, isAdmin, respVO.getDeptIds().size());

        return success(respVO);
    }
}
