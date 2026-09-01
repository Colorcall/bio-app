package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 真菌信息分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioFungiPageReqVO extends PageParam {

    @Schema(description = "中文名称", example = "松茸")
    private String chineseName;

    @Schema(description = "物种拉丁名", example = "Tricholoma matsutake")
    private String speciesNameLatin;

    @Schema(description = "别名", example = "松口蘑")
    private String alias;

    @Schema(description = "属ID", example = "1024")
    private Long genusId;

    @Schema(description = "门名称", example = "担子菌门")
    private String phylumName;

    @Schema(description = "纲名称", example = "伞菌纲")
    private String className;

    @Schema(description = "目名称", example = "伞菌目")
    private String orderName;

    @Schema(description = "科名称", example = "口蘑科")
    private String familyName;

    @Schema(description = "属名称", example = "口蘑属")
    private String genusName;

    @Schema(description = "保护级别", example = "国家二级保护")
    private String protectionLevel;

    @Schema(description = "濒危等级", example = "易危 (VU)")
    private String endangeredLevel;

    @Schema(description = "是否显示", example = "true")
    private Boolean displayed;

    @Schema(description = "是否优先展示有图片的数据", example = "true")
    private Boolean imageFirst;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

    // 手动添加getter，避免某些环境下反射问题
    public String getChineseName() {return chineseName;}
    public String getSpeciesNameLatin() {return speciesNameLatin;}
    public String getAlias() {return alias;}
    public Long getGenusId() {return genusId;}
    public String getPhylumName() {return phylumName;}
    public String getClassName() {return className;}
    public String getOrderName() {return orderName;}
    public String getFamilyName() {return familyName;}
    public String getGenusName() {return genusName;}
    public String getProtectionLevel() {return protectionLevel;}
    public String getEndangeredLevel() {return endangeredLevel;}
    public Boolean getDisplayed() {return displayed;}
    public Boolean getImageFirst() {return imageFirst;}
    public LocalDateTime[] getCreateTime() {return createTime;}
}
