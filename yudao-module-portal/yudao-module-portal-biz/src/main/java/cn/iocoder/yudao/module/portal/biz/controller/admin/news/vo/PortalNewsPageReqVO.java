package cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

/**
 * 门户新闻分页查询 Request VO
 *
 * @author 曾祥军
 */
@Schema(description = "管理后台 - 门户新闻分页查询 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class PortalNewsPageReqVO extends PageParam {

    @Schema(description = "标题", example = "保护区新闻")
    private String title;

    @Schema(description = "状态：0-草稿 1-已发布 2-已下架", example = "1")
    private Integer status;

    @Schema(description = "分类", example = "保护动态")
    private String category;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

}
