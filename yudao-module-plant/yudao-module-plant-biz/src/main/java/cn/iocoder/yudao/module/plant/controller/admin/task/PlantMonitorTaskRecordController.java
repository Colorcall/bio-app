package cn.iocoder.yudao.module.plant.controller.admin.task;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.plant.controller.admin.task.vo.record.*;
import cn.iocoder.yudao.module.plant.convert.task.PlantMonitorTaskRecordConvert;
import cn.iocoder.yudao.module.plant.dal.dataobject.task.PlantMonitorTaskRecordDO;
import cn.iocoder.yudao.module.plant.service.task.PlantMonitorTaskRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.Collection;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 植物监测任务执行记录")
@RestController
@RequestMapping("/plant/monitor-task-record")
@Validated
public class PlantMonitorTaskRecordController {

    @Resource
    private PlantMonitorTaskRecordService taskRecordService;

    @PostMapping("/create")
    @Operation(summary = "创建植物监测任务执行记录")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task-record:create')")
    public CommonResult<Long> createTaskRecord(@Valid @RequestBody PlantMonitorTaskRecordCreateReqVO createReqVO) {
        return success(taskRecordService.createTaskRecord(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新植物监测任务执行记录")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task-record:update')")
    public CommonResult<Boolean> updateTaskRecord(@Valid @RequestBody PlantMonitorTaskRecordUpdateReqVO updateReqVO) {
        taskRecordService.updateTaskRecord(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除植物监测任务执行记录")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('plant:monitor-task-record:delete')")
    public CommonResult<Boolean> deleteTaskRecord(@RequestParam("id") Long id) {
        taskRecordService.deleteTaskRecord(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得植物监测任务执行记录")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task-record:query')")
    public CommonResult<PlantMonitorTaskRecordRespVO> getTaskRecord(@RequestParam("id") Long id) {
        PlantMonitorTaskRecordDO taskRecord = taskRecordService.getTaskRecord(id);
        return success(PlantMonitorTaskRecordConvert.INSTANCE.convert(taskRecord));
    }

    @GetMapping("/list")
    @Operation(summary = "获得植物监测任务执行记录列表")
    @Parameter(name = "ids", description = "编号列表", required = true, example = "1024,2048")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task-record:query')")
    public CommonResult<List<PlantMonitorTaskRecordRespVO>> getTaskRecordList(@RequestParam("ids") Collection<Long> ids) {
        List<PlantMonitorTaskRecordDO> list = taskRecordService.getTaskRecordList(ids);
        return success(PlantMonitorTaskRecordConvert.INSTANCE.convertList(list));
    }
    
    @GetMapping("/list-by-task")
    @Operation(summary = "获得指定任务的执行记录列表")
    @Parameter(name = "taskId", description = "任务编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task-record:query')")
    public CommonResult<List<PlantMonitorTaskRecordRespVO>> getTaskRecordListByTaskId(@RequestParam("taskId") Long taskId) {
        List<PlantMonitorTaskRecordDO> list = taskRecordService.getTaskRecordListByTaskId(taskId);
        return success(PlantMonitorTaskRecordConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/page")
    @Operation(summary = "获得植物监测任务执行记录分页")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task-record:query')")
    public CommonResult<PageResult<PlantMonitorTaskRecordRespVO>> getTaskRecordPage(@Valid PlantMonitorTaskRecordPageReqVO pageVO) {
        PageResult<PlantMonitorTaskRecordDO> pageResult = taskRecordService.getTaskRecordPage(pageVO);
        return success(PlantMonitorTaskRecordConvert.INSTANCE.convertPage(pageResult));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出植物监测任务执行记录 Excel")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task-record:export')")
    public void exportTaskRecordExcel(@Valid PlantMonitorTaskRecordExportReqVO exportReqVO,
              HttpServletResponse response) throws IOException {
        List<PlantMonitorTaskRecordDO> list = taskRecordService.getTaskRecordList(exportReqVO);
        // 导出 Excel
        List<PlantMonitorTaskRecordExcelVO> datas = PlantMonitorTaskRecordConvert.INSTANCE.convertList02(list);
        ExcelUtils.write(response, "植物监测任务执行记录.xls", "数据", PlantMonitorTaskRecordExcelVO.class, datas);
    }

    @PutMapping("/complete")
    @Operation(summary = "完成植物监测任务执行记录")
    @Parameter(name = "id", description = "编号", required = true)
    @Parameter(name = "resultData", description = "执行结果数据", required = false)
    @PreAuthorize("@ss.hasPermission('plant:monitor-task-record:update')")
    public CommonResult<Boolean> completeTaskRecord(@RequestParam("id") Long id, 
                                                 @RequestParam(value = "resultData", required = false) String resultData) {
        taskRecordService.completeTaskRecord(id, resultData);
        return success(true);
    }

}
