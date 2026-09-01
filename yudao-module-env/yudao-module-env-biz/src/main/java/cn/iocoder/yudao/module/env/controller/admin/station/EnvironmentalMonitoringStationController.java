package cn.iocoder.yudao.module.env.controller.admin.station;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.operatelog.core.annotations.OperateLog;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import com.alibaba.excel.EasyExcel;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationPageReqVO;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationRespVO;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationSaveReqVO;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationImportVO;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationImportRespVO;
import cn.iocoder.yudao.module.env.dal.dataobject.station.EnvironmentalMonitoringStationDO;
import cn.iocoder.yudao.module.env.service.station.EnvironmentalMonitoringStationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Collections;
import java.util.ArrayList;
import java.util.Map;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 环境监测站点")
@RestController
@RequestMapping("/env/station")
@Validated
public class EnvironmentalMonitoringStationController {

    @Resource
    private EnvironmentalMonitoringStationService environmentalMonitoringStationService;

    @PostMapping("/create")
    @Operation(summary = "创建环境监测站点")
    @PreAuthorize("@ss.hasPermission('env:station:create')")
    public CommonResult<Long> createEnvironmentalMonitoringStation(@Valid @RequestBody EnvironmentalMonitoringStationSaveReqVO createReqVO) {
        return success(environmentalMonitoringStationService.createEnvironmentalMonitoringStation(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新环境监测站点")
    @PreAuthorize("@ss.hasPermission('env:station:update')")
    public CommonResult<Boolean> updateEnvironmentalMonitoringStation(@Valid @RequestBody EnvironmentalMonitoringStationSaveReqVO updateReqVO) {
        environmentalMonitoringStationService.updateEnvironmentalMonitoringStation(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除环境监测站点")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('env:station:delete')")
    public CommonResult<Boolean> deleteEnvironmentalMonitoringStation(@RequestParam("id") Long id) {
        environmentalMonitoringStationService.deleteEnvironmentalMonitoringStation(id);
        return success(true);
    }

    @DeleteMapping("/delete-batch")
    @Operation(summary = "批量删除环境监测站点")
    @PreAuthorize("@ss.hasPermission('env:station:delete')")
    public CommonResult<Boolean> deleteEnvironmentalMonitoringStationBatch(@RequestBody List<Long> ids) {
        environmentalMonitoringStationService.deleteEnvironmentalMonitoringStationBatch(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得环境监测站点")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('env:station:query')")
    public CommonResult<EnvironmentalMonitoringStationRespVO> getEnvironmentalMonitoringStation(@RequestParam("id") Long id) {
        EnvironmentalMonitoringStationDO environmentalMonitoringStation = environmentalMonitoringStationService.getEnvironmentalMonitoringStation(id);
        return success(BeanUtils.toBean(environmentalMonitoringStation, EnvironmentalMonitoringStationRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得环境监测站点分页")
    @PreAuthorize("@ss.hasPermission('env:station:query')")
    public CommonResult<PageResult<EnvironmentalMonitoringStationRespVO>> getEnvironmentalMonitoringStationPage(@Valid EnvironmentalMonitoringStationPageReqVO pageReqVO) {
        PageResult<EnvironmentalMonitoringStationDO> pageResult = environmentalMonitoringStationService.getEnvironmentalMonitoringStationPage(pageReqVO);
        return success(BeanUtils.toBean(pageResult, EnvironmentalMonitoringStationRespVO.class));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出环境监测站点 Excel")
    @PreAuthorize("@ss.hasPermission('env:station:export')")
    @OperateLog
    public void exportEnvironmentalMonitoringStationExcel(@Valid EnvironmentalMonitoringStationPageReqVO pageReqVO,
                                                          HttpServletResponse response) throws IOException {
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<EnvironmentalMonitoringStationDO> list = environmentalMonitoringStationService.getEnvironmentalMonitoringStationList(pageReqVO);
        ExcelUtils.write(response, "环境监测站点.xls", "数据", EnvironmentalMonitoringStationRespVO.class,
                BeanUtils.toBean(list, EnvironmentalMonitoringStationRespVO.class));
    }

    @GetMapping("/download-template")
    @Operation(summary = "下载环境监测站点导入模板")
    @PreAuthorize("@ss.hasPermission('env:station:import')")
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        ExcelUtils.write(response, "环境监测站点导入模板.xls", "数据",
                EnvironmentalMonitoringStationImportVO.class, Collections.emptyList());
    }

    @PostMapping("/import-excel")
    @Operation(summary = "通过Excel导入环境监测站点")
    @PreAuthorize("@ss.hasPermission('env:station:import')")
    public CommonResult<EnvironmentalMonitoringStationImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                                               @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport)
            throws Exception {
        byte[] bytes = file.getBytes();

        List<EnvironmentalMonitoringStationImportVO> list = EasyExcel
                .read(new ByteArrayInputStream(bytes), EnvironmentalMonitoringStationImportVO.class, null)
                .autoCloseStream(false)
                .headRowNumber(1)
                .doReadAllSync();

        boolean needFallback = isNameTypeBlank(list);

        if (needFallback) {
            // Fallback 1：按固定列索引直接读取（跳过表头）
            List<Map<Integer, Object>> rows = EasyExcel.read(new ByteArrayInputStream(bytes))
                    .autoCloseStream(false)
                    .headRowNumber(1)
                    .sheet()
                    .doReadSync();
            List<EnvironmentalMonitoringStationImportVO> fixed1 = new ArrayList<>();
            if (rows != null) {
                for (Map<Integer, Object> row : rows) {
                    if (row == null || row.isEmpty()) continue;
                    EnvironmentalMonitoringStationImportVO vo = new EnvironmentalMonitoringStationImportVO();
                    vo.setName(normalize(objToString(row.get(0))));
                    vo.setLocation(normalize(objToString(row.get(1))));
                    vo.setStationType(normalizeStationTypeAlias(normalize(objToString(row.get(2)))));
                    vo.setMaintenanceFrequency(parseInteger(objToString(row.get(3))));
                    vo.setUsageDate(parseLocalDate(objToString(row.get(4))));
                    vo.setAttachment(normalize(objToString(row.get(5))));
                    vo.setLongitude(parseBigDecimal(objToString(row.get(6))));
                    vo.setLatitude(parseBigDecimal(objToString(row.get(7))));
                    vo.setStatus(parseInteger(objToString(row.get(8))));
                    vo.setRemark(normalize(objToString(row.get(9))));
                    fixed1.add(vo);
                }
            }
            list = fixed1;
            needFallback = isNameTypeBlank(list);
        }

        if (needFallback) {
            // Fallback 2：读取所有行（包含表头），根据表头名称定位列索引
            List<Map<Integer, Object>> allRows = EasyExcel.read(new ByteArrayInputStream(bytes))
                    .autoCloseStream(false)
                    .headRowNumber(0)
                    .sheet()
                    .doReadSync();

            List<EnvironmentalMonitoringStationImportVO> fixed = new ArrayList<>();
            if (allRows != null && !allRows.isEmpty()) {
                Map<Integer, Object> header = allRows.get(0);
                Map<String, Integer> headerIndex = buildHeaderIndex(header);

                Integer idxName = findHeaderIndex(headerIndex, "站点名称");
                Integer idxType = findHeaderIndex(headerIndex, "监测类型");
                Integer idxLocation = findHeaderIndex(headerIndex, "位置");
                Integer idxMaint = findHeaderIndex(headerIndex, "维修次数");
                Integer idxDate = findHeaderIndex(headerIndex, "使用日期");
                Integer idxAttach = findHeaderIndex(headerIndex, "附属物");
                Integer idxLng = findHeaderIndex(headerIndex, "经度");
                Integer idxLat = findHeaderIndex(headerIndex, "纬度");
                Integer idxStatus = findHeaderIndex(headerIndex, "状态");
                Integer idxRemark = findHeaderIndex(headerIndex, "备注");

                for (int r = 1; r < allRows.size(); r++) { // 从第二行开始为数据
                    Map<Integer, Object> row = allRows.get(r);
                    if (row == null || row.isEmpty()) continue;
                    EnvironmentalMonitoringStationImportVO vo = new EnvironmentalMonitoringStationImportVO();
                    vo.setName(normalize(objToString(getByIndex(row, idxName))));
                    vo.setStationType(normalizeStationTypeAlias(normalize(objToString(getByIndex(row, idxType)))));
                    vo.setLocation(normalize(objToString(getByIndex(row, idxLocation))));
                    vo.setMaintenanceFrequency(parseInteger(objToString(getByIndex(row, idxMaint))));
                    vo.setUsageDate(parseLocalDate(objToString(getByIndex(row, idxDate))));
                    vo.setAttachment(normalize(objToString(getByIndex(row, idxAttach))));
                    vo.setLongitude(parseBigDecimal(objToString(getByIndex(row, idxLng))));
                    vo.setLatitude(parseBigDecimal(objToString(getByIndex(row, idxLat))));
                    vo.setStatus(parseInteger(objToString(getByIndex(row, idxStatus))));
                    vo.setRemark(normalize(objToString(getByIndex(row, idxRemark))));
                    fixed.add(vo);
                }
            }

            list = fixed;
        }

        EnvironmentalMonitoringStationImportRespVO resp = environmentalMonitoringStationService.importEnvironmentalMonitoringStationList(list, updateSupport);
        return success(resp);
    }

    private static boolean isNameTypeBlank(List<EnvironmentalMonitoringStationImportVO> list) {
        if (list == null || list.isEmpty()) return true;
        return list.stream().anyMatch(vo ->
                isBlank(normalize(vo == null ? null : vo.getName())) || isBlank(normalize(vo == null ? null : vo.getStationType())));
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

    private static String objToString(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static String normalizeHeader(String s) {
        if (s == null) return null;
        // 去除所有空白和换行，便于匹配“站点\n名称”与“站点名称”
        String v = s.replace("\r", "").replace("\n", "").replace(" ", "");
        v = v.replace("\u00A0", "");
        return v.trim();
    }

    private static Map<String, Integer> buildHeaderIndex(Map<Integer, Object> header) {
        java.util.HashMap<String, Integer> map = new java.util.HashMap<>();
        if (header == null) return map;
        for (Map.Entry<Integer, Object> e : header.entrySet()) {
            String key = normalizeHeader(objToString(e.getValue()));
            if (!isBlank(key)) map.put(key, e.getKey());
        }
        return map;
    }

    private static Integer findHeaderIndex(Map<String, Integer> headerIndex, String expect) {
        if (headerIndex == null) return null;
        String k = normalizeHeader(expect);
        Integer idx = headerIndex.get(k);
        if (idx != null) return idx;
        // 允许一些别名
        if ("监测类型".equals(expect)) {
            idx = headerIndex.get(normalizeHeader("监测类型"));
            if (idx != null) return idx;
            // 兼容带有说明的表头，如“监测类型（仅限：水质监测、水文监测、空气质量监测）”
            for (Map.Entry<String, Integer> e : headerIndex.entrySet()) {
                String key = e.getKey();
                if (key != null && key.contains(normalizeHeader("监测类型"))) {
                    return e.getValue();
                }
            }
        }
        return idx;
    }

    private static Object getByIndex(Map<Integer, Object> row, Integer idx) {
        if (row == null || idx == null) return null;
        return row.get(idx);
    }

    private static String normalizeStationTypeAlias(String type) {
        if (type == null) return null;
        String t = normalize(type);
        if ("水质检测".equals(t)) return "水质监测";
        return t;
    }

    private static Integer parseInteger(String s) {
        try {
            String v = normalize(s);
            if (isBlank(v)) return null;
            return Integer.valueOf(v);
        } catch (Exception ignore) {
            return null;
        }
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

    private static LocalDate parseLocalDate(String s) {
        String v = normalize(s);
        if (isBlank(v)) return null;
        try { return LocalDate.parse(v, DateTimeFormatter.ofPattern("yyyy-MM-dd")); } catch (Exception ignore) {}
        try { return LocalDate.parse(v, DateTimeFormatter.ofPattern("yyyy/M/d")); } catch (Exception ignore) {}
        try { return LocalDate.parse(v, DateTimeFormatter.ofPattern("yyyy/M/dd")); } catch (Exception ignore) {}
        try { return LocalDate.parse(v, DateTimeFormatter.ofPattern("yyyy/MM/dd")); } catch (Exception ignore) {}
        return null;
    }

}
