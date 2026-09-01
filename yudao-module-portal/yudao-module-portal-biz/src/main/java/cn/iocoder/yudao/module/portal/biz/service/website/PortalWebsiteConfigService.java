package cn.iocoder.yudao.module.portal.biz.service.website;

import cn.iocoder.yudao.module.portal.biz.controller.admin.website.vo.PortalWebsiteConfigRespVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.website.vo.PortalWebsiteConfigSaveReqVO;

import javax.validation.Valid;

/**
 * 门户网站配置 Service 接口
 *
 * @author 曾祥军
 */
public interface PortalWebsiteConfigService {

    /**
     * 获取当前租户的网站配置
     *
     * @return 网站配置
     */
    PortalWebsiteConfigRespVO getConfig();

    /**
     * 保存网站配置（创建或更新）
     *
     * @param saveReqVO 保存信息
     */
    void saveConfig(@Valid PortalWebsiteConfigSaveReqVO saveReqVO);

}
