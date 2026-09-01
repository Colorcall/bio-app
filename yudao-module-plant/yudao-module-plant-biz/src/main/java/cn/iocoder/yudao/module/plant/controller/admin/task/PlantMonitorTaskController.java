package cn.iocoder.yudao.module.plant.controller.admin.task;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.plant.controller.admin.task.vo.task.*;
import cn.iocoder.yudao.module.plant.convert.task.PlantMonitorTaskConvert;
import cn.iocoder.yudao.module.plant.dal.dataobject.task.PlantMonitorTaskDO;
import cn.iocoder.yudao.module.plant.service.task.PlantMonitorTaskService;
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

@Tag(name = "管理后台 - 植物监测任务")
@RestController
@RequestMapping("/plant/monitor-task")
@Validated
public class PlantMonitorTaskController {

    @Resource
    private PlantMonitorTaskService taskService;

    @PostMapping("/create")
    @Operation(summary = "创建植物监测任务")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task:create')")
    public CommonResult<Long> createTask(@Valid @RequestBody PlantMonitorTaskCreateReqVO createReqVO) {
        return success(taskService.createTask(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新植物监测任务")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task:update')")
    public CommonResult<Boolean> updateTask(@Valid @RequestBody PlantMonitorTaskUpdateReqVO updateReqVO) {
        taskService.updateTask(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除植物监测任务")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('plant:monitor-task:delete')")
    public CommonResult<Boolean> deleteTask(@RequestParam("id") Long id) {
        taskService.deleteTask(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得植物监测任务")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task:query')")
    public CommonResult<PlantMonitorTaskRespVO> getTask(@RequestParam("id") Long id) {
        PlantMonitorTaskDO task = taskService.getTask(id);
        return success(PlantMonitorTaskConvert.INSTANCE.convert(task));
    }

    @GetMapping("/list")
    @Operation(summary = "获得植物监测任务列表")
    @Parameter(name = "ids", description = "编号列表", required = true, example = "1024,2048")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task:query')")
    public CommonResult<List<PlantMonitorTaskRespVO>> getTaskList(@RequestParam("ids") Collection<Long> ids) {
        List<PlantMonitorTaskDO> list = taskService.getTaskList(ids);
        return success(PlantMonitorTaskConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/page")
    @Operation(summary = "获得植物监测任务分页")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task:query')")
    public CommonResult<PageResult<PlantMonitorTaskRespVO>> getTaskPage(@Valid PlantMonitorTaskPageReqVO pageVO) {
        PageResult<PlantMonitorTaskDO> pageResult = taskService.getTaskPage(pageVO);
        return success(PlantMonitorTaskConvert.INSTANCE.convertPage(pageResult));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出植物监测任务 Excel")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task:export')")
    public void exportTaskExcel(@Valid PlantMonitorTaskExportReqVO exportReqVO,
              HttpServletResponse response) throws IOException {
        List<PlantMonitorTaskDO> list = taskService.getTaskList(exportReqVO);
        // 导出 Excel
        List<PlantMonitorTaskExcelVO> datas = PlantMonitorTaskConvert.INSTANCE.convertList02(list);
        ExcelUtils.write(response, "植物监测任务.xls", "数据", PlantMonitorTaskExcelVO.class, datas);
    }
    
    @GetMapping("/list-in-progress")
    @Operation(summary = "获得进行中的植物监测任务列表")
    @Parameter(name = "type", description = "监测类型", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task:query')")
    public CommonResult<List<PlantMonitorTaskRespVO>> getInProgressTaskList(@RequestParam("type") Integer type) {
        List<PlantMonitorTaskDO> list = taskService.getInProgressTaskList(type);
        return success(PlantMonitorTaskConvert.INSTANCE.convertList(list));
    }
    
    @PutMapping("/update-status")
    @Operation(summary = "更新植物监测任务状态")
    @PreAuthorize("@ss.hasPermission('plant:monitor-task:update')")
    public CommonResult<Boolean> updateTaskStatus(@RequestParam("id") Long id, @RequestParam("status") Integer status) {
        taskService.updateTaskStatus(id, status);
        return success(true);
    }

}
