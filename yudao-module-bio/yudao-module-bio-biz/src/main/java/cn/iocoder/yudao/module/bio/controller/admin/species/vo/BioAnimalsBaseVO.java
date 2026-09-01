package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

/**
 * 动物信息 Base VO，提供给添加、修改、详情的子 VO 使用
 * 如果子 VO 存在差异的字段，请不要添加到这里，影响 Swagger 文档生成
 */
@Data
public class BioAnimalsBaseVO {

    @Schema(description = "属ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "属ID不能为空")
    private Long genusId;
    
    // 手动添加 getter 方法
    public Long getGenusId() {
        return genusId;
    }

    @Schema(description = "物种拉丁名", requiredMode = Schema.RequiredMode.REQUIRED, example = "Sciurus vulgaris")
    @NotEmpty(message = "物种拉丁名不能为空")
    private String speciesNameLatin;

    @Schema(description = "中文名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "欧亚红松鼠")
    @NotEmpty(message = "中文名称不能为空")
    private String chineseName;

    @Schema(description = "别名", example = "欧洲红松鼠")
    private String alias;

    @Schema(description = "形态特征", example = "体型中等，头部圆形，耳朵有明显的毛簇")
    private String morphology;

    @Schema(description = "栖息地", example = "主要栖息于针叶林和针阔混交林中")
    private String habitat;

    @Schema(description = "分布描述", example = "广泛分布于欧洲和亚洲北部地区")
    private String distributionDescription;

    @Schema(description = "用途", example = "观赏价值高，在某些地区也作为毛皮动物")
    private String usageInfo;

    @Schema(description = "保护级别", example = "国家二级保护动物")
    private String protectionLevel;

    @Schema(description = "濒危等级", example = "近危（NT）")
    private String endangeredLevel;

    @Schema(description = "是否显示", example = "true")
    private Boolean displayed;

    @Schema(description = "创建者姓名", example = "张三")
    private String creatorName;

    @Schema(description = "备注", example = "野外数量正在减少")
    private String remark;

    @Schema(description = "外观图片URL", example = "https://example.com/appearance.jpg")
    private String appearanceImageUrl;

    @Schema(description = "头部图片URL", example = "https://example.com/head.jpg")
    private String headImageUrl;

    @Schema(description = "身体图片URL", example = "https://example.com/body.jpg")
    private String bodyImageUrl;

    @Schema(description = "栖息地图片URL", example = "https://example.com/habitat.jpg")
    private String habitatImageUrl;

    @Schema(description = "四肢图片URL", example = "https://example.com/limps.jpg")
    private String limpsImageUrl;

    @Schema(description = "尾部图片URL", example = "https://example.com/tail.jpg")
    private String tailImageUrl;

    @Schema(description = "视频URL列表，逗号分隔", example = "https://example.com/video1.mp4,https://example.com/video2.avi")
    private String videoUrls;

    @Schema(description = "备注", example = "某某地区有目击记录")
    private String notes;

    @Schema(description = "记录时间")
    @ExcelProperty(value = "记录时间")
    private String recordTimeStr;

}
