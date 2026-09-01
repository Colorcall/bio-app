package cn.iocoder.yudao.module.portal.biz.dal.mysql.species;

import cn.iocoder.yudao.module.portal.biz.controller.admin.species.vo.PortalSpeciesPageReqVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.species.vo.PortalSpeciesRespVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * Portal 物种 Mapper
 * 
 * 查询Bio模块的物种表
 */
@Mapper
public interface PortalSpeciesMapper {

    /**
     * 分页查询物种列表
     */
    List<PortalSpeciesRespVO> selectPage(@Param("reqVO") PortalSpeciesPageReqVO reqVO);

    /**
     * 查询物种总数
     */
    Long selectCount(@Param("reqVO") PortalSpeciesPageReqVO reqVO);

    /**
     * 根据ID和类型查询物种详情
     */
    PortalSpeciesRespVO selectById(@Param("id") Long id, @Param("type") String type);

    /**
     * 根据分类查询物种列表
     */
    List<PortalSpeciesRespVO> selectPageByCategory(@Param("reqVO") PortalSpeciesPageReqVO reqVO);

    /**
     * 查询分类物种总数
     */
    Long selectCountByCategory(@Param("reqVO") PortalSpeciesPageReqVO reqVO);

    /**
     * 查询推荐物种
     */
    List<PortalSpeciesRespVO> selectFeaturedSpecies(@Param("limit") Integer limit);

    /**
     * 查询物种的所有图片URL字段
     */
    Map<String, String> selectImagesById(@Param("id") Long id, @Param("type") String type);
}
