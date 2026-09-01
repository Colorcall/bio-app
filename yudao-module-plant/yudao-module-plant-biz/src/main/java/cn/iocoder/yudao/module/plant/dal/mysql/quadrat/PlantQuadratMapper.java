package cn.iocoder.yudao.module.plant.dal.mysql.quadrat;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.PlantQuadratExportReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.PlantQuadratPageReqVO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 植物样方 Mapper
 */
@Mapper
public interface PlantQuadratMapper extends BaseMapperX<PlantQuadratDO> {

    default PageResult<PlantQuadratDO> selectPage(PlantQuadratPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<PlantQuadratDO>()
                .likeIfPresent(PlantQuadratDO::getName, reqVO.getName())
                .eqIfPresent(PlantQuadratDO::getType, reqVO.getType())
                .eqIfPresent(PlantQuadratDO::getSiteId, reqVO.getSiteId())
                .orderByDesc(PlantQuadratDO::getId));
    }

    default List<PlantQuadratDO> selectList(PlantQuadratExportReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<PlantQuadratDO>()
                .likeIfPresent(PlantQuadratDO::getName, reqVO.getName())
                .eqIfPresent(PlantQuadratDO::getType, reqVO.getType())
                .eqIfPresent(PlantQuadratDO::getSiteId, reqVO.getSiteId())
                .orderByDesc(PlantQuadratDO::getId));
    }
    
    default List<PlantQuadratDO> selectListBySiteId(Long siteId) {
        return selectList(new LambdaQueryWrapperX<PlantQuadratDO>()
                .eq(PlantQuadratDO::getSiteId, siteId));
    }
    
    /**
     * 根据编码查询样方
     * 
     * @param code 样方编码
     * @return 样方
     */
    default PlantQuadratDO selectByCode(String code) {
        return selectOne(PlantQuadratDO::getCode, code);
    }
    
    /**
     * 根据编码和站点ID查询样方
     * 
     * @param code 样方编码
     * @param siteId 站点ID
     * @return 样方
     */
    default PlantQuadratDO selectByCodeAndSiteId(String code, Long siteId) {
        return selectOne(new LambdaQueryWrapperX<PlantQuadratDO>()
                .eq(PlantQuadratDO::getCode, code)
                .eq(PlantQuadratDO::getSiteId, siteId));
    }

    default List<PlantQuadratDO> selectListByCodePrefixAndType(String prefix, Integer type) {
        LambdaQueryWrapperX<PlantQuadratDO> wrapper = new LambdaQueryWrapperX<>();
        wrapper.eqIfPresent(PlantQuadratDO::getType, type);
        wrapper.likeRight(PlantQuadratDO::getCode, prefix + "-");
        return selectList(wrapper.orderByDesc(PlantQuadratDO::getId));
    }

    /**
     * 根据样方名称前缀匹配，返回样方ID集合
     */
    default List<Long> selectIdsByNamePrefix(String keyword) {
        if (keyword == null || keyword.isEmpty()) return java.util.Collections.emptyList();
        String like = keyword + "%";
        return selectList(new LambdaQueryWrapperX<PlantQuadratDO>()
                .likeIfPresent(PlantQuadratDO::getName, like))
                .stream().map(PlantQuadratDO::getId).collect(Collectors.toList());
    }

    /**
     * 根据样方编码前缀匹配，返回样方ID集合
     */
    default List<Long> selectIdsByCodePrefix(String keyword) {
        if (keyword == null || keyword.isEmpty()) return java.util.Collections.emptyList();
        String like = keyword + "%";
        return selectList(new LambdaQueryWrapperX<PlantQuadratDO>()
                .likeIfPresent(PlantQuadratDO::getCode, like))
                .stream().map(PlantQuadratDO::getId).collect(Collectors.toList());
    }
}
