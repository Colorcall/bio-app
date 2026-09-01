package cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Schema(description = "管理后台 - 地图设置创建 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class MapSettingCreateReqVO extends MapSettingBaseVO {

}
