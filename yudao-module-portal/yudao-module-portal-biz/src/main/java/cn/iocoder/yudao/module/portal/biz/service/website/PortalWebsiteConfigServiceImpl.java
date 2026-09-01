package cn.iocoder.yudao.module.portal.biz.service.website;

import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.portal.biz.controller.admin.website.vo.PortalWebsiteConfigRespVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.website.vo.PortalWebsiteConfigSaveReqVO;
import cn.iocoder.yudao.module.portal.biz.dal.dataobject.website.PortalWebsiteConfigDO;
import cn.iocoder.yudao.module.portal.biz.dal.mysql.website.PortalWebsiteConfigMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import org.springframework.beans.factory.annotation.Autowired;

/**
 * 门户网站配置 Service 实现类
 *
 * @author 曾祥军
 */
@Service
@Validated
public class PortalWebsiteConfigServiceImpl implements PortalWebsiteConfigService {

    @Autowired
    private PortalWebsiteConfigMapper websiteConfigMapper;

    @Override
    public PortalWebsiteConfigRespVO getConfig() {
        Long tenantId = TenantContextHolder.getTenantId();
        PortalWebsiteConfigDO config = websiteConfigMapper.selectByTenantId(tenantId);
        return BeanUtils.toBean(config, PortalWebsiteConfigRespVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveConfig(PortalWebsiteConfigSaveReqVO saveReqVO) {
        Long tenantId = TenantContextHolder.getTenantId();
        
        // 查询当前租户是否已有配置
        PortalWebsiteConfigDO existingConfig = websiteConfigMapper.selectByTenantId(tenantId);
        
        if (existingConfig != null) {
            // 更新现有配置
            PortalWebsiteConfigDO updateConfig = BeanUtils.toBean(saveReqVO, PortalWebsiteConfigDO.class);
            updateConfig.setId(existingConfig.getId());
            updateConfig.setTenantId(tenantId);
            websiteConfigMapper.updateById(updateConfig);
        } else {
            // 创建新配置
            PortalWebsiteConfigDO newConfig = BeanUtils.toBean(saveReqVO, PortalWebsiteConfigDO.class);
            newConfig.setTenantId(tenantId);
            websiteConfigMapper.insert(newConfig);
        }
    }

}
