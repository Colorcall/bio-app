package cn.iocoder.yudao.module.bio.controller.admin.classification.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

@Schema(description = "管理后台 - 生物分类导入 Response VO")
@Data
@Accessors(chain = true)
public class BioClassificationImportRespVO {

    @Schema(description = "创建成功的数量")
    private Integer createClassifications;
    
    // 手动添加 getter 方法
    public Integer getCreateClassifications() {
        return createClassifications;
    }
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationImportRespVO setCreateClassifications(Integer createClassifications) {
        this.createClassifications = createClassifications;
        return this;
    }

    @Schema(description = "更新成功的数量")
    private Integer updateClassifications;
    
    // 手动添加 getter 方法
    public Integer getUpdateClassifications() {
        return updateClassifications;
    }
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationImportRespVO setUpdateClassifications(Integer updateClassifications) {
        this.updateClassifications = updateClassifications;
        return this;
    }

    @Schema(description = "导入失败的数量")
    private Integer failureClassifications;
    
    // 手动添加 getter 方法
    public Integer getFailureClassifications() {
        return failureClassifications;
    }
    
    // 手动添加 setter 方法，支持方法链调用
    public BioClassificationImportRespVO setFailureClassifications(Integer failureClassifications) {
        this.failureClassifications = failureClassifications;
        return this;
    }

    @Schema(description = "导入失败的详细信息", example = "[\"第 1 行：分类名称不能为空\"]")
    private List<String> errors;

}
