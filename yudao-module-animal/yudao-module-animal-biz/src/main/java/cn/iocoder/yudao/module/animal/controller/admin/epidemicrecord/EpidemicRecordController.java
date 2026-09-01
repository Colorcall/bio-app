package cn.iocoder.yudao.module.animal.controller.admin.epidemicrecord;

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
import java.time.LocalDateTime;
import java.math.BigDecimal;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;

import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.animal.enums.ErrorCodeConstants_epidemic.*;

import cn.iocoder.yudao.module.animal.controller.admin.epidemicrecord.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.epidemicrecord.EpidemicRecordDO;
import cn.iocoder.yudao.module.animal.service.epidemicrecord.EpidemicRecordService;

@Tag(name = "Epidemic")
@RestController
@RequestMapping("/animal/epidemic-record")
@Validated
public class EpidemicRecordController {

    @Resource
    private EpidemicRecordService epidemicRecordService;

    @Resource
    private cn.iocoder.yudao.module.animal.service.epidemicstation.EpidemicStationService epidemicStationService;

    @PostMapping("/create")
    @Operation
    @PreAuthorize("@ss.hasPermission('animal:epidemic-record:create')")
    public CommonResult<Long> createEpidemicRecord(@Valid @RequestBody EpidemicRecordSaveReqVO createReqVO) {
        return success(epidemicRecordService.createEpidemicRecord(createReqVO));
    }

