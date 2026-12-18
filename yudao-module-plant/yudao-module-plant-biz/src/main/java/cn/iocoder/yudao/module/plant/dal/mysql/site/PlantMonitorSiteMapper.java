package cn.iocoder.yudao.module.plant.dal.mysql.site;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO;
import cn.iocoder.yudao.module.plant.controller.admin.site.vo.PlantMonitorSiteExportReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.site.vo.PlantMonitorSitePageReqVO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 植物监测点位 Mapper
 */
@Mapper
public interface PlantMonitorSiteMapper extends BaseMapperX<PlantMonitorSiteDO> {

    default PageResult<PlantMonitorSiteDO> selectPage(PlantMonitorSitePageReqVO reqVO) {
        LambdaQueryWrapperX<PlantMonitorSiteDO> wrapper = new LambdaQueryWrapperX<>();
        if (StrUtil.isNotBlank(reqVO.getName())) {
            wrapper.and(w -> w.like(PlantMonitorSiteDO::getPlaceName, reqVO.getName())
                    .or().like(PlantMonitorSiteDO::getName, reqVO.getName()));
        }
        if (StrUtil.isNotBlank(reqVO.getCode())) {
            wrapper.and(w -> w.like(PlantMonitorSiteDO::getPlaceCode, reqVO.getCode())
                    .or().like(PlantMonitorSiteDO::getCode, reqVO.getCode()));
        }
        if (reqVO.getType() != null) {
            wrapper.and(w -> w.eq(PlantMonitorSiteDO::getType, reqVO.getType())
                    .or().apply("EXISTS (SELECT 1 FROM plant_monitor_record r " +
                            "WHERE r.site_id = plant_monitor_site.id AND r.type = {0} AND r.deleted = 0)", reqVO.getType()));
        }
        wrapper.orderByDesc(PlantMonitorSiteDO::getId);
        return selectPage(reqVO, wrapper);
    }

    default List<PlantMonitorSiteDO> selectList(PlantMonitorSiteExportReqVO reqVO) {
        LambdaQueryWrapperX<PlantMonitorSiteDO> wrapper = new LambdaQueryWrapperX<>();
        if (StrUtil.isNotBlank(reqVO.getName())) {
            wrapper.and(w -> w.like(PlantMonitorSiteDO::getPlaceName, reqVO.getName())
                    .or().like(PlantMonitorSiteDO::getName, reqVO.getName()));
        }
        if (StrUtil.isNotBlank(reqVO.getCode())) {
            wrapper.and(w -> w.like(PlantMonitorSiteDO::getPlaceCode, reqVO.getCode())
                    .or().like(PlantMonitorSiteDO::getCode, reqVO.getCode()));
        }
        wrapper.inIfPresent(PlantMonitorSiteDO::getId, reqVO.getIds());
        if (reqVO.getType() != null) {
            wrapper.and(w -> w.eq(PlantMonitorSiteDO::getType, reqVO.getType())
                    .or().apply("EXISTS (SELECT 1 FROM plant_monitor_record r " +
                            "WHERE r.site_id = plant_monitor_site.id AND r.type = {0} AND r.deleted = 0)", reqVO.getType()));
        }
        wrapper.orderByDesc(PlantMonitorSiteDO::getId);
        return selectList(wrapper);
    }
    
