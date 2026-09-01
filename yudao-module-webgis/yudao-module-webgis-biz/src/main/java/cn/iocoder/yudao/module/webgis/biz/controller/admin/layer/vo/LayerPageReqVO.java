package cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 图层分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class LayerPageReqVO extends PageParam {

    @Schema(description = "图层名称", example = "基础底图")
    private String name;

    @Schema(description = "图层类型", example = "feature")
    private String type;

    @Schema(description = "是否可见", example = "true")
    private Boolean visible;

    @Schema(description = "关联的数据源ID", example = "1")
    private Long datasourceId;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

}
