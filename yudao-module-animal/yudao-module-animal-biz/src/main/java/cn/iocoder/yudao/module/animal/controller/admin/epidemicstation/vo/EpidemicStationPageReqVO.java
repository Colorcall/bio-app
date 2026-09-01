package cn.iocoder.yudao.module.animal.controller.admin.epidemicstation.vo;

import lombok.*;
import java.util.*;
import io.swagger.v3.oas.annotations.media.Schema;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 疫源疫病监测站信息分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class EpidemicStationPageReqVO extends PageParam {

    @Schema(description = "所属管理单位", example = "10068")
    private Long deptId;

    @Schema(description = "监测站名称(如：海吉管理站)", example = "张三")
    private String stationName;

    @Schema(description = "监测站级别")
    private String stationLevel;

    @Schema(description = "负责人")
    private String principal;

    @Schema(description = "联系电话")
    private String contactPhone;

    @Schema(description = "备注")
    private String notes;

    @Schema(description = "图片视频等附件")
    private String attachmentUrls;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

}