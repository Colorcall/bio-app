package cn.iocoder.yudao.module.plant.controller.admin.species;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesHerbDO;
import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesHerbMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 草本层物种监测数据")
@RestController
@RequestMapping("/plant/monitor-species-herb")
@Validated
public class PlantMonitorSpeciesHerbController {

    @Resource
    private PlantMonitorSpeciesHerbMapper speciesHerbMapper;

    @GetMapping("/list")
    @Operation(summary = "根据监测记录ID获取草本层物种监测数据列表")
    @Parameter(name = "recordId", description = "监测记录ID", required = true, example = "1")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermission('plant:monitor-record:query')")
    public CommonResult<List<PlantMonitorSpeciesHerbDO>> listByRecordId(@RequestParam("recordId") Long recordId) {
        return success(speciesHerbMapper.selectListByRecordId(recordId));
    }
}
