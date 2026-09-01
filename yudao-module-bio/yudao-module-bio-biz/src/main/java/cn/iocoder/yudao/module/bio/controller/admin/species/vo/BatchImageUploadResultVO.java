package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 批量图片上传结果 VO
 */
@Data
@Schema(description = "批量图片上传结果")
public class BatchImageUploadResultVO {

    @Schema(description = "ZIP中包含的物种数")
    private Integer totalSpecies;

    @Schema(description = "成功匹配的物种数")
    private Integer matchedSpecies;

    @Schema(description = "未匹配的物种数")
    private Integer unmatchedSpecies;

    @Schema(description = "总图片数")
    private Integer totalImages;

    @Schema(description = "成功上传的图片数")
    private Integer uploadedImages;

    @Schema(description = "未匹配的物种名列表")
    private List<String> unmatchedList;

    @Schema(description = "错误信息")
    private String errorMessage;
}
