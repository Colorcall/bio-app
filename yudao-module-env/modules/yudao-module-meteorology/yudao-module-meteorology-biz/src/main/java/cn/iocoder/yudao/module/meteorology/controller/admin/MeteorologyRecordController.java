package cn.iocoder.yudao.module.meteorology.controller.admin;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.*;
import cn.iocoder.yudao.module.meteorology.convert.MeteorologyRecordConvert;
import cn.iocoder.yudao.module.meteorology.dal.dataobject.MeteorologyRecordDO;
import cn.iocoder.yudao.module.meteorology.service.MeteorologyRecordService;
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
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;
import com.alibaba.excel.metadata.data.ReadCellData;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "气象监测管理")
@RestController
@RequestMapping("/meteorology/record")
@Validated
public class MeteorologyRecordController {

    @Resource
    private MeteorologyRecordService meteorologyRecordService;

    @PostMapping("/create")
    @Operation(summary = "创建气象监测记录")
    public CommonResult<Long> create(@Valid @RequestBody MeteorologyRecordCreateReqVO createReqVO) {
        return success(meteorologyRecordService.create(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新气象监测记录")
    public CommonResult<Boolean> update(@Valid @RequestBody MeteorologyRecordUpdateReqVO updateReqVO) {
        meteorologyRecordService.update(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除气象监测记录")
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        meteorologyRecordService.delete(id);
        return success(true);
    }

    @DeleteMapping("/delete-batch")
    @Operation(summary = "批量删除气象监测记录")
    public CommonResult<Boolean> deleteBatch(@RequestBody List<Long> ids) {
        meteorologyRecordService.deleteBatch(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得气象监测记录")
    public CommonResult<MeteorologyRecordRespVO> get(@RequestParam("id") Long id) {
        MeteorologyRecordDO record = meteorologyRecordService.get(id);
        return success(MeteorologyRecordConvert.INSTANCE.convert(record));
    }

    @GetMapping("/page")
    @Operation(summary = "获得气象监测记录分页")
    public CommonResult<PageResult<MeteorologyRecordRespVO>> getPage(@Valid MeteorologyRecordPageReqVO pageReqVO) {
        PageResult<MeteorologyRecordDO> pageResult = meteorologyRecordService.getPage(pageReqVO);
        return success(MeteorologyRecordConvert.INSTANCE.convertPage(pageResult));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出气象监测记录 Excel")
    public void exportExcel(@Valid MeteorologyRecordPageReqVO reqVO, HttpServletResponse response) throws IOException {
        List<MeteorologyRecordDO> list = meteorologyRecordService.getList(reqVO);
        List<MeteorologyRecordRespVO> data = MeteorologyRecordConvert.INSTANCE.convertList(list);
        ExcelUtils.write(response, "气象监测记录.xls", "数据", MeteorologyRecordRespVO.class, data);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入气象监测记录模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<MeteorologyRecordImportExcelVO> list = new ArrayList<>();
        MeteorologyRecordImportExcelVO example = new MeteorologyRecordImportExcelVO();
        example.setStationName("三江自然保护区");
        example.setRecordDate(LocalDateTime.now());
        example.setBatteryVoltageV(new BigDecimal("12.5"));
        example.setWindDirectionDeg(new BigDecimal("180"));
        example.setAtmosphericPressureHpa(new BigDecimal("1013.2"));
        example.setAirTemperatureC(new BigDecimal("23.5"));
        example.setAirHumidityPct(new BigDecimal("62.0"));
        example.setWindSpeedMs(new BigDecimal("3.2"));
        example.setRainfallMm(new BigDecimal("0.5"));
        list.add(example);
        ExcelUtils.write(response, "气象监测记录导入模板.xls", "气象监测记录", MeteorologyRecordImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入气象监测记录")
    public CommonResult<MeteorologyRecordImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                                   @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport) throws Exception {
        try {
            byte[] bytes = file.getBytes();

            List<MeteorologyRecordImportExcelVO> list;
            boolean typedReadOk = true;
            try {
                list = EasyExcel
                        .read(new ByteArrayInputStream(bytes), MeteorologyRecordImportExcelVO.class, null)
                        .autoCloseStream(false)
                        .headRowNumber(1)
                        .doReadAllSync();
            } catch (Exception ex) {
                // 当按 VO 强类型读取失败（例如日期转换失败）时，走原始行回退解析
                typedReadOk = false;
                list = Collections.emptyList();
            }

            boolean needFallback = !typedReadOk || isDateBlank(list);

            if (needFallback) {
                List<Map<Integer, Object>> rows = EasyExcel.read(new ByteArrayInputStream(bytes))
                        .autoCloseStream(false)
                        .headRowNumber(1)
                        .sheet()
                        .doReadSync();
                List<MeteorologyRecordImportExcelVO> fixed = new ArrayList<>();
                if (rows != null) {
                    for (Map<Integer, Object> row : rows) {
                        if (row == null || row.isEmpty()) continue;
                        int offset = isNumericLike(row.get(0)) ? 1 : 0;
                        MeteorologyRecordImportExcelVO vo = new MeteorologyRecordImportExcelVO();
                        vo.setStationId(null);
                        vo.setStationName(objToString(row.get(0 + offset)));
                        vo.setRecordDate(coerceToLocalDateTime(row.get(1 + offset)));
                        vo.setBatteryVoltageV(parseBigDecimal(objToString(row.get(2 + offset))));
                        vo.setWindDirectionDeg(parseBigDecimal(objToString(row.get(3 + offset))));
                        vo.setAtmosphericPressureHpa(parseBigDecimal(objToString(row.get(4 + offset))));
                        vo.setAirTemperatureC(parseBigDecimal(objToString(row.get(5 + offset))));
                        vo.setAirHumidityPct(parseBigDecimal(objToString(row.get(6 + offset))));
                        vo.setWindSpeedMs(parseBigDecimal(objToString(row.get(7 + offset))));
                        vo.setRainfallMm(parseBigDecimal(objToString(row.get(8 + offset))));
                        fixed.add(vo);
                    }
                }
                list = fixed;
            }

            // 先过滤空行，避免 NPE
            list = list.stream().filter(Objects::nonNull).collect(java.util.stream.Collectors.toList());

            // 统计和过滤
            int totalRows = list.size();
            long invalidDateCount = list.stream().filter(r -> r.getRecordDate() == null).count();

            // 过滤掉没有日期的记录
            list = list.stream()
                    .filter(record -> record.getRecordDate() != null)
                    .collect(java.util.stream.Collectors.toList());

        // 如果所有记录都被过滤掉了，返回结构化失败信息，避免 500
        if (list.isEmpty() && totalRows > 0) {
            MeteorologyRecordImportRespVO resp = new MeteorologyRecordImportRespVO();
            resp.setCreateCount(0);
            resp.setUpdateCount(0);
            java.util.Map<Integer, String> failures = new java.util.HashMap<>();
            for (int i = 0; i < totalRows; i++) {
                failures.put(i + 2, "日期不能为空或无法解析，请填写合法日期（例如：2026-01-26、2026/1/26，或仅填天数如 26）");
            }
            resp.setFailureRows(failures);
            resp.setCreateIds(new java.util.ArrayList<>());
            resp.setUpdateIds(new java.util.ArrayList<>());
            return success(resp);
        }

            // 补齐 stationId（数据库 NOT NULL）；若站点名缺失，则按 UNKNOWN 处理，避免硬失败
            for (MeteorologyRecordImportExcelVO vo : list) {
                if (isBlank(vo.getStationId())) {
                    vo.setStationId(resolveStationIdFromName(vo.getStationName()));
                }
            }

            return success(meteorologyRecordService.importMeteorologyRecordList(list, updateSupport));
        } catch (IllegalArgumentException e) {
            // 将业务异常转换为结构化的失败结果，避免前端看到 500
            MeteorologyRecordImportRespVO resp = new MeteorologyRecordImportRespVO();
            resp.setCreateCount(0);
            resp.setUpdateCount(0);
            java.util.Map<Integer, String> failures = new java.util.HashMap<>();
            failures.put(2, e.getMessage());
            resp.setFailureRows(failures);
            resp.setCreateIds(new java.util.ArrayList<>());
            resp.setUpdateIds(new java.util.ArrayList<>());
            return success(resp);
        } catch (Exception e) {
            // 记录详细的异常信息，并返回结构化失败，避免 500
            e.printStackTrace();
            MeteorologyRecordImportRespVO resp = new MeteorologyRecordImportRespVO();
            resp.setCreateCount(0);
            resp.setUpdateCount(0);
            java.util.Map<Integer, String> failures = new java.util.HashMap<>();
            failures.put(2, "导入失败：" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
            resp.setFailureRows(failures);
            resp.setCreateIds(new java.util.ArrayList<>());
            resp.setUpdateIds(new java.util.ArrayList<>());
            return success(resp);
        }
    }

    private static boolean isNumericLike(Object o) {
        if (o == null) return false;
        if (o instanceof Number) return true;
        String s = String.valueOf(o);
        if (s == null) return false;
        s = s.trim();
        if (s.isEmpty()) return false;
        try {
            Double.parseDouble(s);
            return true;
        } catch (Exception ignore) {
            return false;
        }
    }

    private static String resolveStationIdFromName(String stationName) {
        String v = normalize(stationName);
        if (isBlank(v)) return "UNKNOWN";
        if (v.contains("抓")) return "zhuaji";
        if (v.contains("合")) return "sihe";
        return v;
    }

    private static boolean isDateBlank(List<MeteorologyRecordImportExcelVO> list) {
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
                .replace('\u3000', ' ')
                .replace('\u2013', '-') // en dash → hyphen-minus
                .replace('\u2014', '-') // em dash → hyphen-minus
                .replace("年", "-")
                .replace("月", "-")
                .replace("日", "");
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

    private static LocalDateTime coerceToLocalDateTime(Object val) {
        if (val == null) return null;
        if (val instanceof LocalDateTime) return (LocalDateTime) val;
        if (val instanceof java.time.LocalDate) {
            return ((java.time.LocalDate) val).atStartOfDay();
        }
        if (val instanceof java.util.Date) {
            java.util.Date d = (java.util.Date) val;
            return LocalDateTime.ofInstant(d.toInstant(), ZoneId.systemDefault());
        }
        if (val instanceof ReadCellData) {
            Object dv = invokeNoArg(val, "getDateValue");
            if (dv instanceof java.util.Date) {
                java.util.Date d = (java.util.Date) dv;
                return LocalDateTime.ofInstant(d.toInstant(), ZoneId.systemDefault());
            }
            Object nv = invokeNoArg(val, "getNumberValue");
            if (nv instanceof Number) {
                try {
                    double n = ((Number) nv).doubleValue();
                    long days = (long) Math.floor(n);
                    double frac = n - days;
                    java.time.LocalDate base = java.time.LocalDate.of(1899, 12, 30);
                    LocalDateTime dt = base.atStartOfDay().plusDays(days);
                    int seconds = (int) Math.round(frac * 24 * 3600.0);
                    return dt.plusSeconds(seconds);
                } catch (Exception ignore) {}
            }
            Object sv = invokeNoArg(val, "getStringValue");
            if (sv instanceof String) {
                LocalDateTime t = parseLocalDateTime((String) sv);
                if (t != null) return t;
            }
        }
        // Try as string
        LocalDateTime t = parseLocalDateTime(objToString(val));
        if (t != null) return t;
        // Try Excel numeric serial
        if (val instanceof Number) {
            try {
                double n = ((Number) val).doubleValue();
                long days = (long) Math.floor(n);
                double frac = n - days;
                java.time.LocalDate base = java.time.LocalDate.of(1899, 12, 30);
                LocalDateTime dt = base.atStartOfDay().plusDays(days);
                int seconds = (int) Math.round(frac * 24 * 3600.0);
                return dt.plusSeconds(seconds);
            } catch (Exception ignore) {}
        }
        return null;
    }

    private static Object invokeNoArg(Object target, String method) {
        try {
            java.lang.reflect.Method m = target.getClass().getMethod(method);
            m.setAccessible(true);
            return m.invoke(target);
        } catch (Throwable ignore) {
            return null;
        }
    }

    private static LocalDateTime parseLocalDateTime(String s) {
        String v = normalize(s);
        if (isBlank(v)) return null;

        try { return LocalDateTime.parse(v, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); } catch (Exception ignore) {}
        try { return LocalDateTime.parse(v, DateTimeFormatter.ofPattern("yyyy/M/d H:m:s")); } catch (Exception ignore) {}
        try { return LocalDateTime.parse(v, DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss")); } catch (Exception ignore) {}

        try {
            return LocalDateTime.parse(v + " 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception ignore) {}
        try {
            return LocalDateTime.parse(v + " 00:00:00", DateTimeFormatter.ofPattern("yyyy/M/d HH:mm:ss"));
        } catch (Exception ignore) {}
        try {
            return LocalDateTime.parse(v + " 00:00:00", DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"));
        } catch (Exception ignore) {}

        // 年-月（不含日）：默认使用当月1日
        try {
            if (v.matches("^\\d{4}[-/]\\d{1,2}$")) {
                String[] parts = v.split("[-/]");
                int y = Integer.parseInt(parts[0]);
                int m = Integer.parseInt(parts[1]);
                return LocalDateTime.of(y, m, 1, 0, 0, 0);
            }
        } catch (Exception ignore) {}

        // 如果只是数字（天数），自动补充当前年月
        try {
            int day = Integer.parseInt(v);
            if (day >= 1 && day <= 31) {
                java.time.LocalDate now = java.time.LocalDate.now();
                return LocalDateTime.of(now.getYear(), now.getMonth(), day, 0, 0, 0);
            }
        } catch (Exception ignore) {}

        return null;
    }
}
