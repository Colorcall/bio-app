package cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;


import java.time.LocalDateTime;

@Schema(description = "管理后台 - WebGIS 数据源 Response VO")
@Data
@ExcelIgnoreUnannotated
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class DatasourceRespVO extends DatasourceBaseVO {
    private static final long serialVersionUID = 1L;

    @Schema(description = "数据源编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @ExcelProperty("数据源编号")
    private Long id;

    @Schema(description = "租户编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Long tenantId;

    @Schema(description = "数据源名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "PostGIS数据库")
    @ExcelProperty("数据源名称")
    private String name;

    @Schema(description = "数据源类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "postgis")
    @ExcelProperty("数据源类型")
    private String type;

    @Schema(description = "连接URL", requiredMode = Schema.RequiredMode.REQUIRED, example = "jdbc:postgresql://localhost:5432/gisdb")
    @ExcelProperty("连接URL")
    private String url;

    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED, example = "postgres")
    @ExcelProperty("用户名")
    private String username;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

}
