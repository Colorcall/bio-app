package cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * WebGIS 数据源基础 VO，提供给添加、修改、查询等操作使用
 * 
 * @author Cascade
 */
@Data
public class DatasourceBaseVO implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "数据源名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "PostGIS数据库")
    @NotEmpty(message = "数据源名称不能为空")
    @Size(max = 100, message = "数据源名称长度不能超过100")
    private String name;

    @Schema(description = "数据源类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "postgis")
    @NotEmpty(message = "数据源类型不能为空")
    @Size(max = 50, message = "数据源类型长度不能超过50")
    @Pattern(regexp = "^(postgis|geoserver|mysql|oracle|sqlserver)$", 
             message = "数据源类型必须是: postgis, geoserver, mysql, oracle, sqlserver 之一")
    private String type;

    @Schema(description = "连接URL", requiredMode = Schema.RequiredMode.REQUIRED, example = "jdbc:postgresql://localhost:5432/postgis")
    @NotEmpty(message = "连接URL不能为空")
    @Size(max = 500, message = "连接URL长度不能超过500")
    @Pattern(regexp = "^(jdbc:|http://|https://).*", 
             message = "连接URL格式不正确，必须以 jdbc:、http:// 或 https:// 开头")
    private String url;

    @Schema(description = "用户名", example = "postgres")
    @Size(max = 100, message = "用户名长度不能超过100")
    private String username;

    @Schema(description = "密码", example = "password123")
    @Size(max = 200, message = "密码长度不能超过200")
    private String password;

    @Schema(description = "其他配置，JSON格式", example = "{\"schema\": \"public\", \"sslMode\": \"disable\"}")
    private String config;

    @Schema(description = "是否启用", example = "true")
    @NotNull(message = "是否启用不能为空")
    private Boolean enabled;

    @Schema(description = "测试连接的查询语句", example = "SELECT 1")
    @Size(max = 500, message = "测试查询语句长度不能超过500")
    private String testQuery;
}
