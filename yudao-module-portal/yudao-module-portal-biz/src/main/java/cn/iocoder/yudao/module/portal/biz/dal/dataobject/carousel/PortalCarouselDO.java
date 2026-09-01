package cn.iocoder.yudao.module.portal.biz.dal.dataobject.carousel;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 轮播图 DO
 *
 * @author 曾祥军
 */
@TableName("portal_carousel")
@Data
@EqualsAndHashCode(callSuper = true)
public class PortalCarouselDO extends BaseDO {

    /**
     * ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 租户ID
     */
    private Long tenantId;

    /**
     * 类型：banner-轮播图,stat-统计卡片
     */
    private String type;

    /**
     * 图片URL
     */
    private String imageUrl;

    /**
     * 跳转链接
     */
    private String linkUrl;

    /**
     * 统计值（仅统计卡片使用）
     */
    private String value;

    /**
     * 描述
     */
    private String description;

    /**
     * 图标（仅统计卡片使用）
     */
    private String icon;

    /**
     * 图标颜色（仅统计卡片使用）
     */
    private String iconColor;

    /**
     * 状态：0-禁用,1-启用
     */
    private Integer status;

    /**
     * 排序（数字越大越靠前）
     */
    private Integer sort;

}
