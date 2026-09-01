package cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 图层 Excel 导入 VO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LayerImportExcelVO {

    @ExcelProperty("图层名称")
    private String name;

    @ExcelProperty("图层类型")
    private String type;

    @ExcelProperty("提供方")
    private String providerType;

    @ExcelProperty("服务类型")
    private String serviceType;

    @ExcelProperty("工作空间")
    private String workspace;

    @ExcelProperty("GeoServer图层名")
    private String layerName;

    @ExcelProperty("图层URL")
    private String url;

    @ExcelProperty("显示顺序")
    private Integer order;

    @ExcelProperty("是否可见")
    private String visible;

    @ExcelProperty("图层配置")
    private String config;

    @ExcelProperty("数据源ID")
    private Long datasourceId;
}
