package cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus;

import cn.iocoder.yudao.framework.excel.core.annotations.DictFormat;
import cn.iocoder.yudao.framework.excel.core.convert.DictConvert;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 生物属 Excel VO
 */
@Data
public class BioGenusExcelVO {

    @ExcelProperty("属ID")
    private Long genusId;

    @ExcelProperty("属名称")
    private String genusName;

    @ExcelProperty("拉丁名")
    private String latinName;

    @ExcelProperty("科名称")
    private String familyName;
    
    @ExcelProperty("目名称")
    private String orderName;
    
    @ExcelProperty("纲名称")
    private String className;
    
    @ExcelProperty("门名称")
    private String phylumName;
    
    @ExcelProperty("界名称")
    private String kingdomName;

    @ExcelProperty("备注")
    private String remark;

    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

}
