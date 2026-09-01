package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.util.List;

/**
 * 监测记录附加数据 VO
 * 包含基础监测信息和物种数据，用于从表落库
 */
@Data
public class PlantMonitorRecordMonitorDataVO {

    // ========== 基础监测信息 ==========
    @Schema(description = "地点名称", example = "东北林业大学实验林场")
    private String placeName;
    
    @Schema(description = "样地编号", example = "STUDY-SITE-001")
    private String placeCode;
    
    @Schema(description = "样方编号", example = "QUAD001")
    private String quadratCode;
    
    @Schema(description = "样方尺寸", example = "20m×20m")
    private String quadratSize;

    @Schema(description = "样地面积", example = "400m²")
    private String plotArea;
    
    @Schema(description = "经度", example = "126.647")
    private String longitude;
    
    @Schema(description = "纬度", example = "45.757") 
    private String latitude;
    
    @Schema(description = "海拔(m)", example = "150.5")
    private String altitude;
    
    @Schema(description = "调查人员", example = "张三,李四")
    private String monitor_user;
    
    @Schema(description = "天气情况", example = "晴朗")
    private String weather;
    
    @Schema(description = "调查日期")
    private String monitorTime;
    
    @Schema(description = "备注", example = "监测顺利，天气良好")
    private String remark;
    
    @Schema(description = "样方照片路径", example = "/upload/images/quadrat001.jpg")
    private String samplePhoto;

    // ========== 物种数据 ==========
    @Schema(description = "物种数据列表")
    private List<PlantMonitorSpeciesItemVO> speciesData;
}
