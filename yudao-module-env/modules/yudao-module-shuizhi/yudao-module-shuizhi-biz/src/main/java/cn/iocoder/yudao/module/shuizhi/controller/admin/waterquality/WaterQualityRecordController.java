package cn.iocoder.yudao.module.shuizhi.controller.admin.waterquality;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.shuizhi.controller.admin.waterquality.vo.*;
import cn.iocoder.yudao.module.shuizhi.convert.waterquality.WaterQualityRecordConvert;
import cn.iocoder.yudao.module.shuizhi.dal.dataobject.waterquality.WaterQualityRecordDO;
import cn.iocoder.yudao.module.shuizhi.service.waterquality.WaterQualityRecordService;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import com.alibaba.excel.EasyExcel;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import javax.validation.Valid;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "水质监测管理")
@RestController
@RequestMapping("/shuizhi/water-quality")
@Validated
public class WaterQualityRecordController {

    @Resource
    private WaterQualityRecordService waterQualityRecordService;

    @PostMapping("/create")
    @Operation(summary = "创建水质监测记录")
    public CommonResult<Long> create(@Valid @RequestBody WaterQualityRecordCreateReqVO createReqVO) {
        return success(waterQualityRecordService.create(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新水质监测记录")
    public CommonResult<Boolean> update(@Valid @RequestBody WaterQualityRecordUpdateReqVO updateReqVO) {
        waterQualityRecordService.update(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除水质监测记录")
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        waterQualityRecordService.delete(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得水质监测记录")
    public CommonResult<WaterQualityRecordRespVO> get(@RequestParam("id") Long id) {
        WaterQualityRecordDO data = waterQualityRecordService.get(id);
        return success(WaterQualityRecordConvert.INSTANCE.convert(data));
    }

    @GetMapping("/page")
    @Operation(summary = "获得水质监测记录分页")
    public CommonResult<PageResult<WaterQualityRecordRespVO>> getPage(@Valid WaterQualityRecordPageReqVO pageReqVO) {
        PageResult<WaterQualityRecordDO> page = waterQualityRecordService.getPage(pageReqVO);
        return success(WaterQualityRecordConvert.INSTANCE.convertPage(page));
    }

    @DeleteMapping("/delete-batch")
    @Operation(summary = "批量删除水质监测记录")
    public CommonResult<Boolean> deleteBatch(@RequestBody List<Long> ids) {
        waterQualityRecordService.deleteBatch(ids);
        return success(true);
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出水质监测记录 Excel")
    public void exportExcel(@Valid WaterQualityRecordExportReqVO exportReqVO,
                            HttpServletResponse response) throws IOException {
        List<WaterQualityRecordDO> list = waterQualityRecordService.getListForExport(exportReqVO);
        // 导出 Excel
        List<WaterQualityRecordExcelVO> datas = WaterQualityRecordConvert.INSTANCE.convertList02(list);
        ExcelUtils.write(response, "水质监测记录.xls", "数据", WaterQualityRecordExcelVO.class, datas);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入水质监测记录模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        // 手动创建导入模板示例数据
        List<WaterQualityRecordImportExcelVO> list = new ArrayList<>();
        WaterQualityRecordImportExcelVO example = WaterQualityRecordImportExcelVO.builder()
                .stationName("三江国家保护区")
                .recordDate(java.time.LocalDateTime.now())
                .batteryVoltageV(new java.math.BigDecimal("12.5"))
                .totalDissolvedSolidsGL(new java.math.BigDecimal("0.35"))
                .codMgL(new java.math.BigDecimal("15.2"))
                .waterTemperatureC(new java.math.BigDecimal("25.3"))
                .dissolvedOxygenMgL(new java.math.BigDecimal("8.5"))
                .turbidityNtu(new java.math.BigDecimal("2.1"))
                .conductivityMsCm(new java.math.BigDecimal("0.68"))
                .chlorophyllUgL(new java.math.BigDecimal("12.3"))
                .cyanobacteriaUgL(new java.math.BigDecimal("5.8"))
                .ph(new java.math.BigDecimal("7.2"))
                .ammoniumIonMgL(new java.math.BigDecimal("0.15"))
                .ammoniaNitrogenMgL(new java.math.BigDecimal("0.12"))
                .salinityPpt(new java.math.BigDecimal("0.02"))
                .suspendedSolidsMgL(new java.math.BigDecimal("18.5"))
                .transparencyCm(new java.math.BigDecimal("85.0"))
                .build();
        list.add(example);
        // 输出模板
        ExcelUtils.write(response, "水质监测记录导入模板.xls", "水质监测记录", WaterQualityRecordImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入水质监测记录")
    public CommonResult<WaterQualityRecordImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                                   @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport) throws Exception {
        byte[] bytes = file.getBytes();
        
        // 第一次尝试：使用 EasyExcel 注解方式读取；若转换失败（如日期格式不匹配）则进入兜底解析
        List<WaterQualityRecordImportExcelVO> list = null;
        boolean needFallback = false;
        try {
            list = EasyExcel
                    .read(new ByteArrayInputStream(bytes), WaterQualityRecordImportExcelVO.class, null)
                    .autoCloseStream(false)
                    .headRowNumber(1)
                    .doReadAllSync();
            // 检查是否需要 fallback（日期字段为空）
            needFallback = isDateBlank(list);
        } catch (Exception ex) {
            // 强类型读取失败（例如日期为 yyyy-MM），走兜底解析
            needFallback = true;
        }
        
        if (needFallback) {
            // Fallback：按固定列索引直接读取（跳过表头）
            List<Map<Integer, Object>> rows = EasyExcel.read(new ByteArrayInputStream(bytes))
                    .autoCloseStream(false)
                    .headRowNumber(1)
                    .sheet()
                    .doReadSync();
            List<WaterQualityRecordImportExcelVO> fixed = new ArrayList<>();
            if (rows != null) {
                for (Map<Integer, Object> row : rows) {
                    if (row == null || row.isEmpty()) continue;
                    WaterQualityRecordImportExcelVO vo = new WaterQualityRecordImportExcelVO();
                    vo.setStationName(normalize(objToString(row.get(0))));
                    Object dtObj = row.get(1);
                    java.time.LocalDateTime recDate;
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
        
        // 过滤掉空行
        list = list.stream()
                .filter(record -> record.getRecordDate() != null)
                .collect(java.util.stream.Collectors.toList());
        
        return success(waterQualityRecordService.importWaterQualityRecordList(list, updateSupport));
    }
    
    private static boolean isDateBlank(List<WaterQualityRecordImportExcelVO> list) {
        if (list == null || list.isEmpty()) return true;
        return list.stream().anyMatch(vo -> vo == null || vo.getRecordDate() == null);
    }
    
    private static String objToString(Object o) {
        return o == null ? null : String.valueOf(o);
    }
    
    private static String normalize(String s) {
        if (s == null) return null;
        String v = s.replace('\u00A0', ' ')
                .replace('\u2007', ' ')
                .replace('\u2009', ' ')
                .replace('\u3000', ' ');
        v = v.trim();
        if ("-".equals(v) || "—".equals(v) || "——".equals(v)) return "";
        return v;
    }
    
    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
    
    private static BigDecimal parseBigDecimal(String s) {
        try {
            String v = normalize(s);
            if (isBlank(v)) return null;
            return new BigDecimal(v);
        } catch (Exception ignore) {
            return null;
        }
    }
    
    private static LocalDateTime parseLocalDateTime(String s) {
        String v = normalize(s);
        if (isBlank(v)) return null;
        
        // 尝试多种日期时间格式
        try { return LocalDateTime.parse(v, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); } catch (Exception ignore) {}
        try { return LocalDateTime.parse(v, DateTimeFormatter.ofPattern("yyyy/M/d H:m:s")); } catch (Exception ignore) {}
        try { return LocalDateTime.parse(v, DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss")); } catch (Exception ignore) {}
        
        // 尝试只有日期的格式，补充时间为 00:00:00
        try { 
            return LocalDateTime.parse(v + " 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); 
        } catch (Exception ignore) {}
        try { 
            return LocalDateTime.parse(v + " 00:00:00", DateTimeFormatter.ofPattern("yyyy/M/d HH:mm:ss")); 
        } catch (Exception ignore) {}
        try { 
            return LocalDateTime.parse(v + " 00:00:00", DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss")); 
        } catch (Exception ignore) {}
        
        // 尝试年月格式（yyyy-MM 或 yyyy/MM），补充为当月1号
        try { 
            return LocalDateTime.parse(v + "-01 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); 
        } catch (Exception ignore) {}
        try { 
            return LocalDateTime.parse(v.replace("/", "-") + "-01 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); 
        } catch (Exception ignore) {}
        
        return null;
    }
}
