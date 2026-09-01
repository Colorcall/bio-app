package cn.iocoder.yudao.module.env.controller.admin.meteorology;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.env.controller.admin.meteorology.vo.*;
import cn.iocoder.yudao.module.env.convert.meteorology.EnvMeteorologyRecordConvert;
import cn.iocoder.yudao.module.env.dal.dataobject.meteorology.EnvMeteorologyRecordDO;
import cn.iocoder.yudao.module.env.service.meteorology.EnvMeteorologyRecordService;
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

@Tag(name = "环境-气象监测管理")
@RestController
@RequestMapping("/env/meteorology")
@Validated
public class EnvMeteorologyRecordController {

    @Resource
    private EnvMeteorologyRecordService service;

    @PostMapping("/create")
    @Operation(summary = "创建气象监测记录")
    public CommonResult<Long> create(@Valid @RequestBody EnvMeteorologyRecordCreateReqVO createReqVO) {
        return success(service.create(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新气象监测记录")
    public CommonResult<Boolean> update(@Valid @RequestBody EnvMeteorologyRecordUpdateReqVO updateReqVO) {
        service.update(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除气象监测记录")
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        service.delete(id);
        return success(true);
    }

    @DeleteMapping("/delete-batch")
    @Operation(summary = "批量删除气象监测记录")
    public CommonResult<Boolean> deleteBatch(@RequestBody List<Long> ids) {
        service.deleteBatch(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得气象监测记录")
    public CommonResult<EnvMeteorologyRecordRespVO> get(@RequestParam("id") Long id) {
        EnvMeteorologyRecordDO data = service.get(id);
        return success(EnvMeteorologyRecordConvert.INSTANCE.convert(data));
    }

    @GetMapping("/page")
    @Operation(summary = "获得气象监测记录分页")
    public CommonResult<PageResult<EnvMeteorologyRecordRespVO>> getPage(@Valid EnvMeteorologyRecordPageReqVO pageReqVO) {
        PageResult<EnvMeteorologyRecordDO> page = service.getPage(pageReqVO);
        return success(EnvMeteorologyRecordConvert.INSTANCE.convertPage(page));
    }

    @GetMapping("/station-names")
    @Operation(summary = "获得去重的气象监测站点名称列表")
    public CommonResult<List<String>> listStationNames(@RequestParam(value = "keyword", required = false) String keyword) {
        return success(service.getDistinctStationNames(keyword));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出气象监测记录 Excel")
    public void exportExcel(@Valid EnvMeteorologyRecordPageReqVO exportReqVO,
                            HttpServletResponse response) throws IOException {
        List<EnvMeteorologyRecordDO> list = service.getListForExport(exportReqVO);
        List<EnvMeteorologyRecordExcelVO> datas = EnvMeteorologyRecordConvert.INSTANCE.convertList02(list);
        ExcelUtils.write(response, "气象监测记录.xls", "数据", EnvMeteorologyRecordExcelVO.class, datas);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入气象监测记录模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<EnvMeteorologyRecordImportExcelVO> list = new ArrayList<>();
        EnvMeteorologyRecordImportExcelVO example = new EnvMeteorologyRecordImportExcelVO();
        example.setStationName("三江国家保护区");
        example.setRecordDate(LocalDateTime.now());
        example.setBatteryVoltageV(new BigDecimal("12.5"));
        example.setWindDirectionDeg(new BigDecimal("45"));
        example.setAtmosphericPressureHpa(new BigDecimal("1013.25"));
        example.setAirTemperatureC(new BigDecimal("18.6"));
        example.setAirHumidityPct(new BigDecimal("55.0"));
        example.setWindSpeedMs(new BigDecimal("2.3"));
        example.setRainfallMm(new BigDecimal("0.0"));
        list.add(example);
        ExcelUtils.write(response, "气象监测记录导入模板.xls", "气象监测记录", EnvMeteorologyRecordImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入气象监测记录")
    public CommonResult<EnvMeteorologyRecordImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                                       @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport) throws Exception {
        byte[] bytes = file.getBytes();
        List<EnvMeteorologyRecordImportExcelVO> list = null;
        boolean needFallback = false;
        try {
            list = EasyExcel
                    .read(new ByteArrayInputStream(bytes), EnvMeteorologyRecordImportExcelVO.class, null)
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
            List<EnvMeteorologyRecordImportExcelVO> fixed = new ArrayList<>();
            if (rows != null) {
                for (Map<Integer, Object> row : rows) {
                    if (row == null || row.isEmpty()) continue;
                    EnvMeteorologyRecordImportExcelVO vo = new EnvMeteorologyRecordImportExcelVO();
                    vo.setStationName(normalize(objToString(row.get(0))));
                    vo.setRecordDate(parseLocalDateTime(objToString(row.get(1))));
                    vo.setBatteryVoltageV(parseBigDecimal(objToString(row.get(2))));
                    vo.setWindDirectionDeg(parseBigDecimal(objToString(row.get(3))));
                    vo.setAtmosphericPressureHpa(parseBigDecimal(objToString(row.get(4))));
                    vo.setAirTemperatureC(parseBigDecimal(objToString(row.get(5))));
                    vo.setAirHumidityPct(parseBigDecimal(objToString(row.get(6))));
                    vo.setWindSpeedMs(parseBigDecimal(objToString(row.get(7))));
                    vo.setRainfallMm(parseBigDecimal(objToString(row.get(8))));
                    fixed.add(vo);
                }
            }
            list = fixed;
        }

        // 填充 stationId，避免 NOT NULL 约束失败
        for (EnvMeteorologyRecordImportExcelVO vo : list) {
            if (vo.getStationId() == null || vo.getStationId().trim().isEmpty()) {
                vo.setStationId(resolveStationIdFromName(vo.getStationName()));
            }
        }

        list = list.stream().filter(r -> r.getRecordDate() != null).collect(java.util.stream.Collectors.toList());
        return success(service.importList(list, updateSupport));
    }

    private static boolean isDateBlank(List<EnvMeteorologyRecordImportExcelVO> list) {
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

    private static String resolveStationIdFromName(String stationName) {
        String v = normalize(stationName);
        if (v == null || v.isEmpty()) return "UNKNOWN";
        if (v.contains("抓")) return "zhuaji";
        if (v.contains("合")) return "sihe";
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
        return null;
    }
}
