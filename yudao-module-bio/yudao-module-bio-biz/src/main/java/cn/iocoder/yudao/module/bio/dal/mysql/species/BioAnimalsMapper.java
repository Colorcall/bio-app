package cn.iocoder.yudao.module.bio.dal.mysql.species;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.QueryWrapperX;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsPageReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioAnimalsDO;
import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 动物信息 Mapper
 */
@Mapper
public interface BioAnimalsMapper extends BaseMapperX<BioAnimalsDO> {

    String IMAGE_FIRST_ORDER = "CASE WHEN COALESCE("
            + "NULLIF(TRIM(appearance_image_url), ''), NULLIF(TRIM(head_image_url), ''), "
            + "NULLIF(TRIM(body_image_url), ''), NULLIF(TRIM(habitat_image_url), ''), "
            + "NULLIF(TRIM(limps_image_url), ''), NULLIF(TRIM(tail_image_url), '')) "
            + "IS NULL THEN 1 ELSE 0 END";

    /**
     * 分页查询（支持分类筛选）
     */
    List<BioAnimalsDO> selectPageWithFilter(@Param("chineseName") String chineseName,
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
     *
     * @param reqVO 查询条件
     * @return 分页结果
     */
    default PageResult<BioAnimalsDO> selectPage(BioAnimalsPageReqVO reqVO) {
        QueryWrapperX<BioAnimalsDO> query = new QueryWrapperX<BioAnimalsDO>()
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
        query.orderByDesc("animal_id");
        return selectPage(reqVO, query);
    }

    default List<BioAnimalsDO> selectList(BioAnimalsExportReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<BioAnimalsDO>()
                .likeIfPresent(BioAnimalsDO::getChineseName, reqVO.getChineseName())
                .likeIfPresent(BioAnimalsDO::getSpeciesNameLatin, reqVO.getSpeciesNameLatin())
                .likeIfPresent(BioAnimalsDO::getAlias, reqVO.getAlias())
                .eqIfPresent(BioAnimalsDO::getGenusId, reqVO.getGenusId())
                .eqIfPresent(BioAnimalsDO::getProtectionLevel, reqVO.getProtectionLevel())
                .eqIfPresent(BioAnimalsDO::getEndangeredLevel, reqVO.getEndangeredLevel())
                .eqIfPresent(BioAnimalsDO::getDisplayed, reqVO.getDisplayed())
                .betweenIfPresent(BioAnimalsDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(BioAnimalsDO::getAnimalId));
    }

    /**
     * 查询动物列表，包含分类层级信息，支持筛选
     *
     * @param tenantId         租户ID
     * @param chineseName      中文名（模糊匹配）
     * @param speciesNameLatin 拉丁名（模糊匹配）
     * @param protectionLevel  保护等级
     * @param endangeredLevel  濒危等级
     * @param createTimeStart  创建时间开始
     * @param createTimeEnd    创建时间结束
     * @return 动物列表
     */
    List<BioAnimalsDO> selectListWithClassification(@Param("tenantId") Long tenantId,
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
     * @return 动物信息列表
     */
    List<BioAnimalsDO> fullTextSearch(@Param("keyword") String keyword, @Param("limit") int limit);
}
