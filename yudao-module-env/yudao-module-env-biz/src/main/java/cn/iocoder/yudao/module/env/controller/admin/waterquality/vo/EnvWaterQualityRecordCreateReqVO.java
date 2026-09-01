package cn.iocoder.yudao.module.env.controller.admin.waterquality.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class EnvWaterQualityRecordCreateReqVO extends EnvWaterQualityRecordBaseVO {
    @Schema(description = "ID")
    private Long id; // 兼容更新结构，创建时可不传
}
