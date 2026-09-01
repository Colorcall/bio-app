package cn.iocoder.yudao.module.bio.controller.admin.classification.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 生物分类信息 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioClassificationRespVO extends BioClassificationBaseVO {

    @Schema(description = "分类ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private Long id;
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationRespVO setId(Long id) {
        this.id = id;
        return this;
    }

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;
    
    // 重写父类的 setter 方法，确保返回正确的类型以支持方法链
    @Override
    public BioClassificationRespVO setParentId(Long parentId) {
        super.setParentId(parentId);
        return this;
    }
    
    @Override
    public BioClassificationRespVO setName(String name) {
        super.setName(name);
        return this;
    }
    
    @Override
    public BioClassificationRespVO setType(String type) {
        super.setType(type);
        return this;
    }
    
    @Override
    public BioClassificationRespVO setPhylum(String phylum) {
        super.setPhylum(phylum);
        return this;
    }
    
    @Override
    public BioClassificationRespVO setClazz(String clazz) {
        super.setClazz(clazz);
        return this;
    }
    
    @Override
    public BioClassificationRespVO setOrderName(String orderName) {
        super.setOrderName(orderName);
        return this;
    }
    
    @Override
    public BioClassificationRespVO setFamily(String family) {
        super.setFamily(family);
        return this;
    }
    
    @Override
    public BioClassificationRespVO setGenus(String genus) {
        super.setGenus(genus);
        return this;
    }
    
    @Override
    public BioClassificationRespVO setLatin(String latin) {
        super.setLatin(latin);
        return this;
    }
    
    @Override
    public BioClassificationRespVO setSort(Integer sort) {
        super.setSort(sort);
        return this;
    }
    
    @Override
    public BioClassificationRespVO setStatus(Integer status) {
        super.setStatus(status);
        return this;
    }

}
