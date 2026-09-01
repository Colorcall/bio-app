package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import cn.iocoder.yudao.framework.excel.core.annotations.DictFormat;
import cn.iocoder.yudao.framework.excel.core.convert.DictConvert;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 植物监测记录 Excel VO
 */
@Data
public class PlantMonitorRecordExcelVO {

    @ExcelProperty("编号")
    private Long id;

    @ExcelProperty(value = "监测类型", converter = DictConvert.class)
    @DictFormat("plant_monitor_type") // 对应字典类型
    private Integer type;

    @ExcelProperty("监测点位ID")
    private Long siteId;
    
    @ExcelProperty("监测点位名称")
    private String siteName;

    @ExcelProperty("样方ID")
    private Long quadratId;
    
    @ExcelProperty("样方名称")
    private String quadratName;

    @ExcelProperty("地点名称")
    private String placeName;

    @ExcelProperty("样地编号")
    private String placeCode;

    @ExcelProperty("样方编号")
    private String quadratCode;

    @ExcelProperty("样方长×宽")
    private String quadratSize;

    @ExcelProperty("样地面积")
    private String plotArea;

    @ExcelProperty("经度")
    private String longitude;

    @ExcelProperty("纬度")
    private String latitude;

    @ExcelProperty("海拔")
    private String altitude;

    @ExcelProperty("天气")
    private String weather;

    @ExcelProperty("植物ID")
    private Long plantId;
    
    @ExcelProperty("植物名称")
    private String plantName;
    
    @ExcelProperty("植物学名")
    private String scientificName;

    @ExcelProperty("监测时间")
    private LocalDateTime monitorTime;

    @ExcelProperty("模板ID")
    private Long templateId;
    
    @ExcelProperty("模板名称")
    private String templateName;

    @ExcelProperty("监测数据")
    private String monitorData;

    @ExcelProperty("任务ID")
    private Long taskId;
    
    @ExcelProperty("任务名称")
    private String taskName;

    @ExcelProperty("任务记录ID")
    private Long taskRecordId;

    @ExcelProperty("监测人员ID")
    private Long monitorUserId;
    
    @ExcelProperty("监测人员名称")
    private String monitorUserName;

    @ExcelProperty("备注")
    private String remark;

    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

}
