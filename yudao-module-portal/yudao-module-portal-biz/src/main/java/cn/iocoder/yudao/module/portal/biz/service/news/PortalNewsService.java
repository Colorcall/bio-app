package cn.iocoder.yudao.module.portal.biz.service.news;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsCreateReqVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsPageReqVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsRespVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsUpdateReqVO;

import javax.validation.Valid;
import java.util.List;

/**
 * 门户新闻 Service 接口
 *
 * @author 曾祥军
 */
public interface PortalNewsService {

    /**
     * 创建新闻
     *
     * @param createReqVO 创建信息
     * @return 新闻ID
     */
    Long createNews(@Valid PortalNewsCreateReqVO createReqVO);

    /**
     * 更新新闻
     *
     * @param updateReqVO 更新信息
     */
    void updateNews(@Valid PortalNewsUpdateReqVO updateReqVO);

    /**
     * 删除新闻
     *
     * @param id 新闻ID
     */
    void deleteNews(Long id);

    /**
     * 获取新闻详情
     *
     * @param id 新闻ID
     * @return 新闻详情
     */
    PortalNewsRespVO getNews(Long id);

    /**
     * 分页查询新闻列表
     *
     * @param pageReqVO 分页查询参数
     * @return 新闻分页结果
     */
    PageResult<PortalNewsRespVO> getNewsPage(PortalNewsPageReqVO pageReqVO);

    /**
     * 更新新闻状态
     *
     * @param id 新闻ID
     * @param status 状态：0-草稿 1-已发布 2-已下架
     */
    void updateNewsStatus(Long id, Integer status);

    /**
     * 发布新闻
     *
     * @param id 新闻ID
     */
    void publishNews(Long id);

    /**
     * 获取已发布的新闻列表（门户用）
     *
     * @param category 分类（可选）
     * @param limit 限制数量（可选）
     * @return 已发布新闻列表
     */
    List<PortalNewsRespVO> getPublishedNewsList(String category, Integer limit);

    /**
     * 获取新闻详情并增加浏览量（门户用）
     *
     * @param id 新闻ID
     * @return 新闻详情
     */
    PortalNewsRespVO getNewsDetailWithViewCount(Long id);

}
