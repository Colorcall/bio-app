package cn.iocoder.yudao.module.bio.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 最近添加的物种 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BioRecentSpeciesRespVO {

    @Schema(description = "物种ID", example = "1")
    private Long id;

    @Schema(description = "中文名", example = "银杏")
    private String chineseName;

    @Schema(description = "拉丁学名", example = "Ginkgo biloba")
    private String latinName;

    @Schema(description = "物种类型", example = "plant")
    private String speciesType;

    @Schema(description = "保护级别", example = "国家一级保护")
    private String protectionLevel;

    @Schema(description = "图片URL", example = "https://example.com/image.jpg")
    private String imageUrl;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

}
