package cn.iocoder.yudao.module.portal.biz.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Portal 物种响应 VO
 * 
 * 对应React网站的Species接口
 */
@Schema(description = "Portal - 物种响应 VO")
@Data
public class PortalSpeciesRespVO {

    @Schema(description = "物种ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Long id;

    @Schema(description = "中文名", requiredMode = Schema.RequiredMode.REQUIRED, example = "大角鸮")
    private String name;

    @Schema(description = "学名", requiredMode = Schema.RequiredMode.REQUIRED, example = "Bubo virginianus")
    private String scientificName;

    @Schema(description = "别名", example = "猫头鹰")
    private String alias;

    @Schema(description = "主图片URL", requiredMode = Schema.RequiredMode.REQUIRED)
    private String image;

    @Schema(description = "状态: Common-常见, Rare-稀有, Endangered-濒危, Protected-受保护")
    private String status;

    @Schema(description = "分类: birds-鸟类, mammals-哺乳动物, plants-植物, insects-昆虫, amphibians-两栖动物, fungi-真菌")
    private String category;

    @Schema(description = "形态描述")
    private String morphology;

    @Schema(description = "栖息地")
    private String habitat;

    @Schema(description = "分布描述")
    private String distributionDescription;

    @Schema(description = "用途信息")
    private String usageInfo;

    @Schema(description = "保护等级")
    private String protectionLevel;

    @Schema(description = "濒危等级")
    private String endangeredLevel;

    @Schema(description = "备注")
    private String notes;

    @Schema(description = "额外图片集合（包含URL和中文标签）")
    private List<ImageInfo> additionalImages;

    // 生物分类信息
    @Schema(description = "界")
    private String kingdom;

    @Schema(description = "门")
    private String phylum;

    @Schema(description = "纲")
    private String clazz;

    @Schema(description = "目")
    private String orderName;

    @Schema(description = "科")
    private String family;

    @Schema(description = "属")
    private String genus;

    /**
     * 图片信息内部类
     */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Schema(description = "图片信息")
    public static class ImageInfo {
        @Schema(description = "图片URL", requiredMode = Schema.RequiredMode.REQUIRED)
        private String url;
        
        @Schema(description = "图片标签（中文）", requiredMode = Schema.RequiredMode.REQUIRED, example = "茎图片")
        private String label;
        
        @Schema(description = "图片类型（英文）", requiredMode = Schema.RequiredMode.REQUIRED, example = "stem")
        private String type;
    }
}
