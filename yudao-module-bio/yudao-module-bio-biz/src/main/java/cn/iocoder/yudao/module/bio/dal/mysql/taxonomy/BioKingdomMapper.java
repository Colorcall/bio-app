package cn.iocoder.yudao.module.bio.dal.mysql.taxonomy;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomPageReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy.BioKingdomDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 生物界 Mapper
 */
@Mapper
public interface BioKingdomMapper extends BaseMapperX<BioKingdomDO> {

    default PageResult<BioKingdomDO> selectPage(BioKingdomPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<BioKingdomDO>()
                .likeIfPresent(BioKingdomDO::getKingdomNameLatin, reqVO.getKingdomNameLatin())
                .likeIfPresent(BioKingdomDO::getKingdomNameChinese, reqVO.getKingdomNameChinese())
                .betweenIfPresent(BioKingdomDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(BioKingdomDO::getKingdomId));
    }

    default List<BioKingdomDO> selectList(BioKingdomExportReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<BioKingdomDO>()
                .likeIfPresent(BioKingdomDO::getKingdomNameLatin, reqVO.getKingdomNameLatin())
                .likeIfPresent(BioKingdomDO::getKingdomNameChinese, reqVO.getKingdomNameChinese())
                .betweenIfPresent(BioKingdomDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(BioKingdomDO::getKingdomId));
    }

}
