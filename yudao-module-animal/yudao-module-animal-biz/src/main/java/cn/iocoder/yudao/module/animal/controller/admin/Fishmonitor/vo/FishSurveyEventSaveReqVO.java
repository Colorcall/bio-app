package cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import javax.validation.constraints.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsEarlyResourceBDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsMarkRecapDDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsSonarCDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsAdultCatchADO;

@Schema(description = "管理后台 - 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）新增/修改 Request VO")
@Data
public class FishSurveyEventSaveReqVO {

    @Schema(description = "调查活动ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "10026")
    private Long id;

    @Schema(description = "调查活动编号")
    private String surveyCode;

    @Schema(description = "调查类型：渔获物/早期资源/声呐/标记重捕", example = "2")
    private String surveyType;

    @Schema(description = "水体名称")
    private String waterBody;

    @Schema(description = "断面/样点名称", example = "芋艿")
    private String sectionName;

    @Schema(description = "日期")
    private LocalDate surveyDate;

    @Schema(description = "开始时间")
    private LocalTime timeStart;

    @Schema(description = "观测人员")
    private String observers;

    @Schema(description = "纬度")
    private BigDecimal gpsLat;

    @Schema(description = "经度")
    private BigDecimal gpsLon;

    @Schema(description = "海拔(m)")
    private BigDecimal altitudeM;

    @Schema(description = "天气")
    private String weather;

    @Schema(description = "水温(℃)")
    private BigDecimal waterTempC;

    @Schema(description = "pH值")
    private BigDecimal phValue;

    @Schema(description = "溶氧量(mg/L)")
    private BigDecimal doValue;

    @Schema(description = "透明度(cm)")
    private BigDecimal transparencyCm;

    @Schema(description = "电导率(µs/cm)")
    private BigDecimal conductivityUsCm;

    @Schema(description = "底质类型", example = "2")
    private String substrateType;

    @Schema(description = "生境/干扰描述")
    private String habitatDesc;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "附件URLs(逗号分隔)")
    private String attachmentUrls;

    @Schema(description = "鱼类监测-早期资源（鱼卵仔鱼，表B）列表")
    private List<ObsEarlyResourceBDO> obsEarlyResourceBs;

    @Schema(description = "鱼类监测-标记重捕（表D）列表")
    private List<ObsMarkRecapDDO> obsMarkRecapDs;

    @Schema(description = "鱼类监测-声呐探测（表C）列表")
    private List<ObsSonarCDO> obsSonarCs;

    @Schema(description = "鱼类监测-渔获物与生物学测量（表A）列表")
    private List<ObsAdultCatchADO> obsAdultCatchAs;

}