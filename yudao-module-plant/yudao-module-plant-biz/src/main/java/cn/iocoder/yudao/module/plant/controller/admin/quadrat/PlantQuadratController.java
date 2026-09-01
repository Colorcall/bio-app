package cn.iocoder.yudao.module.plant.controller.admin.quadrat;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.*;
import cn.iocoder.yudao.module.plant.convert.quadrat.PlantQuadratConvert;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO;
import cn.iocoder.yudao.module.plant.service.quadrat.PlantQuadratService;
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
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 植物样方")
@RestController
@RequestMapping({"/admin-api/plant/quadrat", "/plant/quadrat"})
@Validated
public class PlantQuadratController {

    @Resource
    private PlantQuadratService quadratService;

    @PostMapping("/create")
    @Operation(summary = "创建植物样方")
    @PreAuthorize("@ss.hasPermission('plant:quadrat:create')")
    public CommonResult<Long> createQuadrat(@Valid @RequestBody PlantQuadratCreateReqVO createReqVO) {
        return success(quadratService.createQuadrat(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新植物样方")
    @PreAuthorize("@ss.hasPermission('plant:quadrat:update')")
    public CommonResult<Boolean> updateQuadrat(@Valid @RequestBody PlantQuadratUpdateReqVO updateReqVO) {
        quadratService.updateQuadrat(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除植物样方")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('plant:quadrat:delete')")
    public CommonResult<Boolean> deleteQuadrat(@RequestParam("id") Long id) {
        quadratService.deleteQuadrat(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得植物样方")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('plant:quadrat:query')")
    public CommonResult<PlantQuadratRespVO> getQuadrat(@RequestParam("id") Long id) {
        PlantQuadratDO quadrat = quadratService.getQuadrat(id);
        return success(PlantQuadratConvert.INSTANCE.convert(quadrat));
    }

    @GetMapping("/list")
    @Operation(summary = "获得植物样方列表")
    @Parameter(name = "ids", description = "编号列表", required = true, example = "1024,2048")
    @PreAuthorize("@ss.hasPermission('plant:quadrat:query')")
    public CommonResult<List<PlantQuadratRespVO>> getQuadratList(@RequestParam("ids") Collection<Long> ids) {
        List<PlantQuadratDO> list = quadratService.getQuadratList(ids);
        return success(PlantQuadratConvert.INSTANCE.convertList(list));
    }
    
    @GetMapping("/list-by-site")
    @Operation(summary = "获得指定监测点位的样方列表")
    @Parameter(name = "siteId", description = "监测点位编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('plant:quadrat:query')")
    public CommonResult<List<PlantQuadratRespVO>> getQuadratListBySiteId(@RequestParam("siteId") Long siteId) {
        List<PlantQuadratDO> list = quadratService.getQuadratListBySiteId(siteId);
        return success(PlantQuadratConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/next-code")
    @Operation(summary = "获得下一个样方编号")
    @PreAuthorize("@ss.hasPermission('plant:quadrat:query')")
    public CommonResult<Map<String, String>> getNextQuadratCode(@RequestParam("prefix") String prefix,
                                                                @RequestParam("type") Integer type) {
        return success(quadratService.getNextQuadratCode(prefix, type));
    }

    @GetMapping("/page")
    @Operation(summary = "获得植物样方分页")
    @PreAuthorize("@ss.hasPermission('plant:quadrat:query')")
    public CommonResult<PageResult<PlantQuadratRespVO>> getQuadratPage(@Valid PlantQuadratPageReqVO pageVO) {
        PageResult<PlantQuadratDO> pageResult = quadratService.getQuadratPage(pageVO);
        return success(PlantQuadratConvert.INSTANCE.convertPage(pageResult));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出植物样方 Excel")
    @PreAuthorize("@ss.hasPermission('plant:quadrat:export')")
    // Operation log annotation removed due to missing dependency
    public void exportQuadratExcel(@Valid PlantQuadratExportReqVO exportReqVO,
              HttpServletResponse response) throws IOException {
        List<PlantQuadratDO> list = quadratService.getQuadratList(exportReqVO);
        // 导出 Excel
        List<PlantQuadratExcelVO> datas = PlantQuadratConvert.INSTANCE.convertList02(list);
        ExcelUtils.write(response, "植物样方.xls", "数据", PlantQuadratExcelVO.class, datas);
    }

}
