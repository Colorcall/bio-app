package cn.iocoder.yudao.module.bio.controller.admin.search.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 统一搜索结果项")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchItemVO {

    @Schema(description = "物种类型", example = "animal")
    private String type;

    @Schema(description = "物种ID", example = "1")
    private Long id;

    @Schema(description = "中文名", example = "东北虎")
    private String chineseName;

    @Schema(description = "拉丁名", example = "Panthera tigris altaica")
    private String latinName;

    @Schema(description = "别名", example = "西伯利亚虎")
    private String alias;

    @Schema(description = "图片URL", example = "https://example.com/image.jpg")
    private String imageUrl;
}
