package cn.iocoder.yudao.module.webgis.biz.service.statistics;

import cn.iocoder.yudao.module.webgis.biz.controller.admin.statistics.vo.WebGISStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.webgis.biz.dal.mysql.datasource.DatasourceMapper;
import cn.iocoder.yudao.module.webgis.biz.dal.mysql.layer.LayerMapper;
import cn.iocoder.yudao.module.webgis.biz.dal.mysql.map.MapSettingMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;

/**
 * WebGIS统计 Service 实现类
 */
@Service
@Validated
@Slf4j
public class WebGISStatisticsServiceImpl implements WebGISStatisticsService {

    @Resource
    private LayerMapper layerMapper;

    @Resource
    private DatasourceMapper datasourceMapper;

    @Resource
    private MapSettingMapper mapSettingMapper;

    @Override
    public WebGISStatisticsOverviewRespVO getOverview() {
        // 统计图层数量
        Long layerCount = layerMapper.selectCount(new LambdaQueryWrapper<>());

        // 统计数据源数量
        Long datasourceCount = datasourceMapper.selectCount(new LambdaQueryWrapper<>());

        // 统计地图配置数量
        Long mapConfigCount = mapSettingMapper.selectCount(new LambdaQueryWrapper<>());

        return WebGISStatisticsOverviewRespVO.builder()
                .layerCount(layerCount)
                .datasourceCount(datasourceCount)
                .mapConfigCount(mapConfigCount)
                .build();
    }

}
