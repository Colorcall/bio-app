package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

/**
 * 植物监测记录 Base VO - 完整重构版本
 * 采用关系型数据库设计，物种数据通过独立的从表管理
 * 提供给添加、修改、详细的子 VO 使用
 */
@Data
public class PlantMonitorRecordBaseVO {

    @Schema(description = "监测点位ID（创建时可为空；将基于 monitorData 自动创建并回填）", example = "1024")
    private Long siteId;

    @Schema(description = "样方ID（创建时可为空；将基于 monitorData 自动创建并回填）", example = "2048")
    private Long quadratId;

    // ========== 基础信息（对应主表列） ==========
    @Schema(description = "地点名称", example = "阳明山监测点")
    private String placeName;

    @Schema(description = "样地编号", example = "SITE-001")
    private String placeCode;

    @Schema(description = "样方编号", example = "QUAD-01")
    private String quadratCode;

    @Schema(description = "样方大小(长×宽)", example = "20×20")
    private String quadratSize;

    @Schema(description = "样地面积", example = "400m²")
    private String plotArea;

    @Schema(description = "经度", example = "116.4074")
    private String longitude;

    @Schema(description = "纬度", example = "39.9042")
    private String latitude;

    @Schema(description = "海拔(m)", example = "50.0")
    private String altitude;

    @Schema(description = "监测类型：1-乔木层，2-灌木层，3-草本层", required = true, example = "1")
    @NotNull(message = "监测类型不能为空")
    private Integer type;

    @Schema(description = "监测时间", required = true)
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", shape = JsonFormat.Shape.STRING)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @NotNull(message = "监测时间不能为空")
    private LocalDateTime monitorTime;

    @Schema(description = "天气情况", example = "晴朗")
    private String weather;

    @Schema(description = "监测人员（逗号分隔）", required = true, example = "张三,李四")
    @NotNull(message = "监测人员不能为空")
    private String monitorUser;

    @Schema(description = "样方照片路径", example = "/upload/images/quadrat001.jpg")
    private String samplePhoto;

    @Schema(description = "备注", example = "监测顺利，天气良好")
    private String remark;
    
    @Schema(description = "监测数据（JSON格式存储基础信息和物种数据）")
    private String monitorData;

}
