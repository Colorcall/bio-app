package cn.iocoder.yudao.module.animal.controller.admin.birdnest.vo;

import lombok.*;
import java.util.*;
import io.swagger.v3.oas.annotations.media.Schema;
import cn.iocoder.yudao.framework.common.pojo.PageParam;

@Schema(description = "管理后台 - 鸟巢监测统计分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BirdNestPageReqVO extends PageParam {

    @Schema(description = "地点", example = "抓吉")
    private String location;

    @Schema(description = "监测年度", example = "2024")
    private Integer monitorYear;

}
