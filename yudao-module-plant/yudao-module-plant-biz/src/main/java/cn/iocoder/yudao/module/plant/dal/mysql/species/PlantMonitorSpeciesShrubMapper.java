package cn.iocoder.yudao.module.plant.dal.mysql.species;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesShrubDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 灌木层物种监测 Mapper
 *
 * @author 系统
 */
@Mapper
public interface PlantMonitorSpeciesShrubMapper extends BaseMapperX<PlantMonitorSpeciesShrubDO> {

    /**
     * 根据监测记录ID查询灌木层物种监测数据
     *
     * @param recordId 监测记录ID
     * @return 灌木层物种监测数据列表
     */
    default List<PlantMonitorSpeciesShrubDO> selectListByRecordId(Long recordId) {
        return selectList(PlantMonitorSpeciesShrubDO::getRecordId, recordId);
    }

    /**
     * 根据监测记录ID批量查询灌木层物种监测数据
     *
     * @param recordIds 监测记录ID列表
     * @return 灌木层物种监测数据列表
     */
    default List<PlantMonitorSpeciesShrubDO> selectListByRecordIds(List<Long> recordIds) {
        return selectList(PlantMonitorSpeciesShrubDO::getRecordId, recordIds);
    }

    /**
     * 根据植物ID查询灌木层物种监测数据
     *
     * @param plantId 植物ID
     * @return 灌木层物种监测数据列表
     */
    default List<PlantMonitorSpeciesShrubDO> selectListByPlantId(Integer plantId) {
        return selectList(PlantMonitorSpeciesShrubDO::getPlantId, plantId);
    }

    /**
     * 根据监测记录ID删除灌木层物种监测数据
     *
     * @param recordId 监测记录ID
     */
    default void deleteByRecordId(Long recordId) {
        delete(PlantMonitorSpeciesShrubDO::getRecordId, recordId);
    }
}
