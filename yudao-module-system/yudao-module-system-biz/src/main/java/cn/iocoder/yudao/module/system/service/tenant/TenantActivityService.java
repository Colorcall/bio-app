package cn.iocoder.yudao.module.system.service.tenant;

import cn.iocoder.yudao.module.system.controller.admin.tenant.vo.activity.TenantActivityRespVO;

import java.util.List;

/**
 * 租户活动看板 Service 接口
 * <p>
 * 仅超级管理员（系统租户）可访问，用于查看各租户的最新动态
 */
public interface TenantActivityService {

    /**
     * 获取所有租户的活动概览列表
     *
     * @return 各租户活动概览
     */
    List<TenantActivityRespVO> getTenantActivityList();

    /**
     * 获取当前登录用户的租户活动概览
     *
     * @return 当前租户的活动详情
     */
    TenantActivityRespVO getMyTenantActivity();

    TenantActivityRespVO getTenantActivityDetail(Long tenantId);
}
