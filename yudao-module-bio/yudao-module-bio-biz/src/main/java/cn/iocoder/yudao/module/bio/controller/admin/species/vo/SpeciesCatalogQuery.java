package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;
import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

/** Shared filters keep catalog rows, totals and taxonomy counts in the same scope. */
@Data
@EqualsAndHashCode(callSuper = true)
public class SpeciesCatalogQuery extends PageParam {
    @Schema(description = "中文名、拉丁名或别名关键词")
    private String keyword;
    private String chineseName;
    private String speciesNameLatin;
    private String alias;
    private Long genusId;
    private String phylumName;
    private String className;
    private String orderName;
    private String familyName;
    private String genusName;
    private String protectionLevel;
    private String endangeredLevel;
    private Boolean displayed;
    @Schema(description = "仅在同一属内优先展示有图片的物种")
    private Boolean imageFirst;
    @Schema(description = "分类待完善筛选；门纲目科属中存在缺失")
    private Boolean unclassified;
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;
}
