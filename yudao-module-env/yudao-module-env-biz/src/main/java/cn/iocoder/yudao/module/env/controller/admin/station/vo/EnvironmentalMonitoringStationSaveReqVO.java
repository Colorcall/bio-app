package cn.iocoder.yudao.module.env.controller.admin.station.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "管理后台 - 环境监测站点新增/修改 Request VO")
@Data
public class EnvironmentalMonitoringStationSaveReqVO {

    @Schema(description = "站点ID", example = "1")
    private Long id;

    @Schema(description = "站点名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "北京环境监测站1号")
    @NotEmpty(message = "站点名称不能为空")
    private String name;

    @Schema(description = "监测站类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "空气质量监测")
    @NotEmpty(message = "监测站类型不能为空")
    private String stationType;

    @Schema(description = "建设单位", example = "北京市朝阳区")
    private String location;

    @Schema(description = "维修次数", example = "2")
    private Integer maintenanceFrequency;

    @Schema(description = "使用日期", example = "2024-01-15")
    private LocalDate usageDate;

    @Schema(description = "附属物", example = "温度传感器、湿度传感器")
    private String attachment;

    @Schema(description = "经度", example = "116.4074")
    private BigDecimal longitude;

    @Schema(description = "纬度", example = "39.9042")
    private BigDecimal latitude;

    @Schema(description = "状态(0:停用 1:启用)", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "状态不能为空")
    private Integer status;

    @Schema(description = "备注", example = "主要监测PM2.5和PM10")
    private String remark;

    // 手动添加 getter 方法以解决 Lombok 编译问题
    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getStationType() {
        return stationType;
    }

    public String getLocation() {
        return location;
    }

    public Integer getMaintenanceFrequency() {
        return maintenanceFrequency;
    }

    public LocalDate getUsageDate() {
        return usageDate;
    }

    public String getAttachment() {
        return attachment;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public Integer getStatus() {
        return status;
    }

    public String getRemark() {
        return remark;
    }

}
