package cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import javax.validation.constraints.NotNull;

@Schema(description = "管理后台 - 地图设置更新 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class MapSettingUpdateReqVO extends MapSettingBaseVO {

    @Schema(description = "地图设置编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "地图设置编号不能为空")
    private Long id;

}
