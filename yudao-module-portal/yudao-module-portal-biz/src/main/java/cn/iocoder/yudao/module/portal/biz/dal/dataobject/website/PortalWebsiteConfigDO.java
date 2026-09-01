package cn.iocoder.yudao.module.portal.biz.dal.dataobject.website;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 门户网站配置 DO
 *
 * @author 曾祥军
 */
@TableName("portal_website_config")
@Data
@EqualsAndHashCode(callSuper = true)
public class PortalWebsiteConfigDO extends BaseDO {

    /**
     * 配置ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 租户ID
     */
    private Long tenantId;

    /**
     * 网站名称
     */
    private String websiteName;

    /**
     * 网站Logo URL
     */
    private String websiteLogo;

    /**
     * 网站简介
     */
    private String websiteDescription;

    /**
     * 首页Banner标题
     */
    private String bannerTitle;

    /**
     * 首页Banner副标题
     */
    private String bannerSubtitle;

    /**
     * 保护区简介（首页展示）
     */
    private String reserveIntro;

    /**
     * 保护区地址
     */
    private String reserveAddress;

    /**
     * 保护区信息背景图URL
     */
    private String reserveInfoBackgroundImage;

    /**
     * 关于我们详细内容
     */
    private String aboutContent;

    /**
     * 关于页面副标题
     */
    private String aboutSubtitle;

    /**
     * 关于页面背景图URL
     */
    private String aboutPageHeroImage;

    /**
     * 我们的使命
     */
    private String mission;

    /**
     * 我们的愿景
     */
    private String vision;

    /**
     * 我们的价值观
     */
    private String coreValues;

    /**
     * 成立年份
     */
    private String establishmentYear;

    /**
     * Footer简介
     */
    private String footerIntro;

    /**
     * 联系邮箱
     */
    private String contactEmail;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 开放时间
     */
    private String openHours;

    /**
     * 版权文本
     */
    private String copyrightText;

    // ==================== 首页统计卡片配置 ====================
    
    /**
     * 统计卡片1标题
     */
    private String statCard1Title;

    /**
     * 统计卡片1描述
     */
    private String statCard1Description;

    /**
     * 统计卡片1图标
     */
    private String statCard1Icon;

    /**
     * 统计卡片1图标颜色CSS类
     */
    private String statCard1IconColor;

    /**
     * 统计卡片1背景图URL
     */
    private String statCard1Image;

    /**
     * 统计卡片2标题
     */
    private String statCard2Title;

    /**
     * 统计卡片2描述
     */
    private String statCard2Description;

    /**
     * 统计卡片2图标
     */
    private String statCard2Icon;

    /**
     * 统计卡片2图标颜色CSS类
     */
    private String statCard2IconColor;

    /**
     * 统计卡片2背景图URL
     */
    private String statCard2Image;

    /**
     * 统计卡片3标题
     */
    private String statCard3Title;

    /**
     * 统计卡片3描述
     */
    private String statCard3Description;

    /**
     * 统计卡片3图标
     */
    private String statCard3Icon;

    /**
     * 统计卡片3图标颜色CSS类
     */
    private String statCard3IconColor;

    /**
     * 统计卡片3背景图URL
     */
    private String statCard3Image;

    /**
     * 统计卡片4标题
     */
    private String statCard4Title;

    /**
     * 统计卡片4描述
     */
    private String statCard4Description;

    /**
     * 统计卡片4图标
     */
    private String statCard4Icon;

    /**
     * 统计卡片4图标颜色CSS类
     */
    private String statCard4IconColor;

    /**
     * 统计卡片4背景图URL
     */
    private String statCard4Image;

}
