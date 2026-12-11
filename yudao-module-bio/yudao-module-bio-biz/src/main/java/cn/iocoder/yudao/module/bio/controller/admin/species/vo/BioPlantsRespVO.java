package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 植物信息 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioPlantsRespVO extends BioPlantsBaseVO {

    private Boolean classificationIncomplete;

    @Schema(description = "植物ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private Integer plantId;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;

    @Schema(description = "更新时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime updateTime;

    @Schema(description = "门名称", example = "被子植物门")
    @ExcelProperty(value = "门")
    private String phylumName;

    @Schema(description = "纲名称", example = "双子叶植物纲")
    @ExcelProperty(value = "纲")
    private String className;

    @Schema(description = "目名称", example = "无患子目")
    @ExcelProperty(value = "目")
    private String orderName;

    @Schema(description = "科名称", example = "槭树科")
    @ExcelProperty(value = "科")
    private String familyName;

    @Schema(description = "属名称", example = "槭树属")
    @ExcelProperty(value = "属")
    private String genusName;

    @Schema(description = "记录时间")
    @ExcelProperty(value = "记录时间")
    private LocalDateTime recordTime;

}
