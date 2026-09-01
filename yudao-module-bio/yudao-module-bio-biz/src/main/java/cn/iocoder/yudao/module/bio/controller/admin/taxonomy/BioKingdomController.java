package cn.iocoder.yudao.module.bio.controller.admin.taxonomy;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomUpdateReqVO;
import cn.iocoder.yudao.module.bio.convert.taxonomy.BioKingdomConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy.BioKingdomDO;
import cn.iocoder.yudao.module.bio.service.taxonomy.BioKingdomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.Collection;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 生物界")
@RestController
@RequestMapping("/bio/taxonomy/kingdom")
@Validated
public class BioKingdomController {

    @Resource
    private BioKingdomService kingdomService;

    @PostMapping("/create")
    @Operation(summary = "创建生物界")
    @PreAuthorize("@ss.hasPermission('bio:kingdom:create')")
    public CommonResult<Long> createKingdom(@Valid @RequestBody BioKingdomCreateReqVO createReqVO) {
        return success(kingdomService.createKingdom(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新生物界")
    @PreAuthorize("@ss.hasPermission('bio:kingdom:update')")
    public CommonResult<Boolean> updateKingdom(@Valid @RequestBody BioKingdomUpdateReqVO updateReqVO) {
        kingdomService.updateKingdom(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除生物界")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('bio:kingdom:delete')")
    public CommonResult<Boolean> deleteKingdom(@RequestParam("id") Long id) {
        kingdomService.deleteKingdom(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得生物界")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('bio:kingdom:query')")
    public CommonResult<BioKingdomRespVO> getKingdom(@RequestParam("id") Long id) {
        BioKingdomDO kingdom = kingdomService.getKingdom(id);
        return success(BioKingdomConvert.INSTANCE.convert(kingdom));
    }

    @GetMapping("/list")
    @Operation(summary = "获得生物界列表")
    @Parameter(name = "ids", description = "编号列表", required = true, example = "1024,2048")
    @PreAuthorize("@ss.hasPermission('bio:kingdom:query')")
    public CommonResult<List<BioKingdomRespVO>> getKingdomList(@RequestParam("ids") Collection<Long> ids) {
        List<BioKingdomDO> list = kingdomService.getKingdomList(ids);
        return success(BioKingdomConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/page")
    @Operation(summary = "获得生物界分页")
    @PreAuthorize("@ss.hasPermission('bio:kingdom:query')")
    public CommonResult<PageResult<BioKingdomRespVO>> getKingdomPage(@Valid BioKingdomPageReqVO pageVO) {
        PageResult<BioKingdomDO> pageResult = kingdomService.getKingdomPage(pageVO);
        return success(BioKingdomConvert.INSTANCE.convertPage(pageResult));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出生物界 Excel")
    @PreAuthorize("@ss.hasPermission('bio:kingdom:export')")
    public void exportKingdomExcel(@Valid BioKingdomExportReqVO exportReqVO,
              HttpServletResponse response) throws IOException {
        List<BioKingdomDO> list = kingdomService.getKingdomList(exportReqVO);
        // 导出 Excel
        List<BioKingdomRespVO> datas = BioKingdomConvert.INSTANCE.convertList(list);
        ExcelUtils.write(response, "生物界.xls", "数据", BioKingdomRespVO.class, datas);
    }

}
