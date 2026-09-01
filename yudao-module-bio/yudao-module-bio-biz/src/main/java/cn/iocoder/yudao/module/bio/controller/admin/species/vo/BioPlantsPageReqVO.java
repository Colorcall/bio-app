package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 植物信息分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioPlantsPageReqVO extends PageParam {

    @Schema(description = "中文名称", example = "日本枫树")
    private String chineseName;

    @Schema(description = "物种拉丁名", example = "Acer palmatum")
    private String speciesNameLatin;

    @Schema(description = "别名", example = "鸡爪槭")
    private String alias;

    @Schema(description = "属ID", example = "1024")
    private Long genusId;

    @Schema(description = "门名称", example = "被子植物门")
    private String phylumName;

    @Schema(description = "纲名称", example = "木兰纲")
    private String className;

    @Schema(description = "目名称", example = "蔷薇目")
    private String orderName;

    @Schema(description = "科名称", example = "蔷薇科")
    private String familyName;

    @Schema(description = "属名称", example = "苹果属")
    private String genusName;

    @Schema(description = "保护级别", example = "国家二级保护植物")
    private String protectionLevel;

    @Schema(description = "濒危等级", example = "易危（VU）")
    private String endangeredLevel;

    @Schema(description = "是否显示", example = "true")
    private Boolean displayed;

    @Schema(description = "是否优先展示有图片的数据", example = "true")
    private Boolean imageFirst;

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

public String getPhylumName() {
    return this.phylumName;
}

public String getClassName() {
    return this.className;
}

public String getOrderName() {
    return this.orderName;
}

public String getFamilyName() {
    return this.familyName;
}

public String getGenusName() {
    return this.genusName;
}

public String getProtectionLevel() {
    return this.protectionLevel;
}

public String getEndangeredLevel() {
    return this.endangeredLevel;
}

public Boolean getDisplayed() {
    return this.displayed;
}

public Boolean getImageFirst() {
    return this.imageFirst;
}

public LocalDateTime[] getCreateTime() {
    return this.createTime;
}
}
