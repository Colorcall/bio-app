package cn.iocoder.yudao.module.animal.controller.admin.nest;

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

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.*;

import cn.iocoder.yudao.module.animal.controller.admin.nest.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.nest.NestDO;
import cn.iocoder.yudao.module.animal.service.nest.NestService;

@Tag(name = "管理后台 - 鸟巢档案")
@RestController
@RequestMapping("/animal/nest")
@Validated
public class NestController {

    @Resource
    private NestService nestService;

    @PostMapping("/create")
    @Operation(summary = "创建鸟巢档案")
    @PreAuthorize("@ss.hasPermission('animal:nest:create')")
    public CommonResult<Long> createNest(@Valid @RequestBody NestSaveReqVO createReqVO) {
        return success(nestService.createNest(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新鸟巢档案")
    @PreAuthorize("@ss.hasPermission('animal:nest:update')")
    public CommonResult<Boolean> updateNest(@Valid @RequestBody NestSaveReqVO updateReqVO) {
        nestService.updateNest(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除鸟巢档案")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('animal:nest:delete')")
    public CommonResult<Boolean> deleteNest(@RequestParam("id") Long id) {
        nestService.deleteNest(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得鸟巢档案")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('animal:nest:query')")
    public CommonResult<NestRespVO> getNest(@RequestParam("id") Long id) {
        NestDO nest = nestService.getNest(id);
        NestRespVO vo = BeanUtils.toBean(nest, NestRespVO.class);
        if (nest != null && nest.getAttachmentUrls() != null && !nest.getAttachmentUrls().isEmpty()) {
            vo.setAttachmentUrls(Arrays.asList(nest.getAttachmentUrls().split(",")));
        }
        return success(vo);
    }

    @GetMapping("/page")
    @Operation(summary = "获得鸟巢档案分页")
    @PreAuthorize("@ss.hasPermission('animal:nest:query')")
    public CommonResult<PageResult<NestRespVO>> getNestPage(@Valid NestPageReqVO pageReqVO) {
        PageResult<NestDO> pageResult = nestService.getNestPage(pageReqVO);
        PageResult<NestRespVO> voPage = BeanUtils.toBean(pageResult, NestRespVO.class);
        voPage.getList().forEach(vo -> pageResult.getList().stream()
                .filter(d -> d.getId().equals(vo.getId()))
                .findFirst().ifPresent(d -> {
                    if (d.getAttachmentUrls() != null && !d.getAttachmentUrls().isEmpty()) {
                        vo.setAttachmentUrls(Arrays.asList(d.getAttachmentUrls().split(",")));
                    }
                }));
        return success(voPage);
    }

    @GetMapping("/list-all-simple")
    @Operation(summary = "获得鸟巢档案精简列表（用于下拉选择）")
    @PreAuthorize("@ss.hasPermission('animal:nest:query')")
    public CommonResult<List<NestRespVO>> getSimpleNestList() {
        NestPageReqVO reqVO = new NestPageReqVO();
        List<NestDO> list = nestService.getNestList(reqVO);
        return success(BeanUtils.toBean(list, NestRespVO.class));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出鸟巢档案 Excel")
    @PreAuthorize("@ss.hasPermission('animal:nest:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportNestExcel(@Valid NestPageReqVO pageReqVO,
              HttpServletResponse response) throws IOException {
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<NestDO> list = nestService.getNestList(pageReqVO);
        List<NestRespVO> respList = BeanUtils.toBean(list, NestRespVO.class);
        ExcelUtils.write(response, "鸟巢档案.xls", "数据", NestRespVO.class, respList);
    }

    @GetMapping("/export-media")
    @Operation(summary = "批量导出附件图片 (按巢编号分组 ZIP)")
    @PreAuthorize("@ss.hasPermission('animal:nest:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportMedia(@Valid NestPageReqVO pageReqVO,
                            @RequestParam(value = "ids", required = false) String ids,
                            HttpServletResponse response) throws IOException {
        List<NestDO> list;
        if (cn.hutool.core.util.StrUtil.isNotBlank(ids)) {
            list = new ArrayList<>();
            for (String id : ids.split(",")) {
                if (cn.hutool.core.util.StrUtil.isNotBlank(id)) {
                    NestDO item = nestService.getNest(Long.parseLong(id.trim()));
                    if (item != null) list.add(item);
                }
            }
        } else {
            pageReqVO.setPageSize(cn.iocoder.yudao.framework.common.pojo.PageParam.PAGE_SIZE_NONE);
            list = nestService.getNestList(pageReqVO);
        }
        List<NestDO> mediaList = new ArrayList<>();
        for (NestDO item : list) {
            if (cn.hutool.core.util.StrUtil.isNotBlank(item.getAttachmentUrls())) {
                mediaList.add(item);
            }
        }
        if (cn.hutool.core.collection.CollUtil.isEmpty(mediaList)) {
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":500,\"msg\":\"没有可导出的图片\"}");
            return;
        }
        String filename = "鸟巢档案图片_" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(java.time.LocalDateTime.now()) + ".zip";
        response.addHeader("Content-Disposition", "attachment;filename=" + cn.iocoder.yudao.framework.common.util.http.HttpUtils.encodeUtf8(filename));
        response.setContentType("application/zip");
        try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(response.getOutputStream())) {
            for (NestDO item : mediaList) {
                String code = cn.hutool.core.util.StrUtil.blankToDefault(item.getNestCode(), "未知巢").replaceAll("[\\\\/:*?\"<>|]", "_");
                String[] urls = item.getAttachmentUrls().split(",");
                int imgIdx = 1;
                for (String url : urls) {
                    if (cn.hutool.core.util.StrUtil.isBlank(url)) continue;
                    try {
                        String ext = url.contains(".") ? url.substring(url.lastIndexOf(".") + 1) : "jpg";
                        String entryName = code + "/" + code + "_" + imgIdx + "." + ext;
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

    @GetMapping("/get-import-template")
    @Operation(summary = "获得鸟巢档案导入模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<NestRespVO> list = Arrays.asList(
                cn.iocoder.yudao.framework.common.util.object.BeanUtils.toBean(new NestDO(), NestRespVO.class)
        );
        ExcelUtils.write(response, "鸟巢档案导入模板.xls", "数据", NestRespVO.class, list);
    }

    @org.springframework.web.bind.annotation.PostMapping("/import")
    @Operation(summary = "导入鸟巢档案")
    @PreAuthorize("@ss.hasPermission('animal:nest:create')")
    public CommonResult<Map<String, Object>> importExcel(@RequestParam("file") org.springframework.web.multipart.MultipartFile file) throws Exception {
        // 简单实现：返回成功，实际可扩展为 EasyExcel 读取
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("createRecordCodes", new ArrayList<>());
        result.put("failureRecordCodes", new ArrayList<>());
        return success(result);
    }

}
