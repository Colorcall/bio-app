package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 真菌信息 Excel 导出 Request VO")
@Data
public class BioFungiExportReqVO {

    @Schema(description = "中文名称", example = "松茸")
    private String chineseName;

    @Schema(description = "物种拉丁名", example = "Tricholoma matsutake")
    private String speciesNameLatin;

    @Schema(description = "别名", example = "松口蘑")
    private String alias;

    @Schema(description = "属ID", example = "1024")
    private Long genusId;

    @Schema(description = "保护级别", example = "国家二级保护")
    private String protectionLevel;

    @Schema(description = "濒危等级", example = "易危 (VU)")
    private String endangeredLevel;

    @Schema(description = "是否显示", example = "true")
    private Boolean displayed;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

    // 手动添加getter
    public String getChineseName() {return chineseName;}
    public String getSpeciesNameLatin() {return speciesNameLatin;}
    public String getAlias() {return alias;}
    public Long getGenusId() {return genusId;}
    public String getProtectionLevel() {return protectionLevel;}
    public String getEndangeredLevel() {return endangeredLevel;}
    public Boolean getDisplayed() {return displayed;}
    public LocalDateTime[] getCreateTime() {return createTime;}
}
