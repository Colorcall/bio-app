package cn.iocoder.yudao.module.portal.biz.controller.admin.news;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsCreateReqVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsPageReqVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsRespVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo.PortalNewsUpdateReqVO;
import cn.iocoder.yudao.module.portal.biz.service.news.PortalNewsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 门户新闻 Controller
 *
 * @author 曾祥军
 */
@Tag(name = "管理后台 - 门户新闻")
@RestController
@RequestMapping("/portal/news")
@Validated
public class PortalNewsController {

    @Resource
    private PortalNewsService newsService;

    @PostMapping("/create")
    @Operation(summary = "创建新闻")
    @PreAuthorize("@ss.hasPermission('portal:news:create')")
    public CommonResult<Long> createNews(@Valid @RequestBody PortalNewsCreateReqVO createReqVO) {
        return success(newsService.createNews(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新新闻")
    @PreAuthorize("@ss.hasPermission('portal:news:update')")
    public CommonResult<Boolean> updateNews(@Valid @RequestBody PortalNewsUpdateReqVO updateReqVO) {
        newsService.updateNews(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除新闻")
    @Parameter(name = "id", description = "新闻ID", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('portal:news:delete')")
    public CommonResult<Boolean> deleteNews(@RequestParam("id") Long id) {
        newsService.deleteNews(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获取新闻详情")
    @Parameter(name = "id", description = "新闻ID", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('portal:news:query')")
    public CommonResult<PortalNewsRespVO> getNews(@RequestParam("id") Long id) {
        return success(newsService.getNews(id));
    }

    @GetMapping("/page")
    @Operation(summary = "获取新闻分页")
    @PreAuthorize("@ss.hasPermission('portal:news:query')")
    public CommonResult<PageResult<PortalNewsRespVO>> getNewsPage(@Valid PortalNewsPageReqVO pageReqVO) {
        return success(newsService.getNewsPage(pageReqVO));
    }

    @PutMapping("/update-status")
    @Operation(summary = "更新新闻状态")
    @PreAuthorize("@ss.hasPermission('portal:news:update')")
    public CommonResult<Boolean> updateNewsStatus(
            @RequestParam("id") Long id,
            @RequestParam("status") Integer status) {
        newsService.updateNewsStatus(id, status);
        return success(true);
    }

    @PutMapping("/publish")
    @Operation(summary = "发布新闻")
    @Parameter(name = "id", description = "新闻ID", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('portal:news:update')")
    public CommonResult<Boolean> publishNews(@RequestParam("id") Long id) {
        newsService.publishNews(id);
        return success(true);
    }

}
