package cn.iocoder.yudao.module.plant.controller.admin.task.vo.task;

import cn.iocoder.yudao.framework.excel.core.annotations.DictFormat;
import cn.iocoder.yudao.framework.excel.core.convert.DictConvert;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 植物监测任务 Excel VO
 */
@Data
public class PlantMonitorTaskExcelVO {

    @ExcelProperty("编号")
    private Long id;

    @ExcelProperty("名称")
    private String name;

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

    @ExcelProperty("监测频率(天)")
    private Integer frequency;

    @ExcelProperty("计划开始时间")
    private LocalDateTime startTime;

    @ExcelProperty("计划结束时间")
    private LocalDateTime endTime;

    @ExcelProperty(value = "状态", converter = DictConvert.class)
    @DictFormat("plant_monitor_task_status") // 对应字典类型
    private Integer status;

    @ExcelProperty("负责人ID")
    private Long managerId;
    
    @ExcelProperty("负责人名称")
    private String managerName;

    @ExcelProperty("执行人ID列表")
    private String executorIds;

    @ExcelProperty("备注")
    private String remark;

    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

}
