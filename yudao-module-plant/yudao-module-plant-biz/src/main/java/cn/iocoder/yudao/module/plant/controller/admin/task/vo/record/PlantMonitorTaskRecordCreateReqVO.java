package cn.iocoder.yudao.module.plant.controller.admin.task.vo.record;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Schema(description = "管理后台 - 植物监测任务执行记录创建 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorTaskRecordCreateReqVO extends PlantMonitorTaskRecordBaseVO {

}
