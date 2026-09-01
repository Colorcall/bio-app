package cn.iocoder.yudao.module.plant.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 植物物种详情 Response VO")
@Data
public class PlantSpeciesDetailRespVO {

    @Schema(description = "物种ID", required = true, example = "1")
    private Long id;

    @Schema(description = "物种ID", required = true, example = "1")
    private Long plantId;

    @Schema(description = "中文名", required = true, example = "红松")
    private String chineseName;

    @Schema(description = "拉丁名", required = true, example = "Pinus koraiensis")
    private String latinName;

    @Schema(description = "别名", example = "朝鲜松")
    private String alias;

    @Schema(description = "形态特征", example = "常绿乔木，高达40米...")
    private String morphology;

    @Schema(description = "生境描述", example = "生于海拔200-1200米的山地...")
    private String habitat;

    @Schema(description = "分布描述", example = "分布于黑龙江、吉林...")
    private String distributionDescription;

    @Schema(description = "用途", example = "优质木材，种子可食用...")
    private String usage;

    @Schema(description = "保护等级", example = "国家二级保护植物")
    private String protectionLevel;

    @Schema(description = "备注", example = "系统自动创建，需要专家完善信息")
    private String notes;

    @Schema(description = "属名", example = "松属")
    private String genus;

    @Schema(description = "科名", example = "松科")
    private String family;

    @Schema(description = "目名", example = "松柏目")
    private String order;

    @Schema(description = "纲名", example = "松柏纲")
    private String clazz;

    @Schema(description = "门名", example = "裸子植物门")
    private String phylum;

    @Schema(description = "界名", example = "植物界")
    private String kingdom;
}
