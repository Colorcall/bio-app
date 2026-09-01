package cn.iocoder.yudao.module.plant.controller.admin.species;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesShrubDO;
import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesShrubMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 灌木层物种监测数据")
@RestController
@RequestMapping("/plant/monitor-species-shrub")
@Validated
public class PlantMonitorSpeciesShrubController {

    @Resource
    private PlantMonitorSpeciesShrubMapper speciesShrubMapper;

    @GetMapping("/list")
    @Operation(summary = "根据监测记录ID获取灌木层物种监测数据列表")
    @Parameter(name = "recordId", description = "监测记录ID", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:query')")
    public CommonResult<List<PlantMonitorSpeciesShrubDO>> listByRecordId(@RequestParam("recordId") Long recordId) {
        return success(speciesShrubMapper.selectListByRecordId(recordId));
    }
}
