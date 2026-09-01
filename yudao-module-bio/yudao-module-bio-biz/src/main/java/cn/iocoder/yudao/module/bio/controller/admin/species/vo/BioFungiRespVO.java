package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 真菌信息 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioFungiRespVO extends BioFungiBaseVO {

    @Schema(description = "真菌ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private Long fungiId;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;

    @Schema(description = "更新时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime updateTime;

    @Schema(description = "记录时间")
    private LocalDateTime recordTime;

    @Schema(description = "门名称", example = "某门")
    @ExcelProperty(value = "门")
    private String phylumName;

    @Schema(description = "纲名称", example = "某纲")
    @ExcelProperty(value = "纲")
    private String className;

    @Schema(description = "目名称", example = "某目")
    @ExcelProperty(value = "目")
    private String orderName;

    @Schema(description = "科名称", example = "某科")
    @ExcelProperty(value = "科")
    private String familyName;

    @Schema(description = "属名称", example = "某属")
    @ExcelProperty(value = "属")
    private String genusName;
}