    /**
     * 根据编码查询监测点位
     * 
     * @param code 监测点位编码
     * @return 监测点位
     */
    default PlantMonitorSiteDO selectByCode(String code) {
        List<PlantMonitorSiteDO> list = selectList(new LambdaQueryWrapperX<PlantMonitorSiteDO>()
                .eqIfPresent(PlantMonitorSiteDO::getCode, code)
                .orderByDesc(PlantMonitorSiteDO::getId));
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    /**
     * 根据编码 + 监测类型查询监测点位
     */
    default PlantMonitorSiteDO selectByCodeAndType(String code, Integer type) {
        LambdaQueryWrapperX<PlantMonitorSiteDO> wrapper = new LambdaQueryWrapperX<PlantMonitorSiteDO>()
                .eqIfPresent(PlantMonitorSiteDO::getCode, code);
        if (type != null) {
            wrapper.and(w -> w.eq(PlantMonitorSiteDO::getType, type)
                    .or().apply("EXISTS (SELECT 1 FROM plant_monitor_record r " +
                            "WHERE r.site_id = plant_monitor_site.id AND r.type = {0} AND r.deleted = 0)", type));
        }
        wrapper.orderByDesc(PlantMonitorSiteDO::getId);
        List<PlantMonitorSiteDO> list = selectList(wrapper);
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    /**
     * 根据编码 + 样地表监测类型查询监测点位，用于唯一性校验和导入更新。
     */
    default PlantMonitorSiteDO selectByCodeAndSiteType(String code, Integer type) {
        List<PlantMonitorSiteDO> list = selectList(new LambdaQueryWrapperX<PlantMonitorSiteDO>()
                .eqIfPresent(PlantMonitorSiteDO::getCode, code)
                .eqIfPresent(PlantMonitorSiteDO::getType, type)
                .orderByDesc(PlantMonitorSiteDO::getId));
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    default PlantMonitorSiteDO selectByCodeAndSiteTypeIsNull(String code) {
        List<PlantMonitorSiteDO> list = selectList(new LambdaQueryWrapperX<PlantMonitorSiteDO>()
                .eqIfPresent(PlantMonitorSiteDO::getCode, code)
                .isNull(PlantMonitorSiteDO::getType)
                .orderByDesc(PlantMonitorSiteDO::getId));
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    default List<PlantMonitorSiteDO> selectListByCodePrefixAndType(String prefix, Integer type) {
        LambdaQueryWrapperX<PlantMonitorSiteDO> wrapper = new LambdaQueryWrapperX<>();
        wrapper.likeRight(PlantMonitorSiteDO::getCode, prefix + "-");
        if (type != null) {
            wrapper.apply("EXISTS (SELECT 1 FROM plant_monitor_record r " +
                    "WHERE r.site_id = plant_monitor_site.id AND r.type = {0} AND r.deleted = 0)", type);
        }
        wrapper.orderByDesc(PlantMonitorSiteDO::getId);
        return selectList(wrapper);
    }

    /**
     * 根据编码查询监测点位（返回全部）
     */
    default List<PlantMonitorSiteDO> selectListByCode(String code) {
        return selectList(new LambdaQueryWrapperX<PlantMonitorSiteDO>()
                .eqIfPresent(PlantMonitorSiteDO::getCode, code)
                .orderByDesc(PlantMonitorSiteDO::getId));
    }

    /**
     * 根据编码查询监测点位（type 为空的历史数据）
     */
    default PlantMonitorSiteDO selectByCodeAndTypeIsNull(String code) {
        List<PlantMonitorSiteDO> list = selectList(new LambdaQueryWrapperX<PlantMonitorSiteDO>()
                .eqIfPresent(PlantMonitorSiteDO::getCode, code)
                .apply("NOT EXISTS (SELECT 1 FROM plant_monitor_record r " +
                        "WHERE r.site_id = plant_monitor_site.id AND r.deleted = 0)")
                .orderByDesc(PlantMonitorSiteDO::getId));
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    /**
     * 根据地点名称或样地名称前缀匹配，返回样地ID集合
     */
    default List<Long> selectIdsByPlaceOrNamePrefix(String keyword) {
        if (keyword == null || keyword.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        // 前缀匹配：使用 likeRight 语义，借助 likeIfPresent 并追加 %
        String like = keyword + "%";
        List<Long> ids = selectList(new LambdaQueryWrapperX<PlantMonitorSiteDO>()
                .likeIfPresent(PlantMonitorSiteDO::getPlaceName, like))
                .stream().map(PlantMonitorSiteDO::getId).collect(Collectors.toList());
        List<Long> ids2 = selectList(new LambdaQueryWrapperX<PlantMonitorSiteDO>()
                .likeIfPresent(PlantMonitorSiteDO::getName, like))
                .stream().map(PlantMonitorSiteDO::getId).collect(Collectors.toList());
        if (ids.isEmpty()) {
            return ids2;
        }
        if (!ids2.isEmpty()) {
            // 合并去重
            java.util.HashSet<Long> set = new java.util.HashSet<>(ids);
            set.addAll(ids2);
            return new java.util.ArrayList<>(set);
        }
        return ids;
    }
}
