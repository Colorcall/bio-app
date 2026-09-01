package cn.iocoder.yudao.module.portal.biz.dal.mysql.news;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsPageReqVO;
import cn.iocoder.yudao.module.portal.biz.dal.dataobject.news.PortalNewsDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 门户新闻 Mapper
 *
 * @author 曾祥军
 */
@Mapper
public interface PortalNewsMapper extends BaseMapperX<PortalNewsDO> {

    /**
     * 分页查询新闻列表
     */
    default PageResult<PortalNewsDO> selectPage(PortalNewsPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<PortalNewsDO>()
                .likeIfPresent(PortalNewsDO::getTitle, reqVO.getTitle())
                .eqIfPresent(PortalNewsDO::getStatus, reqVO.getStatus())
                .eqIfPresent(PortalNewsDO::getCategory, reqVO.getCategory())
                .betweenIfPresent(PortalNewsDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(PortalNewsDO::getSort)
                .orderByDesc(PortalNewsDO::getPublishDate)
                .orderByDesc(PortalNewsDO::getCreateTime));
    }

    /**
     * 获取已发布的新闻列表
     */
    default List<PortalNewsDO> selectPublishedList(String category, Integer limit) {
        return selectList(new LambdaQueryWrapperX<PortalNewsDO>()
                .eq(PortalNewsDO::getStatus, 1) // 1-已发布
                .eqIfPresent(PortalNewsDO::getCategory, category)
                .orderByDesc(PortalNewsDO::getSort)
                .orderByDesc(PortalNewsDO::getPublishDate)
                .last(limit != null ? "LIMIT " + limit : ""));
    }

    /**
     * 增加浏览量
     */
    @Update("UPDATE portal_news SET view_count = view_count + 1 WHERE id = #{id} AND deleted = 0")
    void incrementViewCount(@Param("id") Long id);

}
