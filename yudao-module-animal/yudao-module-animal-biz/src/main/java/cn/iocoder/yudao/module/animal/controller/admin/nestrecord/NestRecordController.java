package cn.iocoder.yudao.module.animal.controller.admin.nestrecord;

import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;

import javax.validation.*;
import javax.servlet.http.*;
import java.util.*;
import java.io.IOException;
import java.util.Arrays;
import java.time.LocalDate;
import org.springframework.web.multipart.MultipartFile;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.*;

import cn.iocoder.yudao.module.animal.controller.admin.nestrecord.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord.NestRecordDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.nest.NestDO;
import cn.iocoder.yudao.module.animal.service.nestrecord.NestRecordService;
import cn.iocoder.yudao.module.animal.service.nest.NestService;

@Tag(name = "管理后台 - 单巢监测记录")
@RestController
@RequestMapping("/animal/nest-record")
@Validated
public class NestRecordController {

    @Resource
    private NestRecordService nestRecordService;

    @Resource
    private NestService nestService;

    @PostMapping("/create")
    @Operation(summary = "创建单巢监测记录")
    @PreAuthorize("@ss.hasPermission('animal:nest-record:create')")
    public CommonResult<Long> createNestRecord(@Valid @RequestBody NestRecordSaveReqVO createReqVO) {
        return success(nestRecordService.createNestRecord(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新单巢监测记录")
    @PreAuthorize("@ss.hasPermission('animal:nest-record:update')")
    public CommonResult<Boolean> updateNestRecord(@Valid @RequestBody NestRecordSaveReqVO updateReqVO) {
        nestRecordService.updateNestRecord(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除单巢监测记录")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('animal:nest-record:delete')")
    public CommonResult<Boolean> deleteNestRecord(@RequestParam("id") Long id) {
        nestRecordService.deleteNestRecord(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得单巢监测记录")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('animal:nest-record:query')")
    public CommonResult<NestRecordRespVO> getNestRecord(@RequestParam("id") Long id) {
        NestRecordDO record = nestRecordService.getNestRecord(id);
        return success(convert(record));
    }

    @GetMapping("/page")
    @Operation(summary = "获得单巢监测记录分页")
    @PreAuthorize("@ss.hasPermission('animal:nest-record:query')")
    public CommonResult<PageResult<NestRecordRespVO>> getNestRecordPage(@Valid NestRecordPageReqVO pageReqVO) {
        PageResult<NestRecordDO> pageResult = nestRecordService.getNestRecordPage(pageReqVO);
        PageResult<NestRecordRespVO> voPage = new PageResult<>(
                convertList(pageResult.getList()), pageResult.getTotal());
        return success(voPage);
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出单巢监测记录 Excel")
    @PreAuthorize("@ss.hasPermission('animal:nest-record:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportNestRecordExcel(@Valid NestRecordPageReqVO pageReqVO,
              HttpServletResponse response) throws IOException {
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<NestRecordDO> list = nestRecordService.getNestRecordList(pageReqVO);
        ExcelUtils.write(response, "单巢监测记录.xls", "数据", NestRecordRespVO.class, convertList(list));
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得单巢监测记录导入模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<NestRecordImportExcelVO> list = Arrays.asList(
                NestRecordImportExcelVO.builder()
                        .nestCode("ZJ-001").location("抓吉").monitorYear(2024).monitorDate("2024-04-15")
                        .isOccupied("是").species("东方白鹳").eggCount(4).chickCount(3).fledgeCount(3)
                        .breedingResult("成功").observer("张三").notes("示例数据").build()
        );
        ExcelUtils.write(response, "单巢监测记录导入模板.xls", "数据", NestRecordImportExcelVO.class, list);
    }

    @GetMapping("/export-media")
    @Operation(summary = "批量导出监测图片 (按巢编号+年度分组 ZIP)")
    @PreAuthorize("@ss.hasPermission('animal:nest-record:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportMedia(@Valid NestRecordPageReqVO pageReqVO,
                            @RequestParam(value = "ids", required = false) String ids,
                            HttpServletResponse response) throws IOException {
        List<NestRecordDO> list;
        if (cn.hutool.core.util.StrUtil.isNotBlank(ids)) {
            list = new ArrayList<>();
            for (String id : ids.split(",")) {
                if (cn.hutool.core.util.StrUtil.isNotBlank(id)) {
                    NestRecordDO item = nestRecordService.getNestRecord(Long.parseLong(id.trim()));
                    if (item != null) list.add(item);
                }
            }
        } else {
            pageReqVO.setPageSize(cn.iocoder.yudao.framework.common.pojo.PageParam.PAGE_SIZE_NONE);
            list = nestRecordService.getNestRecordList(pageReqVO);
        }
        List<NestRecordDO> mediaList = new ArrayList<>();
        for (NestRecordDO item : list) {
            if (cn.hutool.core.util.StrUtil.isNotBlank(item.getAttachmentUrls())) {
                mediaList.add(item);
            }
        }
        if (cn.hutool.core.collection.CollUtil.isEmpty(mediaList)) {
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":500,\"msg\":\"没有可导出的图片\"}");
            return;
        }
        String filename = "单巢监测图片_" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(java.time.LocalDateTime.now()) + ".zip";
        response.addHeader("Content-Disposition", "attachment;filename=" + cn.iocoder.yudao.framework.common.util.http.HttpUtils.encodeUtf8(filename));
        response.setContentType("application/zip");
        try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(response.getOutputStream())) {
            for (NestRecordDO item : mediaList) {
                NestDO nest = nestService.getNest(item.getNestId());
                String code = nest != null ? cn.hutool.core.util.StrUtil.blankToDefault(nest.getNestCode(), "未知巢") : "未知巢";
                code = code.replaceAll("[\\\\/:*?\"<>|]", "_");
                String year = item.getMonitorYear() != null ? item.getMonitorYear().toString() : "未知年份";
                String[] urls = item.getAttachmentUrls().split(",");
                int imgIdx = 1;
                for (String url : urls) {
                    if (cn.hutool.core.util.StrUtil.isBlank(url)) continue;
                    try {
                        String ext = url.contains(".") ? url.substring(url.lastIndexOf(".") + 1) : "jpg";
                        String entryName = code + "_" + year + "/" + code + "_" + year + "_" + imgIdx + "." + ext;
                        zos.putNextEntry(new java.util.zip.ZipEntry(entryName));
                        try (java.io.InputStream is = new java.net.URL(url).openStream()) {
                            byte[] buffer = new byte[4096];
                            int len;
                            while ((len = is.read(buffer)) > 0) zos.write(buffer, 0, len);
                        }
                        zos.closeEntry();
                        imgIdx++;
                    } catch (Exception e) {
                        System.err.println("图片下载失败: " + url + ", " + e.getMessage());
                    }
                }
            }
        }
    }

    @PostMapping("/import")
    @Operation(summary = "导入单巢监测记录")
    @PreAuthorize("@ss.hasPermission('animal:nest-record:create')")
    public CommonResult<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file) throws Exception {
        // 按列索引读取，忽略表头文字差异
        List<Map<Integer, String>> rows = com.alibaba.excel.EasyExcel.read(file.getInputStream())
                .headRowNumber(1).sheet().doReadSync();
        int createCount = 0;
        List<String> failureCodes = new ArrayList<>();
        for (Map<Integer, String> row : rows) {
            String nestCode = trim(row.get(0));
            String location = trim(row.get(1));
            // 定位鸟巢档案
            NestDO nest = nestService.getNestByCodeAndLocation(nestCode, location);
            if (nest == null) {
                failureCodes.add(nestCode + "（" + location + "）：鸟巢档案不存在");
                continue;
            }
            try {
                NestRecordSaveReqVO vo = new NestRecordSaveReqVO();
                vo.setNestId(nest.getId());
                vo.setMonitorYear(parseInt(row.get(2)));
                vo.setMonitorDate(parseDate(row.get(3)));
                vo.setIsOccupied(parseBool(row.get(4)));
                vo.setSpecies(trim(row.get(5)));
                vo.setEggCount(parseInt(row.get(6)));
                vo.setChickCount(parseInt(row.get(7)));
                vo.setFledgeCount(parseInt(row.get(8)));
                vo.setBreedingResult(parseBreedingResult(row.get(9)));
                vo.setObserver(trim(row.get(10)));
                vo.setNotes(trim(row.get(11)));
                if (vo.getMonitorYear() == null) {
                    failureCodes.add(nestCode + "（" + location + "）：监测年度为空");
                    continue;
                }
                nestRecordService.createNestRecord(vo);
                createCount++;
            } catch (Exception e) {
                failureCodes.add(nestCode + "（" + location + "）：" + e.getMessage());
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("createRecordCodes", new ArrayList<>(Collections.nCopies(createCount, "Imported")));
        result.put("updateRecordCodes", new ArrayList<>());
        result.put("failureRecordCodes", failureCodes);
        return success(result);
    }

    private String trim(String v) {
        return v == null ? null : v.trim();
    }

    private Integer parseInt(String v) {
        if (v == null || v.trim().isEmpty()) {
            return null;
        }
        try {
            return (int) Double.parseDouble(v.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDate parseDate(String v) {
        if (v == null || v.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(v.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private Boolean parseBool(String v) {
        if (v == null) {
            return null;
        }
        String s = v.trim();
        return "是".equals(s) || "true".equalsIgnoreCase(s) || "1".equals(s) || "Y".equalsIgnoreCase(s);
    }

    /** 繁殖结果文本/字典值 -> 字典值（1成功/2失败/3未繁殖） */
    private String parseBreedingResult(String v) {
        if (v == null || v.trim().isEmpty()) {
            return null;
        }
        String s = v.trim();
        switch (s) {
            case "成功": return "1";
            case "失败": return "2";
            case "未繁殖": return "3";
            default: return s; // 已是字典值则原样返回
        }
    }

    /** 转换并填充巢编号、地点冗余字段 */
    private NestRecordRespVO convert(NestRecordDO record) {
        if (record == null) {
            return null;
        }
        NestRecordRespVO vo = BeanUtils.toBean(record, NestRecordRespVO.class);
        if (record.getAttachmentUrls() != null && !record.getAttachmentUrls().isEmpty()) {
            vo.setAttachmentUrls(Arrays.asList(record.getAttachmentUrls().split(",")));
        }
        NestDO nest = nestService.getNest(record.getNestId());
        if (nest != null) {
            vo.setNestCode(nest.getNestCode());
            vo.setLocation(nest.getLocation());
        }
        return vo;
    }

    private List<NestRecordRespVO> convertList(List<NestRecordDO> list) {
        List<NestRecordRespVO> result = new ArrayList<>();
        for (NestRecordDO record : list) {
            result.add(convert(record));
        }
        return result;
    }

}
