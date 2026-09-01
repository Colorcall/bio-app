package cn.iocoder.yudao.module.system.controller.admin.bioai;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.system.api.permission.dto.DeptDataPermissionRespDTO;
import cn.iocoder.yudao.module.system.controller.admin.bioai.vo.BioAiDeptPermissionRespVO;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.permission.PermissionService;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * {@link BioAiDataPermissionController} 的单元测试
 */
public class BioAiDataPermissionControllerTest extends BaseMockitoUnitTest {

    @InjectMocks
    private BioAiDataPermissionController controller;

    @Mock
    private PermissionService permissionService;

    @Mock
    private AdminUserService userService;

    @Test
    public void testGetDeptPermission_admin() {
        Long userId = 1L;
        Long tenantId = 2L;

        LoginUser loginUser = new LoginUser();
        loginUser.setId(userId);
        loginUser.setTenantId(tenantId);

        DeptDataPermissionRespDTO deptPerm = new DeptDataPermissionRespDTO();
        deptPerm.setAll(true);

        AdminUserDO userDO = new AdminUserDO();
        userDO.setId(userId);
        userDO.setDeptId(10L);

        try (MockedStatic<SecurityFrameworkUtils> mocked = mockStatic(SecurityFrameworkUtils.class)) {
            mocked.when(SecurityFrameworkUtils::getLoginUser).thenReturn(loginUser);
            when(permissionService.getDeptDataPermission(userId)).thenReturn(deptPerm);
            when(userService.getUser(userId)).thenReturn(userDO);

            CommonResult<BioAiDeptPermissionRespVO> result = controller.getDeptPermission(null);
            assertEquals(0, result.getCode());
            assertNotNull(result.getData());
            assertEquals(tenantId, result.getData().getTenantId());
            assertEquals(userId, result.getData().getUserId());
            assertEquals(10L, result.getData().getDeptId());
            assertTrue(result.getData().getIsAdmin());
            assertNotNull(result.getData().getDeptIds());
            assertTrue(result.getData().getDeptIds().isEmpty());
        }
    }

    @Test
    public void testGetDeptPermission_non_admin() {
        Long userId = 1L;
        Long tenantId = 2L;

        LoginUser loginUser = new LoginUser();
        loginUser.setId(userId);
        loginUser.setTenantId(tenantId);

        DeptDataPermissionRespDTO deptPerm = new DeptDataPermissionRespDTO();
        deptPerm.setAll(false);
        deptPerm.setDeptIds(new HashSet<>(Arrays.asList(11L, 22L)));

        AdminUserDO userDO = new AdminUserDO();
        userDO.setId(userId);
        userDO.setDeptId(10L);

        try (MockedStatic<SecurityFrameworkUtils> mocked = mockStatic(SecurityFrameworkUtils.class)) {
            mocked.when(SecurityFrameworkUtils::getLoginUser).thenReturn(loginUser);
            when(permissionService.getDeptDataPermission(userId)).thenReturn(deptPerm);
            when(userService.getUser(userId)).thenReturn(userDO);

            CommonResult<BioAiDeptPermissionRespVO> result = controller.getDeptPermission(null);
            assertEquals(0, result.getCode());
            assertNotNull(result.getData());
            assertEquals(tenantId, result.getData().getTenantId());
            assertEquals(userId, result.getData().getUserId());
            assertEquals(10L, result.getData().getDeptId());
            assertFalse(result.getData().getIsAdmin());
            assertNotNull(result.getData().getDeptIds());
            assertTrue(result.getData().getDeptIds().contains(11L));
            assertTrue(result.getData().getDeptIds().contains(22L));
        }
    }
}
