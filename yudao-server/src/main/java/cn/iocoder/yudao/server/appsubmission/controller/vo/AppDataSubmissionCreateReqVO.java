package cn.iocoder.yudao.server.appsubmission.controller.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.util.Map;

@Data
@Schema(description = "App 数据提交创建请求")
public class AppDataSubmissionCreateReqVO {

    @NotBlank(message = "业务类型不能为空")
    private String moduleType;

    @NotBlank(message = "数据标题不能为空")
    @Size(max = 200, message = "数据标题不能超过 200 个字符")
    private String bizTitle;
    @Size(max = 500, message = "数据摘要不能超过 500 个字符")

    private String bizSummary;
    @Pattern(regexp = "[A-Za-z0-9_-]{1,64}", message = "客户端记录编号格式不正确")
    private String clientRecordId;

    @NotEmpty(message = "提交数据不能为空")
    private Map<String, Object> payload;
}
