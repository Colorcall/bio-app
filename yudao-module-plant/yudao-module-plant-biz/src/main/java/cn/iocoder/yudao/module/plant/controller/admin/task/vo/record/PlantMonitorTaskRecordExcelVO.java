package cn.iocoder.yudao.module.plant.controller.admin.task.vo.record;

import cn.iocoder.yudao.framework.excel.core.annotations.DictFormat;
import cn.iocoder.yudao.framework.excel.core.convert.DictConvert;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 植物监测任务执行记录 Excel VO
 */
@Data
public class PlantMonitorTaskRecordExcelVO {

    @ExcelProperty("编号")
    private Long id;

    @ExcelProperty("任务ID")
    private Long taskId;
    
    @ExcelProperty("任务名称")
    private String taskName;

    @ExcelProperty(value = "状态", converter = DictConvert.class)
    @DictFormat("plant_monitor_task_record_status") // 对应字典类型
    private Integer status;

    @ExcelProperty("执行人ID")
    private Long executorId;
    
    @ExcelProperty("执行人名称")
    private String executorName;

    @ExcelProperty("执行时间")
    private LocalDateTime executeTime;

    @ExcelProperty("完成时间")
    private LocalDateTime completeTime;

    @ExcelProperty("备注")
    private String remark;

    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

}
