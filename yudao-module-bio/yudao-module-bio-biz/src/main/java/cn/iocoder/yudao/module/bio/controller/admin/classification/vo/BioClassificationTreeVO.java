package cn.iocoder.yudao.module.bio.controller.admin.classification.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

/**
 * 生物分类树结构 VO
 */
@Schema(description = "管理后台 - 生物分类树结构 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioClassificationTreeVO extends BioClassificationRespVO {
    
    @Schema(description = "子分类列表")
    private List<BioClassificationTreeVO> children = new ArrayList<>();
    
    @Schema(description = "上级分类名称", example = "被子植物门")
    private String parentName;
    
    // 手动添加 setter 方法
    public void setChildren(List<BioClassificationTreeVO> children) {
        this.children = children;
    }
    
    public void setParentName(String parentName) {
        this.parentName = parentName;
    }
    
    @Schema(description = "是否有子节点", requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
    private Boolean hasChildren;
    
    // 手动添加 setter 方法
    public void setHasChildren(boolean hasChildren) {
        this.hasChildren = hasChildren;
    }
    
    @Schema(description = "层级名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "门")
    private String level;
    
    // 手动添加 setter 方法
    public void setLevel(String level) {
        this.level = level;
    }
    
    @Schema(description = "层级深度", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Integer depth;
    
    // 手动添加 setter 方法
    public void setDepth(Integer depth) {
        this.depth = depth;
    }
}
