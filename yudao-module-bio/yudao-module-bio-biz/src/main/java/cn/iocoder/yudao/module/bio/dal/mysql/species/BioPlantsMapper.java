package cn.iocoder.yudao.module.bio.dal.mysql.species;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.QueryWrapperX;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsPageReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioPlantsDO;
import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 植物信息 Mapper
 */
@Mapper
public interface BioPlantsMapper extends BaseMapperX<BioPlantsDO> {

    String IMAGE_FIRST_ORDER = "CASE WHEN COALESCE("
            + "NULLIF(TRIM(community_image_url), ''), NULLIF(TRIM(whole_image_url), ''), "
            + "NULLIF(TRIM(leaf_image_url), ''), NULLIF(TRIM(root_image_url), ''), "
            + "NULLIF(TRIM(stem_image_url), ''), NULLIF(TRIM(flower_image_url), ''), "
            + "NULLIF(TRIM(fruit_image_url), '')) IS NULL THEN 1 ELSE 0 END";

    /**
     * 分页查询（支持分类筛选）
     */
    List<BioPlantsDO> selectPageWithFilter(@Param("chineseName") String chineseName,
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
     * 根据植物名称查询
     *
     * @param chineseName 植物名称
     * @return 植物信息
     */
    default BioPlantsDO selectByName(String chineseName) {
        return selectOne(BioPlantsDO::getChineseName, chineseName);
    }

    /**
     * 分页查询
     *
     * @param reqVO 查询条件
     * @return 分页结果
     */
    default PageResult<BioPlantsDO> selectPage(BioPlantsPageReqVO reqVO) {
        QueryWrapperX<BioPlantsDO> query = new QueryWrapperX<BioPlantsDO>()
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
     * 查询导出列表
     *
     * @param reqVO 查询条件
     * @return 导出列表
     */
    default List<BioPlantsDO> selectList(BioPlantsExportReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<BioPlantsDO>()
                .likeIfPresent(BioPlantsDO::getChineseName, reqVO.getChineseName())
                .likeIfPresent(BioPlantsDO::getSpeciesNameLatin, reqVO.getSpeciesNameLatin())
                .likeIfPresent(BioPlantsDO::getAlias, reqVO.getAlias())
                .eqIfPresent(BioPlantsDO::getGenusId, reqVO.getGenusId())
                .eqIfPresent(BioPlantsDO::getProtectionLevel, reqVO.getProtectionLevel())
                .eqIfPresent(BioPlantsDO::getEndangeredLevel, reqVO.getEndangeredLevel())
                .betweenIfPresent(BioPlantsDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(BioPlantsDO::getCreateTime));
    }

    /**
     * 导出查询，包含分类层级信息，支持筛选
     *
     * @param tenantId         租户ID
     * @param chineseName      中文名（模糊匹配）
     * @param speciesNameLatin 拉丁名（模糊匹配）
     * @param protectionLevel  保护等级
     * @param endangeredLevel  濒危等级
     * @param createTimeStart  创建时间开始
     * @param createTimeEnd    创建时间结束
     * @return 植物信息列表
     */
    List<BioPlantsDO> selectListWithClassification(@Param("tenantId") Long tenantId,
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
     * @return 植物信息列表
     */
    List<BioPlantsDO> fullTextSearch(@Param("keyword") String keyword, @Param("limit") int limit);
}
