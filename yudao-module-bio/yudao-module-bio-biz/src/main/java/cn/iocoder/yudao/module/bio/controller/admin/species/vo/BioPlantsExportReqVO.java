package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 植物信息 Excel 导出 Request VO")
@Data
public class BioPlantsExportReqVO {

    @Schema(description = "中文名称", example = "日本枫树")
    private String chineseName;

    @Schema(description = "物种拉丁名", example = "Acer palmatum")
    private String speciesNameLatin;

    @Schema(description = "别名", example = "鸡爪槭")
    private String alias;

    @Schema(description = "属ID", example = "1024")
    private Long genusId;

    @Schema(description = "保护级别", example = "国家二级保护植物")
    private String protectionLevel;

    @Schema(description = "濒危等级", example = "易危（VU）")
    private String endangeredLevel;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

    // 手动添加getter方法，避免Lombok生成的方法无法被识别
    public String getChineseName() {
        return this.chineseName;
    }

    public String getSpeciesNameLatin() {
        return this.speciesNameLatin;
    }

    public String getAlias() {
        return this.alias;
    }

    public Long getGenusId() {
        return this.genusId;
    }

    public String getProtectionLevel() {
        return this.protectionLevel;
    }

    public String getEndangeredLevel() {
        return this.endangeredLevel;
    }

    public LocalDateTime[] getCreateTime() {
        return this.createTime;
    }
}
