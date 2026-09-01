package cn.iocoder.yudao.module.bio.controller.admin.taxonomy;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.*;
import cn.iocoder.yudao.module.bio.convert.taxonomy.BioGenusConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy.BioGenusDO;
import cn.iocoder.yudao.module.bio.service.taxonomy.BioGenusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.Collection;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 生物属")
@RestController
@RequestMapping("/bio/taxonomy/genus")
@Validated
public class BioGenusController {

    @Autowired
    private BioGenusService genusService;

    @PostMapping("/create")
    @Operation(summary = "创建生物属")
    @PreAuthorize("@ss.hasPermission('bio:genus:create')")
    public CommonResult<Long> createGenus(@Valid @RequestBody BioGenusCreateReqVO createReqVO) {
        return success(genusService.createGenus(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新生物属")
    @PreAuthorize("@ss.hasPermission('bio:genus:update')")
    public CommonResult<Boolean> updateGenus(@Valid @RequestBody BioGenusUpdateReqVO updateReqVO) {
        genusService.updateGenus(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除生物属")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('bio:genus:delete')")
    public CommonResult<Boolean> deleteGenus(@RequestParam("id") Long id) {
        genusService.deleteGenus(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得生物属详情")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('bio:genus:query')")
    public CommonResult<BioGenusRespVO> getGenus(@RequestParam("id") Long id) {
        BioGenusDO genus = genusService.getGenus(id);
        return success(BioGenusConvert.INSTANCE.convert(genus));
    }

    @GetMapping("/list")
    @Operation(summary = "获得生物属列表")
    @PreAuthorize("@ss.hasPermission('bio:genus:query')")
    public CommonResult<List<BioGenusRespVO>> getGenusList() {
        List<BioGenusDO> list = genusService.getGenusList(new BioGenusExportReqVO()); // 使用空的导出条件获取全部列表
        return success(BioGenusConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/page")
    @Operation(summary = "获得生物属分页")
    @PreAuthorize("@ss.hasPermission('bio:genus:query')")
    public CommonResult<PageResult<BioGenusRespVO>> getGenusPage(@Valid BioGenusPageReqVO pageVO) {
        PageResult<BioGenusDO> pageResult = genusService.getGenusPage(pageVO);
        return success(BioGenusConvert.INSTANCE.convertPage(pageResult));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出生物属Excel")
    @PreAuthorize("@ss.hasPermission('bio:genus:export')")
    public void exportGenusExcel(@Valid BioGenusExportReqVO exportReqVO,
                               HttpServletResponse response) throws IOException {
        List<BioGenusDO> list = genusService.getGenusList(exportReqVO);
        // 导出 Excel
        List<BioGenusExcelVO> datas = BioGenusConvert.INSTANCE.convertList02(list);
        // 实现导出逻辑
        // ExcelUtils.write(response, "生物属.xls", "数据", BioGenusExcelVO.class, datas);
    }

}
