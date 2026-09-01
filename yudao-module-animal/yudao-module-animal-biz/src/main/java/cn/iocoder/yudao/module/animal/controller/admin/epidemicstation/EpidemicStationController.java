package cn.iocoder.yudao.module.animal.controller.admin.epidemicstation;

import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;

import javax.validation.constraints.*;
import javax.validation.*;
import javax.servlet.http.*;
import java.util.*;
import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;

import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.*;

import cn.iocoder.yudao.module.animal.controller.admin.epidemicstation.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.epidemicstation.EpidemicStationDO;
import cn.iocoder.yudao.module.animal.service.epidemicstation.EpidemicStationService;

@Tag(name = "Epidemic")
@RestController
@RequestMapping("/animal/epidemic-station")
@Validated
public class EpidemicStationController {

    @Resource
    private EpidemicStationService epidemicStationService;

    @PostMapping("/create")
    @Operation
    @PreAuthorize("@ss.hasPermission('animal:epidemic-station:create')")
    public CommonResult<Long> createEpidemicStation(@Valid @RequestBody EpidemicStationSaveReqVO createReqVO) {
        return success(epidemicStationService.createEpidemicStation(createReqVO));
    }

    @PutMapping("/update")
    @Operation
    @PreAuthorize("@ss.hasPermission('animal:epidemic-station:update')")
    public CommonResult<Boolean> updateEpidemicStation(@Valid @RequestBody EpidemicStationSaveReqVO updateReqVO) {
        epidemicStationService.updateEpidemicStation(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation
    @Parameter(name = "id", description = "缂栧彿", required = true)
    @PreAuthorize("@ss.hasPermission('animal:epidemic-station:delete')")
    public CommonResult<Boolean> deleteEpidemicStation(@RequestParam("id") Long id) {
        epidemicStationService.deleteEpidemicStation(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('animal:epidemic-station:query')")
    public CommonResult<EpidemicStationRespVO> getEpidemicStation(@RequestParam("id") Long id) {
        EpidemicStationDO epidemicStation = epidemicStationService.getEpidemicStation(id);
        EpidemicStationRespVO vo = BeanUtils.toBean(epidemicStation, EpidemicStationRespVO.class);
        if (epidemicStation != null && epidemicStation.getAttachmentUrls() != null && !epidemicStation.getAttachmentUrls().isEmpty()) {
            vo.setAttachmentUrls(Arrays.asList(epidemicStation.getAttachmentUrls().split(",")));
        }
        return success(vo);
    }

    @GetMapping("/page")
    @Operation(summary = "获得疫源疫病监测站信息分页")
    @PreAuthorize("@ss.hasPermission('animal:epidemic-station:query')")
    public CommonResult<PageResult<EpidemicStationRespVO>> getEpidemicStationPage(@Valid EpidemicStationPageReqVO pageReqVO) {
        PageResult<EpidemicStationDO> pageResult = epidemicStationService.getEpidemicStationPage(pageReqVO);
        PageResult<EpidemicStationRespVO> voPage = BeanUtils.toBean(pageResult, EpidemicStationRespVO.class);
        voPage.getList().forEach(vo -> {
            pageResult.getList().stream()
                .filter(d -> d.getId().equals(vo.getId()))
                .findFirst().ifPresent(d -> {
                    if (d.getAttachmentUrls() != null && !d.getAttachmentUrls().isEmpty()) {
                        vo.setAttachmentUrls(Arrays.asList(d.getAttachmentUrls().split(",")));
                    }
                });
        });
        return success(voPage);
    }

    @GetMapping("/list")
    @Operation(summary = "获得所有疫源疫病监测站列表")
    @PreAuthorize("@ss.hasPermission('animal:epidemic-station:query')")
    public CommonResult<List<EpidemicStationRespVO>> getEpidemicStationList() {
        List<EpidemicStationDO> list = epidemicStationService.getEpidemicStationList();
        List<EpidemicStationRespVO> voList = BeanUtils.toBean(list, EpidemicStationRespVO.class);
        voList.forEach(vo -> {
            list.stream().filter(d -> d.getId().equals(vo.getId())).findFirst().ifPresent(d -> {
                if (d.getAttachmentUrls() != null && !d.getAttachmentUrls().isEmpty()) {
                    vo.setAttachmentUrls(Arrays.asList(d.getAttachmentUrls().split(",")));
                }
            });
        });
        return success(voList);
    }

    @GetMapping("/export-excel")
    @Operation
    @PreAuthorize("@ss.hasPermission('animal:epidemic-station:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportEpidemicStationExcel(@Valid EpidemicStationPageReqVO pageReqVO,
              HttpServletResponse response) throws IOException {
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<EpidemicStationDO> list = epidemicStationService.getEpidemicStationPage(pageReqVO).getList();
        // 瀵煎嚭 Excel
        ExcelUtils.write(response, "鐤簮鐤梾鐩戞祴绔欎俊鎭?xls", "鏁版嵁", EpidemicStationRespVO.class,
                        BeanUtils.toBean(list, EpidemicStationRespVO.class));
    }
    @GetMapping("/get-import-template")
    @Operation(summary = "获得疫源疫病监测站导入模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<EpidemicStationImportExcelVO> list = Arrays.asList(
                new EpidemicStationImportExcelVO("测试监测站", "省级", "张三", "13800138000", "备注")
        );
        ExcelUtils.write(response, "疫源疫病监测站导入模板.xls", "监测站列表", EpidemicStationImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入疫源疫病监测站")
    @PreAuthorize("@ss.hasPermission('animal:epidemic-station:create')")
    public CommonResult<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file) throws Exception {
        List<Map<Integer, String>> list = com.alibaba.excel.EasyExcel.read(file.getInputStream()).headRowNumber(1).sheet().doReadSync();
        int createCount = 0;
        for (Map<Integer, String> row : list) {
            String stationName = row.get(0);
            if (stationName == null || stationName.trim().isEmpty()) {
                continue;
            }
            EpidemicStationSaveReqVO reqVO = new EpidemicStationSaveReqVO();
            reqVO.setStationName(stationName);
            reqVO.setStationLevel(row.get(1));
            reqVO.setPrincipal(row.get(2));
            reqVO.setContactPhone(row.get(3));
            reqVO.setNotes(row.get(4));
            
            reqVO.setId(null);
            epidemicStationService.createEpidemicStation(reqVO);
            createCount++;
        }
        if (createCount == 0) {
            throw cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception(new cn.iocoder.yudao.framework.common.exception.ErrorCode(400, "未读取到任何有效数据，请检查：1.是否使用了最新的极简模板 2.第一列(监测站名称)是否填写且未被篡改"));
        }
        Map<String, Object> result = new HashMap<>();
        result.put("createRecordCodes", new ArrayList<>(Collections.nCopies(createCount, "Imported")));
        result.put("updateRecordCodes", new ArrayList<>());
        result.put("failureRecordCodes", new HashMap<>());
        return success(result);
    }

}
