package cn.iocoder.yudao.module.bio.dal.mysql.species;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.QueryWrapperX;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioFungiExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioFungiPageReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioFungiDO;
import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 真菌信息 Mapper
 */
@Mapper
public interface BioFungiMapper extends BaseMapperX<BioFungiDO> {

    String IMAGE_FIRST_ORDER = "CASE WHEN NULLIF(TRIM(image_url), '') IS NULL THEN 1 ELSE 0 END";

    /**
     * 分页查询（支持分类筛选）
     */
    List<BioFungiDO> selectPageWithFilter(@Param("chineseName") String chineseName,
            @Param("speciesNameLatin") String speciesNameLatin,
            @Param("phylumName") String phylumName,
            @Param("className") String className,
            @Param("orderName") String orderName,
            @Param("familyName") String familyName,
            @Param("genusName") String genusName,
            @Param("createTimeStart") LocalDateTime createTimeStart,
            @Param("createTimeEnd") LocalDateTime createTimeEnd,
            @Param("imageFirst") Boolean imageFirst,
            @Param("offset") int offset,
            @Param("pageSize") int pageSize);

    /**
     * 分页查询计数（支持分类筛选）
     */
    Long selectCountWithFilter(@Param("chineseName") String chineseName,
            @Param("speciesNameLatin") String speciesNameLatin,
            @Param("phylumName") String phylumName,
            @Param("className") String className,
            @Param("orderName") String orderName,
            @Param("familyName") String familyName,
            @Param("genusName") String genusName,
            @Param("createTimeStart") LocalDateTime createTimeStart,
            @Param("createTimeEnd") LocalDateTime createTimeEnd);

    /**
     * 分页查询
     */
    default PageResult<BioFungiDO> selectPage(BioFungiPageReqVO reqVO) {
        QueryWrapperX<BioFungiDO> query = new QueryWrapperX<BioFungiDO>()
                .likeIfPresent("chinese_name", reqVO.getChineseName())
                .likeIfPresent("species_name_latin", reqVO.getSpeciesNameLatin())
                .likeIfPresent("alias", reqVO.getAlias())
                .eqIfPresent("genus_id", reqVO.getGenusId())
                .eqIfPresent("protection_level", reqVO.getProtectionLevel())
                .eqIfPresent("endangered_level", reqVO.getEndangeredLevel())
                .eqIfPresent("displayed", reqVO.getDisplayed())
                .betweenIfPresent("create_time", reqVO.getCreateTime());
        if (Boolean.TRUE.equals(reqVO.getImageFirst())) {
            query.orderByAsc(IMAGE_FIRST_ORDER);
        }
        query.orderByDesc("create_time");
        return selectPage(reqVO, query);
    }

    /**
     * 列表查询（导出）
     */
    default List<BioFungiDO> selectList(BioFungiExportReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<BioFungiDO>()
                .likeIfPresent(BioFungiDO::getChineseName, reqVO.getChineseName())
                .likeIfPresent(BioFungiDO::getSpeciesNameLatin, reqVO.getSpeciesNameLatin())
                .likeIfPresent(BioFungiDO::getAlias, reqVO.getAlias())
                .eqIfPresent(BioFungiDO::getGenusId, reqVO.getGenusId())
                .eqIfPresent(BioFungiDO::getProtectionLevel, reqVO.getProtectionLevel())
                .eqIfPresent(BioFungiDO::getEndangeredLevel, reqVO.getEndangeredLevel())
                .eqIfPresent(BioFungiDO::getDisplayed, reqVO.getDisplayed())
                .betweenIfPresent(BioFungiDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(BioFungiDO::getCreateTime));
    }

    /**
     * 查询导出列表，包含分类层级信息，支持筛选
     * 
     * @param tenantId         租户ID
     * @param chineseName      中文名（模糊匹配）
     * @param speciesNameLatin 拉丁名（模糊匹配）
     * @param protectionLevel  保护等级
     * @param endangeredLevel  濒危等级
     * @param createTimeStart  创建时间开始
     * @param createTimeEnd    创建时间结束
     */
    List<BioFungiDO> selectListWithClassification(@Param("tenantId") Long tenantId,
            @Param("chineseName") String chineseName,
            @Param("speciesNameLatin") String speciesNameLatin,
            @Param("protectionLevel") String protectionLevel,
            @Param("endangeredLevel") String endangeredLevel,
            @Param("createTimeStart") LocalDateTime createTimeStart,
            @Param("createTimeEnd") LocalDateTime createTimeEnd);

    /**
     * 全文搜索
     * @param keyword 搜索关键词
     * @param limit 返回数量限制
     * @return 真菌信息列表
     */
    List<BioFungiDO> fullTextSearch(@Param("keyword") String keyword, @Param("limit") int limit);
}
