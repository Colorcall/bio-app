package cn.iocoder.yudao.module.animal.controller.admin.nest.vo;

import lombok.*;
import io.swagger.v3.oas.annotations.media.Schema;
import cn.iocoder.yudao.framework.common.pojo.PageParam;

@Schema(description = "管理后台 - 鸟巢档案分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class NestPageReqVO extends PageParam {

    @Schema(description = "巢编号", example = "ZJ-001")
    private String nestCode;

    @Schema(description = "地点", example = "抓吉")
    private String location;

    @Schema(description = "巢类型", example = "1")
    private String nestType;

    @Schema(description = "巢况", example = "1")
    private String status;

}
