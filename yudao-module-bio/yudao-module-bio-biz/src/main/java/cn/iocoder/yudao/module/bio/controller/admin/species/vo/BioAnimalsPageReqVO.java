package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 动物信息分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioAnimalsPageReqVO extends PageParam {

    @Schema(description = "中文名称", example = "欧亚红松鼠")
    private String chineseName;
    
    // 手动添加 getter 方法
    public String getChineseName() {
        return chineseName;
    }

    @Schema(description = "物种拉丁名", example = "Sciurus vulgaris")
    private String speciesNameLatin;
    
    // 手动添加 getter 方法
    public String getSpeciesNameLatin() {
        return speciesNameLatin;
    }

    @Schema(description = "别名", example = "欧洲红松鼠")
    private String alias;
    
    // 手动添加 getter 方法
    public String getAlias() {
        return alias;
    }

    @Schema(description = "属ID", example = "1024")
    private Long genusId;
    
    // 手动添加 getter 方法
    public Long getGenusId() {
        return genusId;
    }

    @Schema(description = "门名称", example = "脊索动物门")
    private String phylumName;
    
    public String getPhylumName() {
        return phylumName;
    }

    @Schema(description = "纲名称", example = "哺乳纲")
    private String className;
    
    public String getClassName() {
        return className;
    }

    @Schema(description = "目名称", example = "食肉目")
    private String orderName;
    
    public String getOrderName() {
        return orderName;
    }

    @Schema(description = "科名称", example = "猫科")
    private String familyName;
    
    public String getFamilyName() {
        return familyName;
    }

    @Schema(description = "属名称", example = "豹属")
    private String genusName;
    
    public String getGenusName() {
        return genusName;
    }

    @Schema(description = "保护级别", example = "国家二级保护动物")
    private String protectionLevel;
    
    // 手动添加 getter 方法
    public String getProtectionLevel() {
        return protectionLevel;
    }

    @Schema(description = "濒危等级", example = "近危（NT）")
    private String endangeredLevel;
    
    // 手动添加 getter 方法
    public String getEndangeredLevel() {
        return endangeredLevel;
    }

    @Schema(description = "是否显示", example = "true")
    private Boolean displayed;

    @Schema(description = "是否优先展示有图片的数据", example = "true")
    private Boolean imageFirst;
    
    // 手动添加 getter 方法
    public Boolean getDisplayed() {
        return displayed;
    }

    public Boolean getImageFirst() {
        return imageFirst;
    }

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;
    
    // 手动添加 getter 方法
    public LocalDateTime[] getCreateTime() {
        return createTime;
    }

}
