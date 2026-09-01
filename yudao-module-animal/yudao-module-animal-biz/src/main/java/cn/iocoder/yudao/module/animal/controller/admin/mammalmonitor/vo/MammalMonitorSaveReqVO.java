package cn.iocoder.yudao.module.animal.controller.admin.mammalmonitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import javax.validation.constraints.*;
import java.time.LocalDateTime;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MonitorRecordSpeciesDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalCameraTrapDO;

@Schema(description = "管理后台 - 兽类监测新增/修改 Request VO")
@Data
public class MammalMonitorSaveReqVO {

    @Schema(description = "监测记录ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "23876")
    private Long id;

    @Schema(description = "记录编号", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "记录编号不能为空")
    private String recordCode;

    @Schema(description = "调查类型(样线调查/红外相机)")
    private String surveyType;

    @Schema(description = "调查日期时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "调查日期时间不能为空")
    private LocalDateTime surveyDate;

    @Schema(description = "记录人")
    private String noteTaker;

    @Schema(description = "调查地点名称")
    private String surveyLocation;

    @Schema(description = "样线编号")
    private String sampleLinenumber;

    @Schema(description = "样线起点经纬度")
    private String longitudeLatitudeStartingPointSpline;

    @Schema(description = "样线终点经纬度")
    private String longitudeLatitudeSampleLineStop;

    @Schema(description = "监测区域/栅格")
    private String monitoringArea;

    @Schema(description = "栖息生境")
    private String habitat;

    @Schema(description = "天气")
    private String weather;

    @Schema(description = "备注")
    private String notes;

    @Schema(description = "附件URLs(逗号分隔)")
    private String attachmentUrls;

    @Schema(description = "兽类监测记录-物种明细列表")
    private List<MonitorRecordSpeciesDO> monitorRecordSpeciess;

    @Schema(description = "兽类监测-红外相机记录列表")
    private List<MammalCameraTrapDO> mammalCameraTraps;

}