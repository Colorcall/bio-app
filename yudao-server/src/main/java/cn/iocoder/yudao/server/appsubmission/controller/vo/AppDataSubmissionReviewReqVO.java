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
    private String comment;
}
