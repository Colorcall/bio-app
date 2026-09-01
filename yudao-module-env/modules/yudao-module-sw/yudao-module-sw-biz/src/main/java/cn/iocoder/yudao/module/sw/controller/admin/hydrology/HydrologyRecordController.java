package cn.iocoder.yudao.module.sw.controller.admin.hydrology;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sw.controller.admin.hydrology.vo.*;
import cn.iocoder.yudao.module.sw.convert.hydrology.HydrologyRecordConvert;
import cn.iocoder.yudao.module.sw.dal.dataobject.hydrology.HydrologyRecordDO;
import cn.iocoder.yudao.module.sw.service.hydrology.HydrologyRecordService;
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

@Tag(name = "水文监测管理")
@RestController
@RequestMapping("/sw/hydrology")
@Validated
public class HydrologyRecordController {

    @Resource
    private HydrologyRecordService hydrologyRecordService;

    @PostMapping("/create")
    @Operation(summary = "创建水文监测记录")
    public CommonResult<Long> create(@Valid @RequestBody HydrologyRecordCreateReqVO createReqVO) {
        return success(hydrologyRecordService.create(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新水文监测记录")
    public CommonResult<Boolean> update(@Valid @RequestBody HydrologyRecordUpdateReqVO updateReqVO) {
        hydrologyRecordService.update(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除水文监测记录")
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        hydrologyRecordService.delete(id);
        return success(true);
    }

    @DeleteMapping("/delete-batch")
    @Operation(summary = "批量删除水文监测记录")
    public CommonResult<Boolean> deleteBatch(@RequestBody List<Long> ids) {
        hydrologyRecordService.deleteBatch(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得水文监测记录")
    public CommonResult<HydrologyRecordRespVO> get(@RequestParam("id") Long id) {
        HydrologyRecordDO record = hydrologyRecordService.get(id);
        return success(HydrologyRecordConvert.INSTANCE.convert(record));
    }

    @GetMapping("/page")
    @Operation(summary = "获得水文监测记录分页")
    public CommonResult<PageResult<HydrologyRecordRespVO>> getPage(@Valid HydrologyRecordPageReqVO pageReqVO) {
        PageResult<HydrologyRecordDO> pageResult = hydrologyRecordService.getPage(pageReqVO);
        return success(HydrologyRecordConvert.INSTANCE.convertPage(pageResult));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出水文监测记录 Excel")
    public void exportExcel(@Valid HydrologyRecordPageReqVO reqVO, HttpServletResponse response) throws IOException {
        List<HydrologyRecordDO> list = hydrologyRecordService.getList(reqVO);
        List<HydrologyRecordRespVO> data = HydrologyRecordConvert.INSTANCE.convertList(list);
        ExcelUtils.write(response, "水文监测记录.xls", "数据", HydrologyRecordRespVO.class, data);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入水文监测记录模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<HydrologyRecordImportExcelVO> list = new ArrayList<>();
        HydrologyRecordImportExcelVO example = new HydrologyRecordImportExcelVO();
        example.setStationName("三江国家保护区");
        example.setRecordDate(LocalDateTime.now());
        example.setBatteryVoltageV(new BigDecimal("12.5"));
        example.setCumulativeFlowM3(new BigDecimal("1000.000"));
        example.setAverageVelocityMs(new BigDecimal("1.5"));
        example.setAverageFlowM3s(new BigDecimal("2.5"));
        example.setWaterDepthM(new BigDecimal("3.5"));
        list.add(example);
        ExcelUtils.write(response, "水文监测记录导入模板.xls", "水文监测记录", HydrologyRecordImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入水文监测记录")
    public CommonResult<HydrologyRecordImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                                 @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport) throws Exception {
        byte[] bytes = file.getBytes();
        
        List<HydrologyRecordImportExcelVO> list = null;
        boolean needFallback = false;
        try {
            list = EasyExcel
                    .read(new ByteArrayInputStream(bytes), HydrologyRecordImportExcelVO.class, null)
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
            List<HydrologyRecordImportExcelVO> fixed = new ArrayList<>();
            if (rows != null) {
                for (Map<Integer, Object> row : rows) {
                    if (row == null || row.isEmpty()) continue;
                    HydrologyRecordImportExcelVO vo = new HydrologyRecordImportExcelVO();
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
                    vo.setCumulativeFlowM3(parseBigDecimal(objToString(row.get(3))));
                    vo.setAverageVelocityMs(parseBigDecimal(objToString(row.get(4))));
                    vo.setAverageFlowM3s(parseBigDecimal(objToString(row.get(5))));
                    vo.setWaterDepthM(parseBigDecimal(objToString(row.get(6))));
                    fixed.add(vo);
                }
            }
            list = fixed;
        }
        
        list = list.stream()
                .filter(record -> record.getRecordDate() != null)
                .collect(java.util.stream.Collectors.toList());
        
        return success(hydrologyRecordService.importHydrologyRecordList(list, updateSupport));
    }
    
    private static boolean isDateBlank(List<HydrologyRecordImportExcelVO> list) {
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
        
        try { 
            return LocalDateTime.parse(v + "-01 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); 
        } catch (Exception ignore) {}
        try { 
            return LocalDateTime.parse(v.replace("/", "-") + "-01 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); 
        } catch (Exception ignore) {}
        
        return null;
    }
}
