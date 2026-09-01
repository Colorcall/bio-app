package cn.iocoder.yudao.module.env.controller.admin.station.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.time.LocalDate;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;
import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY;

@Schema(description = "管理后台 - 环境监测站点分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class EnvironmentalMonitoringStationPageReqVO extends PageParam {

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "站点名称", example = "北京环境监测站1号")
    private String name;

    @Schema(description = "监测站类型", example = "空气质量监测")
    private String stationType;

    @Schema(description = "位置", example = "北京市朝阳区")
    private String location;

    @Schema(description = "状态(0:停用 1:启用)", example = "1")
    private Integer status;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

    @Schema(description = "使用日期")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY)
    private LocalDate[] usageDate;

    // 手动添加 getter 方法以解决 Lombok 编译问题
    public String getName() {
        return name;
    }

    public Long getId() {
        return id;
    }

    public String getStationType() {
        return stationType;
    }

    public String getLocation() {
        return location;
    }

    public Integer getStatus() {
        return status;
    }

    public LocalDateTime[] getCreateTime() {
        return createTime;
    }

    public LocalDate[] getUsageDate() {
        return usageDate;
    }

}
