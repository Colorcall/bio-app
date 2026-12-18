package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 动物信息 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioAnimalsRespVO extends BioAnimalsBaseVO {

    private Boolean classificationIncomplete;

    @Schema(description = "动物ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private Long animalId;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;

    @Schema(description = "更新时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime updateTime;

    @Schema(description = "属名称", example = "松鼠属")
    private String genusName;

    @Schema(description = "科名称", example = "松鼠科")
    private String familyName;

    @Schema(description = "目名称", example = "啮齿目")
    private String orderName;

    @Schema(description = "纲名称", example = "哺乳纲")
    private String className;

    @Schema(description = "门名称", example = "脊索动物门")
    private String phylumName;

    @Schema(description = "记录时间")
    @ExcelProperty(value = "记录时间")
    private LocalDateTime recordTime;

}
