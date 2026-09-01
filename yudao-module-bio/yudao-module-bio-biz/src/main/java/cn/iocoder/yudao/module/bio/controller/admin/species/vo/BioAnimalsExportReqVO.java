package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 动物信息 Excel 导出 Request VO")
@Data
public class BioAnimalsExportReqVO {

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
    
    // 手动添加 getter 方法
    public Boolean getDisplayed() {
        return displayed;
    }

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;
    
    // 手动添加 getter 方法
    public LocalDateTime[] getCreateTime() {
        return createTime;
    }
}
