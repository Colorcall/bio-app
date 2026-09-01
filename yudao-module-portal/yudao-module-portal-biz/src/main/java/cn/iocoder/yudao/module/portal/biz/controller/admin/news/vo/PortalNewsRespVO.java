package cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 门户新闻 Response VO
 *
 * @author 曾祥军
 */
@Schema(description = "管理后台 - 门户新闻 Response VO")
@Data
public class PortalNewsRespVO {

    @Schema(description = "新闻ID", example = "1")
    private Long id;

    @Schema(description = "新闻标题", example = "保护区发现珍稀物种")
    private String title;

    @Schema(description = "摘要", example = "近日，我保护区工作人员...")
    private String summary;

    @Schema(description = "正文内容（HTML）")
    private String content;

    @Schema(description = "封面图片URL", example = "https://example.com/image.jpg")
    private String coverImage;

    @Schema(description = "作者", example = "张三")
    private String author;

    @Schema(description = "发布日期")
    private LocalDateTime publishDate;

    @Schema(description = "状态：0-草稿 1-已发布 2-已下架", example = "1")
    private Integer status;

    @Schema(description = "浏览次数", example = "100")
    private Integer viewCount;

    @Schema(description = "分类", example = "保护动态")
    private String category;

    @Schema(description = "标签（JSON数组）", example = "[\"珍稀物种\",\"保护\"]")
    private String tags;

    @Schema(description = "排序号", example = "10")
    private Integer sort;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

}
