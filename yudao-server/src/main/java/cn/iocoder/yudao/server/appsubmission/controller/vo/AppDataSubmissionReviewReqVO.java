package cn.iocoder.yudao.server.appsubmission.controller.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
@Schema(description = "App 数据审核请求")
public class AppDataSubmissionReviewReqVO {
    @NotNull(message = "提交记录编号不能为空")
    private Long id;
    @NotNull(message = "审核结果不能为空")
    private Boolean approved;
    /** Present for version-aware review clients. The original mobile contract remains compatible. */
    @javax.validation.constraints.Pattern(regexp = "[a-f0-9]{64}")
    private String editVersion;
    private String comment;
}
