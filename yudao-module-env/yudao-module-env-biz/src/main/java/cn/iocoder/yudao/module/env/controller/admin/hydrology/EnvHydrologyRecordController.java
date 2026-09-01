package cn.iocoder.yudao.module.env.controller.admin.hydrology;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.env.controller.admin.hydrology.vo.*;
import cn.iocoder.yudao.module.env.convert.hydrology.EnvHydrologyRecordConvert;
import cn.iocoder.yudao.module.env.dal.dataobject.hydrology.EnvHydrologyRecordDO;
import cn.iocoder.yudao.module.env.service.hydrology.EnvHydrologyRecordService;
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

@Tag(name = "环境-水文监测管理")
@RestController
@RequestMapping("/env/hydrology")
@Validated
public class EnvHydrologyRecordController {

    @Resource
    private EnvHydrologyRecordService service;

    @PostMapping("/create")
    @Operation(summary = "创建水文监测记录")
    public CommonResult<Long> create(@Valid @RequestBody EnvHydrologyRecordCreateReqVO createReqVO) {
        return success(service.create(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新水文监测记录")
    public CommonResult<Boolean> update(@Valid @RequestBody EnvHydrologyRecordUpdateReqVO updateReqVO) {
        service.update(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除水文监测记录")
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        service.delete(id);
        return success(true);
    }

    @DeleteMapping("/delete-batch")
    @Operation(summary = "批量删除水文监测记录")
    public CommonResult<Boolean> deleteBatch(@RequestBody List<Long> ids) {
        service.deleteBatch(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得水文监测记录")
    public CommonResult<EnvHydrologyRecordRespVO> get(@RequestParam("id") Long id) {
        EnvHydrologyRecordDO data = service.get(id);
        return success(EnvHydrologyRecordConvert.INSTANCE.convert(data));
    }

    @GetMapping("/page")
    @Operation(summary = "获得水文监测记录分页")
    public CommonResult<PageResult<EnvHydrologyRecordRespVO>> getPage(@Valid EnvHydrologyRecordPageReqVO pageReqVO) {
        PageResult<EnvHydrologyRecordDO> page = service.getPage(pageReqVO);
        return success(EnvHydrologyRecordConvert.INSTANCE.convertPage(page));
    }

    @GetMapping("/station-names")
    @Operation(summary = "获得去重的水文监测站点名称列表")
    public CommonResult<java.util.List<String>> listStationNames(@RequestParam(value = "keyword", required = false) String keyword) {
        return success(service.getDistinctStationNames(keyword));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出水文监测记录 Excel")
    public void exportExcel(@Valid EnvHydrologyRecordPageReqVO exportReqVO,
                            HttpServletResponse response) throws IOException {
        List<EnvHydrologyRecordDO> list = service.getListForExport(exportReqVO);
        List<EnvHydrologyRecordExcelVO> datas = EnvHydrologyRecordConvert.INSTANCE.convertList02(list);
        ExcelUtils.write(response, "水文监测记录.xls", "数据", EnvHydrologyRecordExcelVO.class, datas);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入水文监测记录模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<EnvHydrologyRecordImportExcelVO> list = new ArrayList<>();
        EnvHydrologyRecordImportExcelVO example = new EnvHydrologyRecordImportExcelVO();
        example.setStationName("三江国家保护区");
        example.setRecordDate(LocalDateTime.now());
        example.setBatteryVoltageV(new BigDecimal("12.5"));
        example.setCumulativeFlowM3(new BigDecimal("1000.000"));
        example.setAverageVelocityMs(new BigDecimal("1.5"));
        example.setAverageFlowM3s(new BigDecimal("2.5"));
        example.setWaterDepthM(new BigDecimal("3.5"));
        list.add(example);
        ExcelUtils.write(response, "水文监测记录导入模板.xls", "水文监测记录", EnvHydrologyRecordImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入水文监测记录")
    public CommonResult<EnvHydrologyRecordImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                                     @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport) throws Exception {
        byte[] bytes = file.getBytes();
        List<EnvHydrologyRecordImportExcelVO> list = null;
        boolean needFallback = false;
        try {
            list = EasyExcel
                    .read(new ByteArrayInputStream(bytes), EnvHydrologyRecordImportExcelVO.class, null)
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
            List<EnvHydrologyRecordImportExcelVO> fixed = new ArrayList<>();
            if (rows != null) {
                for (Map<Integer, Object> row : rows) {
                    if (row == null || row.isEmpty()) continue;
                    EnvHydrologyRecordImportExcelVO vo = new EnvHydrologyRecordImportExcelVO();
                    vo.setStationName(normalize(objToString(row.get(0))));
                    vo.setRecordDate(parseLocalDateTime(objToString(row.get(1))));
                    vo.setBatteryVoltageV(parseBigDecimal(objToString(row.get(2))));
                    vo.setCumulativeFlowM3(parseBigDecimal(objToString(row.get(3))));
                    vo.setAverageVelocityMs(parseBigDecimal(objToString(row.get(4))));
                    vo.setAverageFlowM3s(parseBigDecimal(objToString(row.get(5))));
                    vo.setWaterDepthM(parseBigDecimal(objToString(row.get(6))));
                    fixed.add(vo);
                }
            }
            list = fixed;
        }

        list = list.stream().filter(r -> r.getRecordDate() != null).collect(java.util.stream.Collectors.toList());
        return success(service.importList(list, updateSupport));
    }

    private static boolean isDateBlank(List<EnvHydrologyRecordImportExcelVO> list) {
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
        return null;
    }
}
