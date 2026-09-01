package cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 门户新闻创建 Request VO
 *
 * @author 曾祥军
 */
@Schema(description = "管理后台 - 门户新闻创建 Request VO")
@Data
public class PortalNewsCreateReqVO {

    @Schema(description = "新闻标题", required = true, example = "保护区发现珍稀物种")
    @NotBlank(message = "新闻标题不能为空")
    @Size(max = 200, message = "标题长度不能超过200个字符")
    private String title;

    @Schema(description = "摘要", example = "近日，我保护区工作人员...")
    @Size(max = 500, message = "摘要长度不能超过500个字符")
    private String summary;

    @Schema(description = "正文内容（HTML）", required = true)
    @NotBlank(message = "新闻内容不能为空")
    private String content;

    @Schema(description = "封面图片URL", example = "https://example.com/image.jpg")
    private String coverImage;

    @Schema(description = "作者", example = "张三")
    private String author;

    @Schema(description = "分类", example = "保护动态")
    private String category;

    @Schema(description = "标签（JSON数组）", example = "[\"珍稀物种\",\"保护\"]")
    private String tags;

    @Schema(description = "排序号", example = "10")
    private Integer sort;

}
