package cn.iocoder.yudao.module.animal.controller.admin.Reptilemonitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import javax.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.math.BigDecimal;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.CameraTrapCDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.ObsGeneralADO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.ObsRecaptureBDO;

@Schema(description = "管理后台 - 爬行动物监测-调查活动主表（A/B/C公共信息）新增/修改 Request VO")
@Data
public class ReptileSurveyEventSaveReqVO {

    @Schema(description = "调查活动ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "18882")
    private Long id;

    @Schema(description = "调查活动编号")
    private String surveyCode;

    @Schema(description = "调查类型：样线法/样方法/标记重捕/红外相机", example = "2")
    private String surveyType;

    @Schema(description = "观测样地名称", example = "赵六")
    private String siteName;

    @Schema(description = "样线/样方/陷阱编号")
    private String sampleCode;

    @Schema(description = "日期")
    private LocalDate surveyDate;

    @Schema(description = "开始时间")
    private LocalTime startTime;

    @Schema(description = "结束时间")
    private LocalTime endTime;

    @Schema(description = "观测人员")
    private String observers;

    @Schema(description = "记录人员")
    private String recorder;

    @Schema(description = "起始点/中心点 纬度")
    private BigDecimal gpsStartLat;

    @Schema(description = "起始点/中心点 经度")
    private BigDecimal gpsStartLon;

    @Schema(description = "终点 纬度(样线法)")
    private BigDecimal gpsEndLat;

    @Schema(description = "终点 经度(样线法)")
    private BigDecimal gpsEndLon;

    @Schema(description = "样线长度(m)")
    private BigDecimal transectLengthM;

    @Schema(description = "样线宽度(m)")
    private BigDecimal transectWidthM;

    @Schema(description = "海拔(m)")
    private BigDecimal altitudeM;

    @Schema(description = "天气状况")
    private String weather;

    @Schema(description = "气温(℃)")
    private BigDecimal airTempC;

    @Schema(description = "风力")
    private String windLevel;

    @Schema(description = "人为干扰类型和程度")
    private String disturbance;

    @Schema(description = "水温(℃)")
    private BigDecimal waterTempC;

    @Schema(description = "pH值")
    private BigDecimal waterPh;

    @Schema(description = "水深(m)")
    private BigDecimal waterDepthM;

    @Schema(description = "岸边植被类型")
    private String shoreVeg;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "附件URLs(逗号分隔)")
    private String attachmentUrls;

    @Schema(description = "爬行动物监测-红外相机记录（表C）列表")
    private List<CameraTrapCDO> cameraTrapCs;

    @Schema(description = "爬行动物监测-常规观测记录（表A）列表")
    private List<ObsGeneralADO> obsGeneralAs;

    @Schema(description = "爬行动物监测-标记重捕记录（表B）列表")
    private List<ObsRecaptureBDO> obsRecaptureBs;

}