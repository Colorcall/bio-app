package cn.iocoder.yudao.module.env.controller.admin.waterquality;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.waterquality.vo.*;
import cn.iocoder.yudao.module.env.convert.waterquality.EnvWaterQualityRecordConvert;
import cn.iocoder.yudao.module.env.dal.dataobject.waterquality.EnvWaterQualityRecordDO;
import cn.iocoder.yudao.module.env.service.waterquality.EnvWaterQualityRecordService;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import com.alibaba.excel.EasyExcel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "环境-水质监测管理")
@RestController
@RequestMapping("/env/water-quality")
@Validated
public class EnvWaterQualityRecordController {

    @Resource
    private EnvWaterQualityRecordService service;

    @PostMapping("/create")
    @Operation(summary = "创建水质监测记录")
    public CommonResult<Long> create(@Valid @RequestBody EnvWaterQualityRecordCreateReqVO createReqVO) {
        return success(service.create(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新水质监测记录")
    public CommonResult<Boolean> update(@Valid @RequestBody EnvWaterQualityRecordUpdateReqVO updateReqVO) {
        service.update(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除水质监测记录")
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        service.delete(id);
        return success(true);
    }

    @DeleteMapping("/delete-batch")
    @Operation(summary = "批量删除水质监测记录")
    public CommonResult<Boolean> deleteBatch(@RequestBody List<Long> ids) {
        service.deleteBatch(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得水质监测记录")
    public CommonResult<EnvWaterQualityRecordRespVO> get(@RequestParam("id") Long id) {
        EnvWaterQualityRecordDO data = service.get(id);
        return success(EnvWaterQualityRecordConvert.INSTANCE.convert(data));
    }

    @GetMapping("/page")
    @Operation(summary = "获得水质监测记录分页")
    public CommonResult<PageResult<EnvWaterQualityRecordRespVO>> getPage(@Valid EnvWaterQualityRecordPageReqVO pageReqVO) {
        PageResult<EnvWaterQualityRecordDO> page = service.getPage(pageReqVO);
        return success(EnvWaterQualityRecordConvert.INSTANCE.convertPage(page));
    }

    @GetMapping("/station-names")
    @Operation(summary = "获得去重的水质监测站点名称列表")
    public CommonResult<List<String>> listStationNames(@RequestParam(value = "keyword", required = false) String keyword) {
        return success(service.getDistinctStationNames(keyword));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出水质监测记录 Excel")
    public void exportExcel(@Valid EnvWaterQualityRecordPageReqVO exportReqVO,
                            HttpServletResponse response) throws IOException {
        List<EnvWaterQualityRecordDO> list = service.getListForExport(exportReqVO);
        List<EnvWaterQualityRecordExcelVO> datas = EnvWaterQualityRecordConvert.INSTANCE.convertList02(list);
        ExcelUtils.write(response, "水质监测记录.xls", "数据", EnvWaterQualityRecordExcelVO.class, datas);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入水质监测记录模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<EnvWaterQualityRecordImportExcelVO> list = new ArrayList<>();
        EnvWaterQualityRecordImportExcelVO example = EnvWaterQualityRecordImportExcelVO.builder()
                .stationName("三江国家保护区")
                .recordDate(LocalDateTime.now())
                .batteryVoltageV(new BigDecimal("12.5"))
                .totalDissolvedSolidsGL(new BigDecimal("0.35"))
                .codMgL(new BigDecimal("15.2"))
                .waterTemperatureC(new BigDecimal("25.3"))
                .dissolvedOxygenMgL(new BigDecimal("8.5"))
                .turbidityNtu(new BigDecimal("2.1"))
                .conductivityMsCm(new BigDecimal("0.68"))
                .chlorophyllUgL(new BigDecimal("12.3"))
                .cyanobacteriaUgL(new BigDecimal("5.8"))
                .ph(new BigDecimal("7.2"))
                .ammoniumIonMgL(new BigDecimal("0.15"))
                .ammoniaNitrogenMgL(new BigDecimal("0.12"))
                .salinityPpt(new BigDecimal("0.02"))
                .suspendedSolidsMgL(new BigDecimal("18.5"))
                .transparencyCm(new BigDecimal("85.0"))
                .build();
        list.add(example);
        ExcelUtils.write(response, "水质监测记录导入模板.xls", "水质监测记录", EnvWaterQualityRecordImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入水质监测记录")
    public CommonResult<EnvWaterQualityRecordImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                                       @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport) throws Exception {
        byte[] bytes = file.getBytes();
        List<EnvWaterQualityRecordImportExcelVO> list = null;
        boolean needFallback = false;
        try {
            list = EasyExcel
                    .read(new ByteArrayInputStream(bytes), EnvWaterQualityRecordImportExcelVO.class, null)
                    .autoCloseStream(false)
                    .headRowNumber(1)
                    .doReadAllSync();
            needFallback = isDateBlank(list);
        } catch (Exception ex) {
            needFallback = true;
        }

        if (needFallback) {
            List<Map<Integer, Object>> rows = EasyExcel.read(new ByteArrayInputStream(bytes))
                    .autoCloseStream(false)
                    .headRowNumber(1)
                    .sheet()
                    .doReadSync();
            List<EnvWaterQualityRecordImportExcelVO> fixed = new ArrayList<>();
            if (rows != null) {
                for (Map<Integer, Object> row : rows) {
                    if (row == null || row.isEmpty()) continue;
                    EnvWaterQualityRecordImportExcelVO vo = new EnvWaterQualityRecordImportExcelVO();
                    vo.setStationName(normalize(objToString(row.get(0))));
                    Object dtObj = row.get(1);
                    LocalDateTime recDate;
                    if (dtObj instanceof java.util.Date) {
                        recDate = ((java.util.Date) dtObj).toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDateTime();
                    } else {
                        recDate = parseLocalDateTime(objToString(dtObj));
                    }
                    vo.setRecordDate(recDate);
                    vo.setBatteryVoltageV(parseBigDecimal(objToString(row.get(2))));
                    vo.setTotalDissolvedSolidsGL(parseBigDecimal(objToString(row.get(3))));
                    vo.setCodMgL(parseBigDecimal(objToString(row.get(4))));
                    vo.setWaterTemperatureC(parseBigDecimal(objToString(row.get(5))));
                    vo.setDissolvedOxygenMgL(parseBigDecimal(objToString(row.get(6))));
                    vo.setTurbidityNtu(parseBigDecimal(objToString(row.get(7))));
                    vo.setConductivityMsCm(parseBigDecimal(objToString(row.get(8))));
                    vo.setChlorophyllUgL(parseBigDecimal(objToString(row.get(9))));
                    vo.setCyanobacteriaUgL(parseBigDecimal(objToString(row.get(10))));
                    vo.setPh(parseBigDecimal(objToString(row.get(11))));
                    vo.setAmmoniumIonMgL(parseBigDecimal(objToString(row.get(12))));
                    vo.setAmmoniaNitrogenMgL(parseBigDecimal(objToString(row.get(13))));
                    vo.setSalinityPpt(parseBigDecimal(objToString(row.get(14))));
                    vo.setSuspendedSolidsMgL(parseBigDecimal(objToString(row.get(15))));
                    vo.setTransparencyCm(parseBigDecimal(objToString(row.get(16))));
                    fixed.add(vo);
                }
            }
            list = fixed;
        }

        list = list.stream().filter(r -> r.getRecordDate() != null).collect(java.util.stream.Collectors.toList());
        return success(service.importList(list, updateSupport));
    }

    private static boolean isDateBlank(List<EnvWaterQualityRecordImportExcelVO> list) {
        if (list == null || list.isEmpty()) return true;
        return list.stream().anyMatch(vo -> vo == null || vo.getRecordDate() == null);
    }

    private static String objToString(Object o) { return o == null ? null : String.valueOf(o); }

    private static String normalize(String s) {
        if (s == null) return null;
        String v = s.replace('\u00A0', ' ').replace('\u2007', ' ').replace('\u2009', ' ').replace('\u3000', ' ');
        v = v.trim();
        if ("-".equals(v) || "—".equals(v) || "——".equals(v)) return "";
        return v;
    }

    private static BigDecimal parseBigDecimal(String s) {
        try {
            String v = normalize(s);
            if (v == null || v.isEmpty()) return null;
            return new BigDecimal(v);
        } catch (Exception ignore) {
            return null;
        }
    }

    private static LocalDateTime parseLocalDateTime(String s) {
        String v = normalize(s);
        if (v == null || v.isEmpty()) return null;
        try { return LocalDateTime.parse(v, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); } catch (Exception ignore) {}
        try { return LocalDateTime.parse(v, DateTimeFormatter.ofPattern("yyyy/M/d H:m:s")); } catch (Exception ignore) {}
        try { return LocalDateTime.parse(v, DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss")); } catch (Exception ignore) {}
        try { return LocalDateTime.parse(v + " 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); } catch (Exception ignore) {}
        try { return LocalDateTime.parse(v + " 00:00:00", DateTimeFormatter.ofPattern("yyyy/M/d HH:mm:ss")); } catch (Exception ignore) {}
        try { return LocalDateTime.parse(v + " 00:00:00", DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss")); } catch (Exception ignore) {}
        try { return LocalDateTime.parse(v + "-01 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); } catch (Exception ignore) {}
        try { return LocalDateTime.parse(v.replace("/", "-") + "-01 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); } catch (Exception ignore) {}
        return null;
    }
}
