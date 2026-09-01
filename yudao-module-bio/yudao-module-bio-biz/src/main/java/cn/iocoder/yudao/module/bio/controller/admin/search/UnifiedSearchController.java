package cn.iocoder.yudao.module.bio.controller.admin.search;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.bio.controller.admin.search.vo.UnifiedSearchResultVO;
import cn.iocoder.yudao.module.bio.service.search.UnifiedSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 统一搜索")
@RestController
@RequestMapping("/bio/search")
@Validated
public class UnifiedSearchController {

    @Resource
    private UnifiedSearchService unifiedSearchService;

    @GetMapping("/unified")
    @Operation(summary = "统一搜索", description = "跨物种搜索，支持动物、植物、真菌")
    @Parameter(name = "keyword", description = "搜索关键词", required = true)
    @Parameter(name = "pageSize", description = "每类物种返回数量，默认10")
    @PreAuthorize("@ss.hasPermission('bio:animals:query')")
    public CommonResult<UnifiedSearchResultVO> search(
            @RequestParam("keyword") String keyword,
            @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize) {
        return success(unifiedSearchService.search(keyword, pageSize));
    }

    @GetMapping("/quick")
    @Operation(summary = "快速搜索", description = "用于搜索建议，每类最多返回5条")
    @Parameter(name = "keyword", description = "搜索关键词", required = true)
    @PreAuthorize("@ss.hasPermission('bio:animals:query')")
    public CommonResult<UnifiedSearchResultVO> quickSearch(@RequestParam("keyword") String keyword) {
        return success(unifiedSearchService.quickSearch(keyword));
    }
}
