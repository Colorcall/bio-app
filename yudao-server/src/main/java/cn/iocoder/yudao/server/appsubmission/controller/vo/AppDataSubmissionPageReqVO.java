package cn.iocoder.yudao.server.appsubmission.controller.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "App 数据提交分页请求")
public class AppDataSubmissionPageReqVO extends PageParam {
    private String moduleType;
    private Integer status;
    private String bizTitle;
    private String submitterName;
    private Long submitterId;
}
