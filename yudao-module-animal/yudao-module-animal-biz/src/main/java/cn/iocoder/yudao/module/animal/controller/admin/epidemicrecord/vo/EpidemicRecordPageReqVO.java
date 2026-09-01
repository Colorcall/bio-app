package cn.iocoder.yudao.module.animal.controller.admin.epidemicrecord.vo;

import lombok.*;
import java.util.*;
import io.swagger.v3.oas.annotations.media.Schema;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import java.math.BigDecimal;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;
import java.time.LocalDate;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 疫源疫病监测记录分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class EpidemicRecordPageReqVO extends PageParam {

    @Schema(description = "关联的监测站ID", example = "23423")
    private Long stationId;

    @Schema(description = "日期")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] monitorDate;

    @Schema(description = "物种名称", example = "李四")
    private String speciesName;

    @Schema(description = "种群数量", example = "6753")
    private Integer populationCount;

    @Schema(description = "经度")
    private BigDecimal longitude;

    @Schema(description = "纬度")
    private BigDecimal latitude;

    @Schema(description = "生态特征")
    private String ecoFeatures;

    @Schema(description = "监测人")
    private String monitorUser;

    @Schema(description = "巡护路线（观测点）")
    private String patrolRoute;

    @Schema(description = "备注")
    private String notes;

    @Schema(description = "图片视频等附件")
    private String attachmentUrls;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

}