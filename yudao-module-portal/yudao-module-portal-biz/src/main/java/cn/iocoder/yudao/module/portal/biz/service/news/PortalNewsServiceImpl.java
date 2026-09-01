package cn.iocoder.yudao.module.portal.biz.service.news;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsCreateReqVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsPageReqVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsRespVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsUpdateReqVO;
import cn.iocoder.yudao.module.portal.biz.dal.dataobject.news.PortalNewsDO;
import cn.iocoder.yudao.module.portal.biz.dal.mysql.news.PortalNewsMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.portal.biz.enums.ErrorCodeConstants.NEWS_NOT_EXISTS;

/**
 * 门户新闻 Service 实现类
 *
 * @author 曾祥军
 */
@Service
@Validated
public class PortalNewsServiceImpl implements PortalNewsService {

    @Resource
    private PortalNewsMapper newsMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createNews(PortalNewsCreateReqVO createReqVO) {
        // 创建新闻对象
        PortalNewsDO news = BeanUtils.toBean(createReqVO, PortalNewsDO.class);
        news.setStatus(0); // 默认为草稿状态
        news.setViewCount(0); // 初始化浏览量为0
        
        // 插入数据库
        newsMapper.insert(news);
        return news.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateNews(PortalNewsUpdateReqVO updateReqVO) {
        // 校验新闻是否存在
        validateNewsExists(updateReqVO.getId());
        
        // 更新新闻
        PortalNewsDO updateObj = BeanUtils.toBean(updateReqVO, PortalNewsDO.class);
        newsMapper.updateById(updateObj);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteNews(Long id) {
        // 校验新闻是否存在
        validateNewsExists(id);
        
        // 删除新闻
        newsMapper.deleteById(id);
    }

    @Override
    public PortalNewsRespVO getNews(Long id) {
        PortalNewsDO news = newsMapper.selectById(id);
        return BeanUtils.toBean(news, PortalNewsRespVO.class);
    }

    @Override
    public PageResult<PortalNewsRespVO> getNewsPage(PortalNewsPageReqVO pageReqVO) {
        PageResult<PortalNewsDO> pageResult = newsMapper.selectPage(pageReqVO);
        return BeanUtils.toBean(pageResult, PortalNewsRespVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateNewsStatus(Long id, Integer status) {
        // 校验新闻是否存在
        PortalNewsDO news = validateNewsExists(id);
        
        // 更新状态
        PortalNewsDO updateObj = new PortalNewsDO();
        updateObj.setId(id);
        updateObj.setStatus(status);
        
        // 如果是发布状态，设置发布时间
        // 1. 首次发布（从草稿到发布）
        // 2. 重新发布（从已下架到发布）- 更新发布时间为当前时间
        if (status == 1) {
            if (news.getPublishDate() == null || news.getStatus() == 2) {
                updateObj.setPublishDate(LocalDateTime.now());
            }
        }
        
        newsMapper.updateById(updateObj);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishNews(Long id) {
        updateNewsStatus(id, 1);
    }

    @Override
    public List<PortalNewsRespVO> getPublishedNewsList(String category, Integer limit) {
        List<PortalNewsDO> list = newsMapper.selectPublishedList(category, limit);
        return BeanUtils.toBean(list, PortalNewsRespVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PortalNewsRespVO getNewsDetailWithViewCount(Long id) {
        // 获取新闻详情
        PortalNewsDO news = newsMapper.selectById(id);
        if (news == null) {
            return null;
        }
        
        // 增加浏览量
        newsMapper.incrementViewCount(id);
        
        // 返回结果
        return BeanUtils.toBean(news, PortalNewsRespVO.class);
    }

    /**
     * 校验新闻是否存在
     */
    private PortalNewsDO validateNewsExists(Long id) {
        PortalNewsDO news = newsMapper.selectById(id);
        if (news == null) {
            throw exception(NEWS_NOT_EXISTS);
        }
        return news;
    }

}
