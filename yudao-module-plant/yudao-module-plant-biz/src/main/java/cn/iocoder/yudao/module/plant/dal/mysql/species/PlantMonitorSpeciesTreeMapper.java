package cn.iocoder.yudao.module.plant.dal.mysql.species;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesTreeDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 乔木层物种监测 Mapper
 *
 * @author 系统
 */
@Mapper
public interface PlantMonitorSpeciesTreeMapper extends BaseMapperX<PlantMonitorSpeciesTreeDO> {

    /**
     * 根据监测记录ID查询乔木层物种监测数据
     *
     * @param recordId 监测记录ID
     * @return 乔木层物种监测数据列表
     */
    default List<PlantMonitorSpeciesTreeDO> selectListByRecordId(Long recordId) {
        return selectList(PlantMonitorSpeciesTreeDO::getRecordId, recordId);
    }

    /**
     * 根据监测记录ID批量查询乔木层物种监测数据
     *
     * @param recordIds 监测记录ID列表
     * @return 乔木层物种监测数据列表
     */
    default List<PlantMonitorSpeciesTreeDO> selectListByRecordIds(List<Long> recordIds) {
        return selectList(PlantMonitorSpeciesTreeDO::getRecordId, recordIds);
    }

    /**
     * 根据植物ID查询乔木层物种监测数据
     *
     * @param plantId 植物ID
     * @return 乔木层物种监测数据列表
     */
    default List<PlantMonitorSpeciesTreeDO> selectListByPlantId(Integer plantId) {
        return selectList(PlantMonitorSpeciesTreeDO::getPlantId, plantId);
    }

    /**
     * 根据监测记录ID删除乔木层物种监测数据
     *
     * @param recordId 监测记录ID
     */
    default void deleteByRecordId(Long recordId) {
        delete(PlantMonitorSpeciesTreeDO::getRecordId, recordId);
    }
}
