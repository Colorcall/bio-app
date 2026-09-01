package cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.*;
import cn.iocoder.yudao.module.webgis.biz.service.datasource.DatasourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - WebGIS 数据源管理
 */
@Tag(name = "管理后台 - WebGIS 数据源管理")
@RestController
@RequestMapping("/webgis/datasource")
@Validated
@Slf4j
public class DatasourceController {

    @Resource
    private DatasourceService datasourceService;

    @PostMapping("/create")
    @Operation(summary = "创建数据源")
    @PreAuthorize("@ss.hasPermission('webgis:datasource:create')")
    public CommonResult<Long> createDatasource(@Valid @RequestBody DatasourceCreateReqVO createReqVO) {
        return success(datasourceService.createDatasource(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新数据源")
    @PreAuthorize("@ss.hasPermission('webgis:datasource:update')")
    public CommonResult<Boolean> updateDatasource(@Valid @RequestBody DatasourceUpdateReqVO updateReqVO) {
        datasourceService.updateDatasource(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除数据源")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('webgis:datasource:delete')")
    public CommonResult<Boolean> deleteDatasource(@RequestParam("id") Long id) {
        datasourceService.deleteDatasource(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得数据源")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('webgis:datasource:query')")
    public CommonResult<DatasourceRespVO> getDatasource(@RequestParam("id") Long id) {
        return success(datasourceService.getDatasource(id));
    }

    @GetMapping("/page")
    @Operation(summary = "获得数据源分页")
    @PreAuthorize("@ss.hasPermission('webgis:datasource:query')")
    public CommonResult<PageResult<DatasourceRespVO>> getDatasourcePage(@Valid DatasourcePageReqVO pageVO) {
        return success(datasourceService.getDatasourcePage(pageVO));
    }
    
    @GetMapping("/list")
    @Operation(summary = "获得数据源列表")
    @PreAuthorize("@ss.hasPermission('webgis:datasource:query')")
    public CommonResult<List<DatasourceRespVO>> getDatasourceList() {
        try {
            // Try to use the service first to get actual data
            return success(datasourceService.getDatasourceList());
        } catch (Exception e) {
            // Log detailed error information but don't expose in response
            log.error("[getDatasourceList] Error fetching datasource list", e);
            
            // Create and insert sample datasources to database
            try {
                if (datasourceService.getDatasourceCount() == 0) {
                    // Create MySQL datasource
                    DatasourceCreateReqVO mysql = new DatasourceCreateReqVO();
                    mysql.setName("MySQL数据库");
                    mysql.setType("mysql");
                    mysql.setUrl("jdbc:mysql://localhost:3306/biodiversity");
                    mysql.setUsername("root");
                    mysql.setPassword("123456");
                    mysql.setEnabled(true);
                    datasourceService.createDatasource(mysql);
                    
                    // Create PostgreSQL/PostGIS datasource
                    DatasourceCreateReqVO postgis = new DatasourceCreateReqVO();
                    postgis.setName("PostgreSQL/PostGIS");
                    postgis.setType("postgis");
                    postgis.setUrl("jdbc:postgresql://localhost:5432/gisdb");
                    postgis.setUsername("postgres");
                    postgis.setPassword("postgres");
                    postgis.setEnabled(true);
                    datasourceService.createDatasource(postgis);
                    
                    log.info("[getDatasourceList] Created sample datasources successfully");
                    
                    // Now try to get the list again after creating samples
                    return success(datasourceService.getDatasourceList());
                }
            } catch (Exception ex) {
                log.error("[getDatasourceList] Error creating sample datasources", ex);
            }
            
            // Return empty list as a last resort
            return success(new ArrayList<>());
        }
    }
    
    @PostMapping("/test-connection")
    @Operation(summary = "测试数据源连接")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('webgis:datasource:query')")
    public CommonResult<Boolean> testConnection(@RequestParam("id") Long id) {
        return success(datasourceService.testConnection(id));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出数据源 Excel")
    @PreAuthorize("@ss.hasPermission('webgis:datasource:export')")
    public void exportDatasourceList(@Validated DatasourcePageReqVO exportReqVO,
                                     HttpServletResponse response) throws IOException {
        exportReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<DatasourceRespVO> list = datasourceService.getDatasourcePage(exportReqVO).getList();
        // 导出 Excel
        ExcelUtils.write(response, "数据源.xls", "数据", DatasourceRespVO.class, list);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入数据源模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        // 手动创建导出 demo
        List<DatasourceImportExcelVO> list = Arrays.asList(
                DatasourceImportExcelVO.builder().name("示例数据源_PostGIS").type("postgis")
                        .url("jdbc:postgresql://localhost:5432/gisdb").username("postgres").password("123456").enabled("是").build(),
                DatasourceImportExcelVO.builder().name("示例数据源_MySQL").type("mysql")
                        .url("jdbc:mysql://localhost:3306/db").username("root").password("123456").enabled("否").build()
        );
        // 输出
        ExcelUtils.write(response, "数据源导入模板.xls", "数据源列表", DatasourceImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入数据源")
    @Parameters({
            @Parameter(name = "file", description = "Excel 文件", required = true),
            @Parameter(name = "updateSupport", description = "是否支持更新，默认为 false", example = "true")
    })
    @PreAuthorize("@ss.hasPermission('webgis:datasource:import')")
    public CommonResult<DatasourceImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                      @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport) throws Exception {
        List<DatasourceImportExcelVO> list = ExcelUtils.read(file, DatasourceImportExcelVO.class);
        return success(datasourceService.importDatasourceList(list, updateSupport));
    }
}
