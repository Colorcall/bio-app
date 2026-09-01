package cn.iocoder.yudao.module.plant.dal.mysql.species;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesHerbDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 草本层物种监测 Mapper
 *
 * @author 系统
 */
@Mapper
public interface PlantMonitorSpeciesHerbMapper extends BaseMapperX<PlantMonitorSpeciesHerbDO> {

    /**
     * 根据监测记录ID查询草本层物种监测数据
     *
     * @param recordId 监测记录ID
     * @return 草本层物种监测数据列表
     */
    default List<PlantMonitorSpeciesHerbDO> selectListByRecordId(Long recordId) {
        return selectList(PlantMonitorSpeciesHerbDO::getRecordId, recordId);
    }

    /**
     * 根据监测记录ID批量查询草本层物种监测数据
     *
     * @param recordIds 监测记录ID列表
     * @return 草本层物种监测数据列表
     */
    default List<PlantMonitorSpeciesHerbDO> selectListByRecordIds(List<Long> recordIds) {
        return selectList(PlantMonitorSpeciesHerbDO::getRecordId, recordIds);
    }

    /**
     * 根据植物ID查询草本层物种监测数据
     *
     * @param plantId 植物ID
     * @return 草本层物种监测数据列表
     */
    default List<PlantMonitorSpeciesHerbDO> selectListByPlantId(Integer plantId) {
        return selectList(PlantMonitorSpeciesHerbDO::getPlantId, plantId);
    }

    /**
     * 根据监测记录ID删除草本层物种监测数据
     *
     * @param recordId 监测记录ID
     */
    default void deleteByRecordId(Long recordId) {
        delete(PlantMonitorSpeciesHerbDO::getRecordId, recordId);
    }
}
