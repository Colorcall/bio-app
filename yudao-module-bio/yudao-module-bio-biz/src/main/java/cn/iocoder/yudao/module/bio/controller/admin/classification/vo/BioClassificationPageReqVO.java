package cn.iocoder.yudao.module.bio.controller.admin.classification.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 生物分类分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BioClassificationPageReqVO extends PageParam {
    
    // 手动添加 builder 方法
    public static Builder builder() {
        return new Builder();
    }
    
    // 手动添加 Builder 类
    public static class Builder {
        private String name;
        private String type;
        private Long parentId;
        private String phylum;
        private String clazz;
        private String order;
        private String family;
        private String genus;
        private String latin;
        
        public Builder name(String name) {
            this.name = name;
            return this;
        }
        
        public Builder type(String type) {
            this.type = type;
            return this;
        }
        
        public Builder parentId(Long parentId) {
            this.parentId = parentId;
            return this;
        }
        
        public Builder phylum(String phylum) {
            this.phylum = phylum;
            return this;
        }
        
        public Builder clazz(String clazz) {
            this.clazz = clazz;
            return this;
        }
        
        public Builder order(String order) {
            this.order = order;
            return this;
        }
        
        public Builder family(String family) {
            this.family = family;
            return this;
        }
        
        public Builder genus(String genus) {
            this.genus = genus;
            return this;
        }
        
        public Builder latin(String latin) {
            this.latin = latin;
            return this;
        }
        
        public BioClassificationPageReqVO build() {
            BioClassificationPageReqVO vo = new BioClassificationPageReqVO();
            vo.name = this.name;
            vo.type = this.type;
            vo.parentId = this.parentId;
            vo.phylum = this.phylum;
            vo.clazz = this.clazz;
            vo.order = this.order;
            vo.family = this.family;
            vo.genus = this.genus;
            vo.latin = this.latin;
            return vo;
        }
    }

    @Schema(description = "分类名称，模糊匹配", example = "被子植物门")
    private String name;
    
    // 手动添加 getter 方法
    public String getName() {
        return name;
    }

    @Schema(description = "分类类型", example = "植物分类")
    private String type;
    
    // 手动添加 getter 方法
    public String getType() {
        return type;
    }
    
    // 手动添加 setter 方法，支持链式调用
    public BioClassificationPageReqVO setType(String type) {
        this.type = type;
        return this;
    }
    
    @Schema(description = "父分类ID", example = "0")
    private Long parentId;
    
    // 手动添加 getter 方法
    public Long getParentId() {
        return parentId;
    }
    
    @Schema(description = "门", example = "被子植物门")
    private String phylum;
    
    // 手动添加 getter 方法
    public String getPhylum() {
        return phylum;
    }
    
    @Schema(description = "纲", example = "单子叶植物纲")
    private String clazz;
    
    // 手动添加 getter 方法
    public String getClazz() {
        return clazz;
    }
    
    @Schema(description = "目", example = "兰目")
    private String order; // 对应实体中的 orderName 字段，避免SQL关键字冲突
    
    // 手动添加 getter 方法
    public String getOrder() {
        return order;
    }
    
    @Schema(description = "科", example = "兰科")
    private String family;
    
    // 手动添加 getter 方法
    public String getFamily() {
        return family;
    }
    
    @Schema(description = "属", example = "石斛属")
    private String genus;
    
    // 手动添加 getter 方法
    public String getGenus() {
        return genus;
    }
    
    @Schema(description = "拉丁名", example = "Angiospermae")
    private String latin;
    
    // 手动添加 getter 方法
    public String getLatin() {
        return latin;
    }
    
}
