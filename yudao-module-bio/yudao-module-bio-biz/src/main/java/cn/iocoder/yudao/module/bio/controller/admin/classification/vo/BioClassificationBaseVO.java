package cn.iocoder.yudao.module.bio.controller.admin.classification.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 生物分类信息 Base VO，提供给添加、修改、详情共用的字段
 */
@Data
public class BioClassificationBaseVO {

    @Schema(description = "父分类ID", example = "0")
    @NotNull(message = "父分类ID不能为空")
    private Long parentId;
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationBaseVO setParentId(Long parentId) {
        this.parentId = parentId;
        return this;
    }

    @Schema(description = "分类名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "被子植物门")
    @NotNull(message = "分类名称不能为空")
    private String name;
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationBaseVO setName(String name) {
        this.name = name;
        return this;
    }

    @Schema(description = "分类类型", example = "植物分类")
    private String type;
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationBaseVO setType(String type) {
        this.type = type;
        return this;
    }

    @Schema(description = "门", example = "被子植物门")
    private String phylum;
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationBaseVO setPhylum(String phylum) {
        this.phylum = phylum;
        return this;
    }

    @Schema(description = "纲", example = "单子叶植物纲")
    private String clazz;
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationBaseVO setClazz(String clazz) {
        this.clazz = clazz;
        return this;
    }

    @Schema(description = "目", example = "兰目")
    private String orderName;
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationBaseVO setOrderName(String orderName) {
        this.orderName = orderName;
        return this;
    }

    @Schema(description = "科", example = "兰科")
    private String family;
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationBaseVO setFamily(String family) {
        this.family = family;
        return this;
    }

    @Schema(description = "属", example = "石斛属")
    private String genus;
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationBaseVO setGenus(String genus) {
        this.genus = genus;
        return this;
    }

    @Schema(description = "拉丁名", example = "Angiospermae")
    private String latin;

    public BioClassificationBaseVO setLatin(String latin) {
        this.latin = latin;
        return this;
    }

    @Schema(description = "排序", example = "1")
    private Integer sort;
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationBaseVO setSort(Integer sort) {
        this.sort = sort;
        return this;
    }

    @Schema(description = "状态（0正常 1停用）", example = "0")
    private Integer status;
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationBaseVO setStatus(Integer status) {
        this.status = status;
        return this;
    }
}
