package cn.iocoder.yudao.module.portal.biz.controller.admin.carousel.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 轮播图保存 Request VO
 *
 * @author 曾祥军
 */
@Schema(description = "管理后台 - 轮播图保存 Request VO")
@Data
public class PortalCarouselSaveReqVO {

    @Schema(description = "ID（更新时需要）", example = "1")
    private Long id;

    @Schema(description = "类型", required = true, example = "banner")
    @NotBlank(message = "类型不能为空")
    private String type;

    @Schema(description = "图片备注（可选）", example = "森林景观图")
    private String description;

    @Schema(description = "图片URL", example = "/upload/banner1.jpg")
    private String imageUrl;

    @Schema(description = "跳转链接", example = "/news/1")
    private String linkUrl;

    @Schema(description = "状态：0-禁用,1-启用", example = "1")
    @NotNull(message = "状态不能为空")
    private Integer status;

    @Schema(description = "排序", example = "100")
    private Integer sort;

}
