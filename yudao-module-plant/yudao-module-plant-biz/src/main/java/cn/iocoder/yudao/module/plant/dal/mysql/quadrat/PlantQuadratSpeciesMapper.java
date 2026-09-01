package cn.iocoder.yudao.module.plant.dal.mysql.quadrat;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.PlantQuadratSpeciesExportReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.PlantQuadratSpeciesPageReqVO;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratSpeciesDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface PlantQuadratSpeciesMapper extends BaseMapperX<PlantQuadratSpeciesDO> {

    default PageResult<PlantQuadratSpeciesDO> selectPage(PlantQuadratSpeciesPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<PlantQuadratSpeciesDO>()
                .eqIfPresent(PlantQuadratSpeciesDO::getQuadratId, reqVO.getQuadratId())
                .eqIfPresent(PlantQuadratSpeciesDO::getType, reqVO.getType())
                .eqIfPresent(PlantQuadratSpeciesDO::getPlantId, reqVO.getPlantId())
                .likeIfPresent(PlantQuadratSpeciesDO::getPlantNameCn, reqVO.getPlantNameCn())
                .likeIfPresent(PlantQuadratSpeciesDO::getPlantNameLat, reqVO.getPlantNameLat())
                .orderByDesc(PlantQuadratSpeciesDO::getId));
    }

    default List<PlantQuadratSpeciesDO> selectList(PlantQuadratSpeciesExportReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<PlantQuadratSpeciesDO>()
                .eqIfPresent(PlantQuadratSpeciesDO::getQuadratId, reqVO.getQuadratId())
                .eqIfPresent(PlantQuadratSpeciesDO::getType, reqVO.getType())
                .eqIfPresent(PlantQuadratSpeciesDO::getPlantId, reqVO.getPlantId())
                .likeIfPresent(PlantQuadratSpeciesDO::getPlantNameCn, reqVO.getPlantNameCn())
                .likeIfPresent(PlantQuadratSpeciesDO::getPlantNameLat, reqVO.getPlantNameLat())
                .orderByDesc(PlantQuadratSpeciesDO::getId));
    }

    @Select("SELECT * FROM plant_quadrat_species WHERE quadrat_id = #{quadratId} AND type = #{type} AND plant_id = #{plantId} AND deleted = 1 LIMIT 1")
    PlantQuadratSpeciesDO selectDeletedByPlantId(@Param("quadratId") Long quadratId,
                                                 @Param("type") Integer type,
                                                 @Param("plantId") Integer plantId);

    @Select("SELECT * FROM plant_quadrat_species WHERE quadrat_id = #{quadratId} AND type = #{type} AND plant_id = #{plantId} AND deleted = 0 LIMIT 1")
    PlantQuadratSpeciesDO selectNotDeletedByPlantId(@Param("quadratId") Long quadratId,
                                                    @Param("type") Integer type,
                                                    @Param("plantId") Integer plantId);

    @Select("SELECT * FROM plant_quadrat_species WHERE quadrat_id = #{quadratId} AND type = #{type} AND plant_id IS NULL " +
            "AND IFNULL(plant_name_cn,'') = IFNULL(#{plantNameCn},'') " +
            "AND IFNULL(plant_name_lat,'') = IFNULL(#{plantNameLat},'') " +
            "AND deleted = 1 LIMIT 1")
    PlantQuadratSpeciesDO selectDeletedByNames(@Param("quadratId") Long quadratId,
                                               @Param("type") Integer type,
                                               @Param("plantNameCn") String plantNameCn,
                                               @Param("plantNameLat") String plantNameLat);

    @Select("SELECT * FROM plant_quadrat_species WHERE quadrat_id = #{quadratId} AND type = #{type} AND plant_id IS NULL " +
            "AND IFNULL(plant_name_cn,'') = IFNULL(#{plantNameCn},'') " +
            "AND IFNULL(plant_name_lat,'') = IFNULL(#{plantNameLat},'') " +
            "AND deleted = 0 LIMIT 1")
    PlantQuadratSpeciesDO selectNotDeletedByNames(@Param("quadratId") Long quadratId,
                                                  @Param("type") Integer type,
                                                  @Param("plantNameCn") String plantNameCn,
                                                  @Param("plantNameLat") String plantNameLat);

    @Update("UPDATE plant_quadrat_species SET deleted = 0, plant_id = #{plantId}, plant_name_cn = #{plantNameCn}, plant_name_lat = #{plantNameLat}, remark = #{remark} " +
            "WHERE id = #{id} AND deleted = 1")
    int restoreDeletedById(@Param("id") Long id,
                           @Param("plantId") Integer plantId,
                           @Param("plantNameCn") String plantNameCn,
                           @Param("plantNameLat") String plantNameLat,
                           @Param("remark") String remark);
}
