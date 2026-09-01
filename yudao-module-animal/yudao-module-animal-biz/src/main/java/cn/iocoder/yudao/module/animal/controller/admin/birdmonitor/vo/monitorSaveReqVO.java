package cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import java.time.LocalDate;
import javax.validation.constraints.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.MeasurementDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.SurveyDetailDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.CameraTrapRecordDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.VoiceprintRecordDO;

@Schema(description = "管理后台 - 鸟类监测新增/修改 Request VO")
@Data
public class monitorSaveReqVO {

    @Schema(description = "观测事件ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "7259")
    private Long id;

    @Schema(description = "日期", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "日期不能为空")
    private LocalDate eventDate;

    @Schema(description = "观测/记录者")
    private String observer;

    @Schema(description = "地点名称", example = "芋艿")
    private String locationName;

    @Schema(description = "经度")
    private Double longitude;

    @Schema(description = "纬度")
    private Double latitude;

    @Schema(description = "海拔")
    private Double altitude;

    @Schema(description = "天气")
    private String weather;

    @Schema(description = "温度")
    private Double temperature;

    @Schema(description = "观测目标")
    private String observationGoal;

    @Schema(description = "观测方法")
    private String observationMethod;

    @Schema(description = "观测报告ID", example = "RPT-OBS-001")
    private String reportId;

    @Schema(description = "备注")
    private String notes;

    @Schema(description = "附件URLs(逗号分隔)")
    private String attachmentUrls;

    @Schema(description = "鸟类多样性观测-鸟体测量数据列表")
    private List<MeasurementDO> measurements;

    @Schema(description = "鸟类多样性观测-样点/样线/分区观测细节列表")
    private List<SurveyDetailDO> surveyDetails;

    @Schema(description = "鸟类多样性观测-红外相机记录列表")
    private List<CameraTrapRecordDO> cameraTrapRecords;

    @Schema(description = "鸟类多样性观测-声纹记录列表")
    private List<VoiceprintRecordDO> voiceprintRecords;

}