    @PutMapping("/update")
    @Operation
    @PreAuthorize("@ss.hasPermission('animal:epidemic-record:update')")
    public CommonResult<Boolean> updateEpidemicRecord(@Valid @RequestBody EpidemicRecordSaveReqVO updateReqVO) {
        epidemicRecordService.updateEpidemicRecord(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation
    @Parameter(name = "id", description = "缂栧彿", required = true)
    @PreAuthorize("@ss.hasPermission('animal:epidemic-record:delete')")
    public CommonResult<Boolean> deleteEpidemicRecord(@RequestParam("id") Long id) {
        epidemicRecordService.deleteEpidemicRecord(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('animal:epidemic-record:query')")
    public CommonResult<EpidemicRecordRespVO> getEpidemicRecord(@RequestParam("id") Long id) {
        EpidemicRecordDO epidemicRecord = epidemicRecordService.getEpidemicRecord(id);
        EpidemicRecordRespVO vo = BeanUtils.toBean(epidemicRecord, EpidemicRecordRespVO.class);
        if (epidemicRecord != null && epidemicRecord.getAttachmentUrls() != null && !epidemicRecord.getAttachmentUrls().isEmpty()) {
            vo.setAttachmentUrls(Arrays.asList(epidemicRecord.getAttachmentUrls().split(",")));
        }
        return success(vo);
    }

    @GetMapping("/page")
    @Operation
    @PreAuthorize("@ss.hasPermission('animal:epidemic-record:query')")
    public CommonResult<PageResult<EpidemicRecordRespVO>> getEpidemicRecordPage(@Valid EpidemicRecordPageReqVO pageReqVO) {
        PageResult<EpidemicRecordDO> pageResult = epidemicRecordService.getEpidemicRecordPage(pageReqVO);
        PageResult<EpidemicRecordRespVO> voPage = BeanUtils.toBean(pageResult, EpidemicRecordRespVO.class);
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

    @GetMapping("/export-excel")
    @Operation
    @PreAuthorize("@ss.hasPermission('animal:epidemic-record:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportEpidemicRecordExcel(@Valid EpidemicRecordPageReqVO pageReqVO,
              HttpServletResponse response) throws IOException {
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<EpidemicRecordDO> list = epidemicRecordService.getEpidemicRecordPage(pageReqVO).getList();
        List<EpidemicRecordRespVO> respList = BeanUtils.toBean(list, EpidemicRecordRespVO.class);
        
        List<cn.iocoder.yudao.module.animal.dal.dataobject.epidemicstation.EpidemicStationDO> stations = epidemicStationService.getEpidemicStationList();
        Map<Long, String> stationMap = new HashMap<>();
        if (stations != null) {
            for (cn.iocoder.yudao.module.animal.dal.dataobject.epidemicstation.EpidemicStationDO st : stations) {
                stationMap.put(st.getId(), st.getStationName());
            }
        }
        for (EpidemicRecordRespVO vo : respList) {
            if (vo.getStationId() != null) {
                vo.setStationName(stationMap.get(vo.getStationId()));
            }
        }

        // 导出 Excel
        ExcelUtils.write(response, "疫源疫病监测记录.xls", "数据", EpidemicRecordRespVO.class, respList);
    }

    @GetMapping("/export-media")
    @Operation(summary = "批量导出附件图片 (按监测站分组 ZIP)")
    @PreAuthorize("@ss.hasPermission('animal:epidemic-record:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportMedia(@Valid EpidemicRecordPageReqVO pageReqVO,
                            @RequestParam(value = "ids", required = false) String ids,
                            HttpServletResponse response) throws IOException {
        List<EpidemicRecordDO> list;
        if (cn.hutool.core.util.StrUtil.isNotBlank(ids)) {
            list = new ArrayList<>();
            for (String id : ids.split(",")) {
                list.add(epidemicRecordService.getEpidemicRecord(Long.parseLong(id)));
            }
        } else {
            pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
            list = epidemicRecordService.getEpidemicRecordPage(pageReqVO).getList();
        }
        
        // 1. 过滤出有图片的记录
        List<EpidemicRecordDO> mediaList = new ArrayList<>();
        for (EpidemicRecordDO item : list) {
            if (item != null && cn.hutool.core.util.StrUtil.isNotBlank(item.getAttachmentUrls())) {
                mediaList.add(item);
            }
        }
        
        if (cn.hutool.core.collection.CollUtil.isEmpty(mediaList)) {
            throw exception(EPIDEMIC_RECORD_MEDIA_EXPORT_EMPTY);
        }

        // 2. 获取监测站名称映射
        List<cn.iocoder.yudao.module.animal.dal.dataobject.epidemicstation.EpidemicStationDO> stations = epidemicStationService.getEpidemicStationList();
        Map<Long, String> stationMap = new HashMap<>();
        if (stations != null) {
            for (cn.iocoder.yudao.module.animal.dal.dataobject.epidemicstation.EpidemicStationDO st : stations) {
                stationMap.put(st.getId(), st.getStationName());
            }
        }

        // 3. 准备 ZIP 下载
        String filename = "疫源疫病图片_" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(java.time.LocalDateTime.now()) + ".zip";
        response.addHeader("Content-Disposition", "attachment;filename=" + cn.iocoder.yudao.framework.common.util.http.HttpUtils.encodeUtf8(filename));
        response.setContentType("application/zip");

        try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(response.getOutputStream())) {
            for (EpidemicRecordDO item : mediaList) {
                String stationName = cn.hutool.core.util.StrUtil.blankToDefault(stationMap.get(item.getStationId()), "未知监测站").replaceAll("[\\\\/:*?\"<>|]", "_");
                String dateStr = item.getMonitorDate() != null ? item.getMonitorDate().toLocalDate().toString() : "未知日期";
                String[] urls = item.getAttachmentUrls().split(",");
                
                int imgIdx = 1;
                for (String url : urls) {
                    if (cn.hutool.core.util.StrUtil.isBlank(url)) continue;
                    try {
                        String ext = "jpg";
                        if (url.contains(".")) {
                            ext = url.substring(url.lastIndexOf(".") + 1);
                        }
                        String entryName = stationName + "/" + stationName + "_" + dateStr + "_" + item.getId() + "_" + imgIdx + "." + ext;
                        zos.putNextEntry(new java.util.zip.ZipEntry(entryName));
                        try (java.io.InputStream is = new java.net.URL(url).openStream()) {
                            byte[] buffer = new byte[4096];
                            int len;
                            while ((len = is.read(buffer)) > 0) {
                                zos.write(buffer, 0, len);
                            }
                        }
                        zos.closeEntry();
                        imgIdx++;
                    } catch (Exception e) {
                        System.err.println("图片下载失败: " + url + ", 错误: " + e.getMessage());
                    }
                }
            }
            zos.finish();
        }
    }
    @GetMapping("/get-import-template")
    @Operation(summary = "获得疫源疫病监测记录导入模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<EpidemicRecordImportExcelVO> list = Arrays.asList(
                new EpidemicRecordImportExcelVO("测试监测站", java.time.LocalDate.now().atStartOfDay(), "东北虎", 10, new BigDecimal("130.123456"), new BigDecimal("45.123456"), "活动区域", "张三", "A线", "备注信息")
        );
        ExcelUtils.write(response, "疫源疫病监测记录导入模板.xls", "监测记录列表", EpidemicRecordImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入疫源疫病监测记录")
    @PreAuthorize("@ss.hasPermission('animal:epidemic-record:create')")
    public CommonResult<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file) throws Exception {
        List<Map<Integer, String>> list = com.alibaba.excel.EasyExcel.read(file.getInputStream()).headRowNumber(1).sheet().doReadSync();
        
        List<cn.iocoder.yudao.module.animal.dal.dataobject.epidemicstation.EpidemicStationDO> stations = epidemicStationService.getEpidemicStationList();
        Map<String, Long> stationMap = new HashMap<>();
        if (stations != null) {
            for (cn.iocoder.yudao.module.animal.dal.dataobject.epidemicstation.EpidemicStationDO st : stations) {
                if (st.getStationName() != null) {
                    stationMap.put(st.getStationName(), st.getId());
                }
            }
        }

        int createCount = 0;
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (Map<Integer, String> row : list) {
            String stationName = row.get(0);
            String dateStr = row.get(1);
            if (stationName == null || stationName.trim().isEmpty() || dateStr == null || dateStr.trim().isEmpty()) {
                continue;
            }
            EpidemicRecordSaveReqVO reqVO = new EpidemicRecordSaveReqVO();
            if (stationMap.containsKey(stationName)) {
                reqVO.setStationId(stationMap.get(stationName));
            }
            try {
                if (dateStr.matches("^\\d+(\\.\\d+)?$")) {
                    // 处理 Excel 数字型日期
                    double d = Double.parseDouble(dateStr);
                    reqVO.setMonitorDate(java.time.LocalDateTime.of(1899, 12, 30, 0, 0).plusDays((long)d));
                } else {
                    // 清理常见分隔符，统一转为 yyyy-MM-dd
                    String cleanDate = dateStr.trim().replaceAll("[年月./]", "-").replaceAll("日", "");
                    if (cleanDate.length() >= 10) {
                        String datePart = cleanDate.substring(0, 10);
                        reqVO.setMonitorDate(java.time.LocalDate.parse(datePart, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")).atStartOfDay());
                    }
                }
            } catch (Exception e) {
                // 如果解析失败，默认使用当前时间，确保不因为时间问题拦截整行数据
                reqVO.setMonitorDate(java.time.LocalDateTime.now());
            }
            reqVO.setSpeciesName(row.get(2));
            try { reqVO.setPopulationCount(row.get(3) != null ? Integer.parseInt(row.get(3)) : null); } catch (Exception e) {}
            try { reqVO.setLongitude(row.get(4) != null ? new java.math.BigDecimal(row.get(4)) : null); } catch (Exception e) {}
            try { reqVO.setLatitude(row.get(5) != null ? new java.math.BigDecimal(row.get(5)) : null); } catch (Exception e) {}
            reqVO.setEcoFeatures(row.get(6));
            reqVO.setMonitorUser(row.get(7));
            reqVO.setPatrolRoute(row.get(8));
            reqVO.setNotes(row.get(9));

            reqVO.setId(null); // Ensure it's treated as a new record
            epidemicRecordService.createEpidemicRecord(reqVO);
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
