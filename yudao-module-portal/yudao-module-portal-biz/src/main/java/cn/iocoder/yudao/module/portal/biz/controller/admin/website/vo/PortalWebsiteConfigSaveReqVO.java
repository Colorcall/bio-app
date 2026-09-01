package cn.iocoder.yudao.module.portal.biz.controller.admin.website.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 门户网站配置保存 Request VO
 * 用于创建和更新
 *
 * @author 曾祥军
 */
@Schema(description = "管理后台 - 门户网站配置保存 Request VO")
@Data
public class PortalWebsiteConfigSaveReqVO {

    @Schema(description = "网站名称", required = true, example = "生物多样性保护区")
    @NotBlank(message = "网站名称不能为空")
    private String websiteName;

    @Schema(description = "网站Logo URL", example = "/upload/logo.png")
    private String websiteLogo;

    @Schema(description = "网站简介", example = "致力于生物多样性保护与研究")
    private String websiteDescription;

    @Schema(description = "首页Banner标题", example = "保护自然多样性，珍爱每一个物种")
    private String bannerTitle;

    @Schema(description = "首页Banner副标题", example = "探索我们受保护荒野区域的丰富生物多样性")
    private String bannerSubtitle;

    @Schema(description = "保护区简介（首页展示）", example = "成立于1985年，致力于保护本地物种")
    private String reserveIntro;

    @Schema(description = "保护区地址", example = "123 Nature Way, Wilderness County")
    private String reserveAddress;

    @Schema(description = "保护区信息背景图URL", example = "/upload/reserve-bg.jpg")
    private String reserveInfoBackgroundImage;

    @Schema(description = "关于我们详细内容", example = "我们的保护区覆盖5,000多公顷...")
    private String aboutContent;

    @Schema(description = "关于页面副标题", example = "国家级自然保护区 - 信息与访客指南")
    private String aboutSubtitle;

    @Schema(description = "关于页面背景图URL", example = "/upload/about-hero.jpg")
    private String aboutPageHeroImage;

    @Schema(description = "我们的使命", example = "通过保护、研究和教育来保护和维护生物多样性")
    private String mission;

    @Schema(description = "我们的愿景", example = "一个自然生态系统繁荣、生物多样性蓬勃发展、人类与自然和谐共处的世界")
    private String vision;

    @Schema(description = "我们的价值观", example = "保护、科学卓越、环境管理、公众教育和社区参与")
    private String coreValues;

    @Schema(description = "成立年份", example = "1985")
    private String establishmentYear;

    @Schema(description = "Footer简介", example = "致力于保护生物多样性，为后代激发保护意识。")
    private String footerIntro;

    @Schema(description = "联系邮箱", example = "info@reserve.org")
    private String contactEmail;

    @Schema(description = "联系电话", example = "(555) 123-4567")
    private String contactPhone;

    @Schema(description = "开放时间", example = "每日开放：上午8点 - 下午6点")
    private String openHours;

    @Schema(description = "版权文本", example = "© 2025 生物多样性保护区。保留所有权利。")
    private String copyrightText;

    // 首页统计卡片1配置
    @Schema(description = "统计卡片1标题", example = "物种总数")
    private String statCard1Title;

    @Schema(description = "统计卡片1描述", example = "450+ 在保护区记录在册")
    private String statCard1Description;

    @Schema(description = "统计卡片1图标", example = "leaf")
    private String statCard1Icon;

    @Schema(description = "统计卡片1图标颜色CSS类", example = "bg-[#637951] text-white")
    private String statCard1IconColor;

    @Schema(description = "统计卡片1背景图URL", example = "/upload/stat1.jpg")
    private String statCard1Image;

    // 首页统计卡片2配置
    @Schema(description = "统计卡片2标题", example = "保护面积")
    private String statCard2Title;

    @Schema(description = "统计卡片2描述", example = "2,500英亩 受保护的荒野")
    private String statCard2Description;

    @Schema(description = "统计卡片2图标", example = "trees")
    private String statCard2Icon;

    @Schema(description = "统计卡片2图标颜色CSS类", example = "bg-[#7BC5E3] text-[#1a3a1f]")
    private String statCard2IconColor;

    @Schema(description = "统计卡片2背景图URL", example = "/upload/stat2.jpg")
    private String statCard2Image;

    // 首页统计卡片3配置
    @Schema(description = "统计卡片3标题", example = "年访客量")
    private String statCard3Title;

    @Schema(description = "统计卡片3描述", example = "15,000+ 欢迎自然爱好者")
    private String statCard3Description;

    @Schema(description = "统计卡片3图标", example = "users")
    private String statCard3Icon;

    @Schema(description = "统计卡片3图标颜色CSS类", example = "bg-[#EEDC96] text-[#3d4a35]")
    private String statCard3IconColor;

    @Schema(description = "统计卡片3背景图URL", example = "/upload/stat3.jpg")
    private String statCard3Image;

    // 首页统计卡片4配置
    @Schema(description = "统计卡片4标题", example = "保护项目")
    private String statCard4Title;

    @Schema(description = "统计卡片4描述", example = "12个活跃 正在进行的研究计划")
    private String statCard4Description;

    @Schema(description = "统计卡片4图标", example = "shield")
    private String statCard4Icon;

    @Schema(description = "统计卡片4图标颜色CSS类", example = "bg-[#637951] text-white")
    private String statCard4IconColor;

    @Schema(description = "统计卡片4背景图URL", example = "/upload/stat4.jpg")
    private String statCard4Image;

}
