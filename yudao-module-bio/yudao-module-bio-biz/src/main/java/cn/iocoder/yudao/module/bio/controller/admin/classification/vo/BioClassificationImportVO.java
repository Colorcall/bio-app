package cn.iocoder.yudao.module.bio.controller.admin.classification.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import javax.validation.constraints.NotEmpty;

/**
 * 生物分类导入 Excel VO
 */
@Data
public class BioClassificationImportVO {

    @ExcelProperty("id")
    private Long id;
    
    // 手动添加 getter 方法
    public Long getId() {
        return id;
    }

    @ExcelProperty("pid")
    private Long pid;
    
    // 手动添加 getter 方法
    public Long getPid() {
        return pid;
    }

    @ExcelProperty("name")
    @NotEmpty(message = "分类名称不能为空")
    private String name;
    
    // 手动添加 getter 方法
    public String getName() {
        return name;
    }

    @ExcelProperty("分类")
    private String parentName;

    @ExcelProperty("门")
    private String phylum;
    
    // 手动添加 getter 方法
    public String getPhylum() {
        return phylum;
    }

    @ExcelProperty("纲")
    private String clazz;
    
    // 手动添加 getter 方法
    public String getClazz() {
        return clazz;
    }

    @ExcelProperty("目")
    private String order;
    
    // 手动添加 getter 方法
    public String getOrder() {
        return order;
    }

    @ExcelProperty("科")
    private String family;
    
    // 手动添加 getter 方法
    public String getFamily() {
        return family;
    }

    @ExcelProperty("属")
    private String genus;
    
    // 手动添加 getter 方法
    public String getGenus() {
        return genus;
    }

    @ExcelProperty("latin")
    private String latin;
    
    // 手动添加 getter 方法
    public String getLatin() {
        return latin;
    }

    @ExcelProperty("类型")
    private String type;
    
    // 手动添加 getter 方法
    public String getType() {
        return type;
    }

    @ExcelProperty("排序")
    private Integer sort;
    
    // 手动添加 getter 方法
    public Integer getSort() {
        return sort;
    }
}
