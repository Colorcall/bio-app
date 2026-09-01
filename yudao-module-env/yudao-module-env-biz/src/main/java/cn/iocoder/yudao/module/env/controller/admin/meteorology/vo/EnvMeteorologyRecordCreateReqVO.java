package cn.iocoder.yudao.module.env.controller.admin.meteorology.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class EnvMeteorologyRecordCreateReqVO extends EnvMeteorologyRecordBaseVO {
    @Schema(description = "ID")
    private Long id; // 兼容更新结构，创建时可不传
}
