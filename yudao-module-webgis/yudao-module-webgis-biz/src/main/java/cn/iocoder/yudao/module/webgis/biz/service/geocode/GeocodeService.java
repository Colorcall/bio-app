package cn.iocoder.yudao.module.webgis.biz.service.geocode;

import cn.iocoder.yudao.module.webgis.biz.controller.admin.geocode.vo.GeocodeResultVO;

import java.util.List;

/**
 * WebGIS 地理编码服务接口
 */
public interface GeocodeService {

    /**
     * 地址搜索
     */
    List<GeocodeResultVO> search(String query, Integer limit);

    /**
     * 逆地理编码
     */
    GeocodeResultVO reverse(Double longitude, Double latitude);
}
