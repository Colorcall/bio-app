package cn.iocoder.yudao.module.plant.dal.mysql.monitor;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.plant.dal.dataobject.monitor.PlantMonitorRecordDO;
import cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.PlantMonitorRecordExportReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.PlantMonitorRecordPageReqVO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 植物监测记录 Mapper
 */
@Mapper
public interface PlantMonitorRecordMapper extends BaseMapperX<PlantMonitorRecordDO> {

    default PageResult<PlantMonitorRecordDO> selectPage(PlantMonitorRecordPageReqVO reqVO) {
        LambdaQueryWrapperX<PlantMonitorRecordDO> qw = new LambdaQueryWrapperX<PlantMonitorRecordDO>()
                .eqIfPresent(PlantMonitorRecordDO::getType, reqVO.getType())
                .eqIfPresent(PlantMonitorRecordDO::getSiteId, reqVO.getSiteId())
                .eqIfPresent(PlantMonitorRecordDO::getQuadratId, reqVO.getQuadratId())
                .inIfPresent(PlantMonitorRecordDO::getSiteId, reqVO.getSiteIds())
                .inIfPresent(PlantMonitorRecordDO::getQuadratId, reqVO.getQuadratIds())
                .likeIfPresent(PlantMonitorRecordDO::getMonitorUser, reqVO.getMonitorUser())
                .betweenIfPresent(PlantMonitorRecordDO::getMonitorTime, reqVO.getMonitorTimeArray());

        // 地点名称：
        // 1) 主表 place_name 模糊匹配；
        // 2) monitor_data JSON(placeName/siteName) 模糊匹配；
        // 3) 关联站点表 plant_monitor_site 的 place_name/name 模糊匹配（兼容仅在站点层面维护名称的历史数据）。
        if (reqVO.getPlaceNameLike() != null && reqVO.getPlaceNameLike().trim().length() > 0) {
            String raw = reqVO.getPlaceNameLike().trim();
            String kw = "%" + raw + "%";
            qw.and(w -> w.like(PlantMonitorRecordDO::getPlaceName, raw)
                    .or()
                    .apply("JSON_UNQUOTE(JSON_EXTRACT(monitor_data,'$.placeName')) LIKE {0}", kw)
                    .or()
                    .apply("JSON_UNQUOTE(JSON_EXTRACT(monitor_data,'$.siteName')) LIKE {0}", kw)
                    .or()
                    .apply("EXISTS (SELECT 1 FROM plant_monitor_site s WHERE s.id = plant_monitor_record.site_id " +
                            "AND (s.place_name LIKE {0} OR s.name LIKE {0}))", kw));
        }

        // 样地编号：支持主表 place_code 精确 + monitor_data JSON(placeCode/sampleCode) 精确
        if (reqVO.getPlaceCode() != null && reqVO.getPlaceCode().trim().length() > 0) {
            String code = reqVO.getPlaceCode().trim();
            qw.and(w -> w.eq(PlantMonitorRecordDO::getPlaceCode, code)
                    .or()
                    .apply("JSON_UNQUOTE(JSON_EXTRACT(monitor_data,'$.placeCode')) = {0}", code)
                    .or()
                    .apply("JSON_UNQUOTE(JSON_EXTRACT(monitor_data,'$.sampleCode')) = {0}", code));
        }

        qw.orderByDesc(PlantMonitorRecordDO::getId);
        return selectPage(reqVO, qw);
    }

    default List<PlantMonitorRecordDO> selectList(PlantMonitorRecordExportReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<PlantMonitorRecordDO>()
                .inIfPresent(PlantMonitorRecordDO::getId, reqVO.getIds())
                .eqIfPresent(PlantMonitorRecordDO::getType, reqVO.getType())
                .eqIfPresent(PlantMonitorRecordDO::getSiteId, reqVO.getSiteId())
                .inIfPresent(PlantMonitorRecordDO::getSiteId, reqVO.getSiteIds())
                .eqIfPresent(PlantMonitorRecordDO::getQuadratId, reqVO.getQuadratId())
                .likeIfPresent(PlantMonitorRecordDO::getMonitorUser, reqVO.getMonitorUser())
                .betweenIfPresent(PlantMonitorRecordDO::getMonitorTime, reqVO.getMonitorTimeArray())
                .orderByDesc(PlantMonitorRecordDO::getId));
    }

    default List<PlantMonitorRecordDO> selectListBySiteId(Long siteId) {
        return selectList(PlantMonitorRecordDO::getSiteId, siteId);
    }
    
    default List<PlantMonitorRecordDO> selectListByQuadratId(Long quadratId) {
        return selectList(PlantMonitorRecordDO::getQuadratId, quadratId);
    }
    
    /**
     * 根据植物监测记录类型查询记录列表
     * 
     * @param type 记录类型，例如：乔木层(1)、灌木层(2)、草本层(3)等
     * @return 监测记录列表
     */
    default List<PlantMonitorRecordDO> selectListByType(Integer type) {
        return selectList(new LambdaQueryWrapperX<PlantMonitorRecordDO>()
                .eq(PlantMonitorRecordDO::getType, type)
                .orderByDesc(PlantMonitorRecordDO::getId));
    }

    default List<PlantMonitorRecordDO> selectListByPlaceCodePrefixAndType(String prefix, Integer type, String placeName) {
        LambdaQueryWrapperX<PlantMonitorRecordDO> wrapper = new LambdaQueryWrapperX<>();
        wrapper.eqIfPresent(PlantMonitorRecordDO::getType, type);
        wrapper.likeRight(PlantMonitorRecordDO::getPlaceCode, prefix + "-");
        if (StrUtil.isNotBlank(placeName)) {
            String normalizedPlaceName = placeName.trim();
            wrapper.and(w -> w.eq(PlantMonitorRecordDO::getPlaceName, normalizedPlaceName)
                    .or()
                    .apply("JSON_UNQUOTE(JSON_EXTRACT(monitor_data,'$.placeName')) = {0}", normalizedPlaceName)
                    .or()
                    .apply("JSON_UNQUOTE(JSON_EXTRACT(monitor_data,'$.siteName')) = {0}", normalizedPlaceName)
                    .or()
                    .apply("EXISTS (SELECT 1 FROM plant_monitor_site s WHERE s.id = plant_monitor_record.site_id " +
                            "AND (s.place_name = {0} OR s.name = {0}))", normalizedPlaceName));
        }
        return selectList(wrapper.orderByDesc(PlantMonitorRecordDO::getId));
    }
    
    /**
     * 根据监测任务执行记录ID查询记录列表
     * 
     * @param taskRecordId 监测任务执行记录ID
     * @return 监测记录列表
     */
    // 任务相关查询已移除（方案B）
}
