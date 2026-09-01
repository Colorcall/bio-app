package cn.iocoder.yudao.module.portal.biz.dal.dataobject.news;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 门户新闻 DO
 *
 * @author 曾祥军
 */
@TableName("portal_news")
@Data
@EqualsAndHashCode(callSuper = true)
public class PortalNewsDO extends BaseDO {

    /**
     * 新闻ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 新闻标题
     */
    private String title;

    /**
     * 摘要
     */
    private String summary;

    /**
     * 正文内容（HTML格式）
     */
    private String content;

    /**
     * 封面图片URL
     */
    private String coverImage;

    /**
     * 作者
     */
    private String author;

    /**
     * 发布日期
     */
    private LocalDateTime publishDate;

    /**
     * 状态：0-草稿 1-已发布 2-已下架
     */
    private Integer status;

    /**
     * 浏览次数
     */
    private Integer viewCount;

    /**
     * 分类
     */
    private String category;

    /**
     * 标签（JSON数组格式）
     */
    private String tags;

    /**
     * 排序号
     */
    private Integer sort;

}
