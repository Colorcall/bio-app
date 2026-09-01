package cn.iocoder.yudao.module.animal.controller.admin.birdnest;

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
import static cn.iocoder.yudao.module.animal.enums.ErrorCodeConstants_birdnest.*;

import cn.iocoder.yudao.module.animal.controller.admin.birdnest.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdnest.BirdNestDO;
import cn.iocoder.yudao.module.animal.service.birdnest.BirdNestService;

@Tag(name = "管理后台 - 鸟巢监测统计")
@RestController
@RequestMapping("/animal/bird-nest")
@Validated
public class BirdNestController {

    @Resource
    private BirdNestService birdNestService;

    @PostMapping("/create")
    @Operation(summary = "创建鸟巢监测统计")
    @PreAuthorize("@ss.hasPermission('animal:bird-nest:create')")
    public CommonResult<Long> createBirdNest(@Valid @RequestBody BirdNestSaveReqVO createReqVO) {
        return success(birdNestService.createBirdNest(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新鸟巢监测统计")
    @PreAuthorize("@ss.hasPermission('animal:bird-nest:update')")
    public CommonResult<Boolean> updateBirdNest(@Valid @RequestBody BirdNestSaveReqVO updateReqVO) {
        birdNestService.updateBirdNest(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除鸟巢监测统计")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('animal:bird-nest:delete')")
    public CommonResult<Boolean> deleteBirdNest(@RequestParam("id") Long id) {
        birdNestService.deleteBirdNest(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得鸟巢监测统计")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('animal:bird-nest:query')")
    public CommonResult<BirdNestRespVO> getBirdNest(@RequestParam("id") Long id) {
        BirdNestDO birdNest = birdNestService.getBirdNest(id);
        BirdNestRespVO vo = BeanUtils.toBean(birdNest, BirdNestRespVO.class);
        if (birdNest != null && birdNest.getAttachmentUrls() != null && !birdNest.getAttachmentUrls().isEmpty()) {
            vo.setAttachmentUrls(Arrays.asList(birdNest.getAttachmentUrls().split(",")));
        }
        return success(vo);
    }

    @GetMapping("/page")
    @Operation(summary = "获得鸟巢监测统计分页")
    @PreAuthorize("@ss.hasPermission('animal:bird-nest:query')")
    public CommonResult<PageResult<BirdNestRespVO>> getBirdNestPage(@Valid BirdNestPageReqVO pageReqVO) {
        PageResult<BirdNestDO> pageResult = birdNestService.getBirdNestPage(pageReqVO);
        PageResult<BirdNestRespVO> voPage = BeanUtils.toBean(pageResult, BirdNestRespVO.class);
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
    @Operation(summary = "导出鸟巢监测统计 Excel")
    @PreAuthorize("@ss.hasPermission('animal:bird-nest:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportBirdNestExcel(@Valid BirdNestPageReqVO pageReqVO,
              HttpServletResponse response) throws IOException {
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<BirdNestDO> list = birdNestService.getBirdNestList(pageReqVO);
        List<BirdNestRespVO> respList = BeanUtils.toBean(list, BirdNestRespVO.class);
        // 导出 Excel
        ExcelUtils.write(response, "鸟巢监测统计.xls", "数据", BirdNestRespVO.class, respList);
    }

    @GetMapping("/export-media")
    @Operation(summary = "批量导出附件图片 (按地点分组 ZIP)")
    @PreAuthorize("@ss.hasPermission('animal:bird-nest:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportMedia(@Valid BirdNestPageReqVO pageReqVO,
                            @RequestParam(value = "ids", required = false) String ids,
                            HttpServletResponse response) throws IOException {
        List<BirdNestDO> list;
        if (cn.hutool.core.util.StrUtil.isNotBlank(ids)) {
            list = new ArrayList<>();
            for (String id : ids.split(",")) {
                if (cn.hutool.core.util.StrUtil.isNotBlank(id)) {
                    BirdNestDO item = birdNestService.getBirdNest(Long.parseLong(id.trim()));
                    if (item != null) {
                        list.add(item);
                    }
                }
            }
        } else {
            pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
            list = birdNestService.getBirdNestList(pageReqVO);
        }
        
        // 1. 过滤出有图片的记录
        List<BirdNestDO> mediaList = new ArrayList<>();
        for (BirdNestDO item : list) {
            if (cn.hutool.core.util.StrUtil.isNotBlank(item.getAttachmentUrls())) {
                mediaList.add(item);
            }
        }
        
        if (cn.hutool.core.collection.CollUtil.isEmpty(mediaList)) {
            throw exception(BIRD_NEST_MEDIA_EXPORT_EMPTY);
        }

        // 2. 准备 ZIP 下载
        String filename = "鸟巢监测图片_" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(java.time.LocalDateTime.now()) + ".zip";
        response.addHeader("Content-Disposition", "attachment;filename=" + cn.iocoder.yudao.framework.common.util.http.HttpUtils.encodeUtf8(filename));
        response.setContentType("application/zip");

        try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(response.getOutputStream())) {
            for (BirdNestDO item : mediaList) {
                String location = cn.hutool.core.util.StrUtil.blankToDefault(item.getLocation(), "未知地点").replaceAll("[\\\\/:*?\"<>|]", "_");
                String year = item.getMonitorYear() != null ? item.getMonitorYear().toString() : "未知年份";
                String[] urls = item.getAttachmentUrls().split(",");
                
                int imgIdx = 1;
                for (String url : urls) {
                    if (cn.hutool.core.util.StrUtil.isBlank(url)) continue;
                    try {
                        String ext = "jpg";
                        if (url.contains(".")) {
                            ext = url.substring(url.lastIndexOf(".") + 1);
                        }
                        String entryName = location + "/" + location + "_" + year + "_" + item.getId() + "_" + imgIdx + "." + ext;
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
    @Operation(summary = "获得鸟巢监测统计导入模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<BirdNestImportExcelVO> list = Arrays.asList(
                new BirdNestImportExcelVO("抓吉", 2024, 44, 35, 97, 7, 6, "备注信息")
        );
        ExcelUtils.write(response, "鸟巢监测统计导入模板.xls", "数据", BirdNestImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入鸟巢监测统计")
    @PreAuthorize("@ss.hasPermission('animal:bird-nest:create')")
    public CommonResult<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file) throws Exception {
        // 使用更灵活的读取方式，忽略表头文字差异，按列索引读取
        List<Map<Integer, String>> list = com.alibaba.excel.EasyExcel.read(file.getInputStream()).headRowNumber(1).sheet().doReadSync();
        
        int createCount = 0;
        StringBuilder errorMsg = new StringBuilder();
        for (Map<Integer, String> row : list) {
            String location = row.get(0);
            if (location == null || location.trim().isEmpty()) {
                continue;
            }
            try {
                BirdNestSaveReqVO reqVO = new BirdNestSaveReqVO();
                reqVO.setLocation(location.trim());
                try { reqVO.setMonitorYear(row.get(1) != null ? Integer.parseInt(row.get(1).trim().split("\\.")[0]) : null); } catch (Exception e) {}
                try { reqVO.setTotalNests(row.get(2) != null ? Integer.parseInt(row.get(2).trim().split("\\.")[0]) : 0); } catch (Exception e) {}
                try { reqVO.setActiveNests(row.get(3) != null ? Integer.parseInt(row.get(3).trim().split("\\.")[0]) : 0); } catch (Exception e) {}
                try { reqVO.setChickCount(row.get(4) != null ? Integer.parseInt(row.get(4).trim().split("\\.")[0]) : 0); } catch (Exception e) {}
                try { reqVO.setWinterSupplement(row.get(5) != null ? Integer.parseInt(row.get(5).trim().split("\\.")[0]) : 0); } catch (Exception e) {}
                try { reqVO.setWinterActiveNests(row.get(6) != null ? Integer.parseInt(row.get(6).trim().split("\\.")[0]) : 0); } catch (Exception e) {}
                reqVO.setNotes(row.get(7));

                birdNestService.createBirdNest(reqVO);
                createCount++;
            } catch (Exception e) {
                errorMsg.append("地点[").append(location).append("]导入失败: ").append(e.getMessage()).append("; ");
            }
        }
        
        if (createCount == 0) {
            throw cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception(new cn.iocoder.yudao.framework.common.exception.ErrorCode(400, "未读取到任何有效数据，请检查：1.模板列名是否被修改 2.第一列(地点)是否填写。错误详情: " + errorMsg.toString()));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("createRecordCodes", new ArrayList<>(Collections.nCopies(createCount, "Imported")));
        result.put("updateRecordCodes", new ArrayList<>());
        result.put("failureRecordCodes", new HashMap<>());
        return success(result);
    }

}
