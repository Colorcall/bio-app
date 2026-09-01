package cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * WebGIS 数据源 Excel 导入 VO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = false)
public class DatasourceImportExcelVO {

    @ExcelProperty("数据源名称")
    private String name;

    @ExcelProperty("数据源类型")
    private String type;

    @ExcelProperty("连接URL")
    private String url;

    @ExcelProperty("用户名")
    private String username;

    @ExcelProperty("密码")
    private String password;

    @ExcelProperty("是否启用")
    private String enabled; // 导入时可能用 "是"/"否" 或 "true"/"false"

    @ExcelProperty("配置信息")
    private String config;

    @ExcelProperty("测试查询语句")
    private String testQuery;
}
