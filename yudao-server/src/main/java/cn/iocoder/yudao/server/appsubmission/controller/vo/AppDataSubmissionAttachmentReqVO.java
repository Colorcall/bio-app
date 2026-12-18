package cn.iocoder.yudao.server.appsubmission.controller.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
@Schema(description = "管理端补充 App 提交附件请求")
public class AppDataSubmissionAttachmentReqVO {

    @NotNull(message = "提交记录编号不能为空")
    private Long id;

    @NotBlank(message = "附件字段路径不能为空")
    private String path;

    @NotBlank(message = "附件地址不能为空")
    private String url;
}
