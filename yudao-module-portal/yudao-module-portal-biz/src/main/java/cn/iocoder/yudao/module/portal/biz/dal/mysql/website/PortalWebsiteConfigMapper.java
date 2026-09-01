package cn.iocoder.yudao.module.portal.biz.dal.mysql.website;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.portal.biz.dal.dataobject.website.PortalWebsiteConfigDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 门户网站配置 Mapper
 *
 * @author 曾祥军
 */
@Mapper
public interface PortalWebsiteConfigMapper extends BaseMapperX<PortalWebsiteConfigDO> {

    /**
     * 根据租户ID查询网站配置
     *
     * @param tenantId 租户ID
     * @return 网站配置
     */
    default PortalWebsiteConfigDO selectByTenantId(Long tenantId) {
        return selectOne(PortalWebsiteConfigDO::getTenantId, tenantId);
    }

}
