package cn.iocoder.yudao.module.webgis.biz.controller.admin.geocode.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 地理编码结果 VO
 */
@Schema(description = "管理后台 - 地理编码结果")
@Data
public class GeocodeResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "经度", example = "116.397428")
    private Double longitude;

    @Schema(description = "纬度", example = "39.90923")
    private Double latitude;

    @Schema(description = "显示名称", example = "北京市东城区天安门")
    private String displayName;

    @Schema(description = "地址类型", example = "address")
    private String type;

    @Schema(description = "国家", example = "中国")
    private String country;

    @Schema(description = "省份", example = "北京市")
    private String province;

    @Schema(description = "城市", example = "北京市")
    private String city;

    @Schema(description = "区县", example = "东城区")
    private String district;

    @Schema(description = "街道", example = "天安门广场")
    private String street;

    @Schema(description = "门牌号")
    private String houseNumber;

    @Schema(description = "邮政编码")
    private String postcode;

    @Schema(description = "边界框 [minLon, minLat, maxLon, maxLat]")
    private Double[] boundingBox;

    @Schema(description = "重要性评分")
    private Double importance;
}
