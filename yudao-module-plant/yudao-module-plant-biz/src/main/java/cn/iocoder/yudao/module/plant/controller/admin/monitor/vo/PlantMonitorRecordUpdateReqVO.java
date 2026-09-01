package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import javax.validation.constraints.*;
import javax.validation.Valid;
import java.util.List;

@Schema(description = "管理后台 - 植物监测记录更新 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorRecordUpdateReqVO extends PlantMonitorRecordBaseVO {

    @Schema(description = "编号", required = true, example = "1024")
    @NotNull(message = "编号不能为空")
    private Long id;

    @Schema(description = "物种数据列表（按行增删改：有id为更新，无id为新增；数据库存在但未上送的行将被删除）", required = false)
    @Valid
    private List<PlantMonitorSpeciesItemVO> speciesData;

}
