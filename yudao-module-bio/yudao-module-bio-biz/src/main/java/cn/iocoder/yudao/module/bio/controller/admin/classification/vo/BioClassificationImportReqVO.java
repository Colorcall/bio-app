package cn.iocoder.yudao.module.bio.controller.admin.classification.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.constraints.NotNull;

@Schema(description = "管理后台 - 生物分类批量导入 Request VO")
@Data
public class BioClassificationImportReqVO {

    @Schema(description = "Excel文件", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Excel文件不能为空")
    private MultipartFile file;
    
    // 手动添加 getter 方法
    public MultipartFile getFile() {
        return file;
    }

    @Schema(description = "是否更新已存在的数据", example = "true")
    private Boolean updateSupport;

}
