package cn.iocoder.yudao.module.portal.biz.controller.portal.news;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsRespVO;
import cn.iocoder.yudao.module.portal.biz.service.news.PortalNewsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.annotation.security.PermitAll;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 门户前端 - 新闻 Controller（公开访问）
 *
 * @author 曾祥军
 */
@Tag(name = "门户前端 - 新闻")
@RestController
@RequestMapping("/portal/news/portal")
@Validated
@PermitAll
public class PortalNewsPortalController {

    @Resource
    private PortalNewsService newsService;

    @GetMapping("/list")
    @Operation(summary = "获取已发布新闻列表")
    @PermitAll
    public CommonResult<List<PortalNewsRespVO>> getPublishedNewsList(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "limit", required = false) Integer limit) {
        return success(newsService.getPublishedNewsList(category, limit));
    }

    @GetMapping("/get/{id}")
    @Operation(summary = "获取新闻详情（增加浏览量）")
    @Parameter(name = "id", description = "新闻ID", required = true, example = "1")
    @PermitAll
    public CommonResult<PortalNewsRespVO> getNewsDetail(@PathVariable("id") Long id) {
        return success(newsService.getNewsDetailWithViewCount(id));
    }

    @GetMapping("/latest")
    @Operation(summary = "获取最新新闻")
    @Parameter(name = "limit", description = "限制数量", example = "5")
    @PermitAll
    public CommonResult<List<PortalNewsRespVO>> getLatestNews(
            @RequestParam(value = "limit", defaultValue = "5") Integer limit) {
        return success(newsService.getPublishedNewsList(null, limit));
    }

    @GetMapping("/by-category")
    @Operation(summary = "按分类获取新闻")
    @Parameter(name = "category", description = "分类名称", required = true, example = "保护动态")
    @PermitAll
    public CommonResult<List<PortalNewsRespVO>> getNewsByCategory(
            @RequestParam("category") String category) {
        return success(newsService.getPublishedNewsList(category, null));
    }

}
