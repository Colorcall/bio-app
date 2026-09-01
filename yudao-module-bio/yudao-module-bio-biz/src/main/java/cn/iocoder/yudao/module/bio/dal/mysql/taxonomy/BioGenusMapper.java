package cn.iocoder.yudao.module.bio.dal.mysql.taxonomy;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusPageReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy.BioGenusDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 生物属 Mapper
 */
@Mapper
public interface BioGenusMapper extends BaseMapperX<BioGenusDO> {

    /**
     * 根据科ID查询属列表
     *
     * @param familyId 科ID
     * @return 属列表
     */
    default List<BioGenusDO> selectListByFamilyId(Long familyId) {
        return selectList(new LambdaQueryWrapperX<BioGenusDO>()
                .eq(BioGenusDO::getFamilyId, familyId));
    }

    /**
     * 根据条件分页查询属列表
     * 
     * @param pageReqVO 分页条件
     * @return 属分页列表
     */
    default PageResult<BioGenusDO> selectPage(BioGenusPageReqVO pageReqVO) {
        return selectPage(pageReqVO, new LambdaQueryWrapperX<BioGenusDO>()
                .likeIfPresent(BioGenusDO::getGenusNameChinese, pageReqVO.getGenusName())
                .likeIfPresent(BioGenusDO::getGenusNameLatin, pageReqVO.getLatinName())
                .eqIfPresent(BioGenusDO::getFamilyId, pageReqVO.getFamilyId())
                .betweenIfPresent(BioGenusDO::getCreateTime, pageReqVO.getCreateTime())
                .orderByDesc(BioGenusDO::getGenusId));
    }

    /**
     * 根据条件查询属列表（用于导出）
     * 
     * @param exportReqVO 导出条件
     * @return 属列表
     */
    default List<BioGenusDO> selectList(BioGenusExportReqVO exportReqVO) {
        return selectList(new LambdaQueryWrapperX<BioGenusDO>()
                .likeIfPresent(BioGenusDO::getGenusNameChinese, exportReqVO.getGenusName())
                .likeIfPresent(BioGenusDO::getGenusNameLatin, exportReqVO.getLatinName())
                .eqIfPresent(BioGenusDO::getFamilyId, exportReqVO.getFamilyId())
                .betweenIfPresent(BioGenusDO::getCreateTime, exportReqVO.getCreateTime())
                .orderByDesc(BioGenusDO::getGenusId));
    }
}
