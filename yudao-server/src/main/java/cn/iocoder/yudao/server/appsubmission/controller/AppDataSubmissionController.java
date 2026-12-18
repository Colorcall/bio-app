package cn.iocoder.yudao.server.appsubmission.controller.admin;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.server.appsubmission.controller.vo.*;
import cn.iocoder.yudao.server.appsubmission.service.AppDataSubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;

@Tag(name = "App 数据提交审核")
@RestController
@RequestMapping("/app/submission")
@Validated
public class AppDataSubmissionController {

    @Resource
    private AppDataSubmissionService service;

    @PostMapping("/create")
    @Operation(summary = "App 提交待审核数据")
    public CommonResult<Long> create(@Valid @RequestBody AppDataSubmissionCreateReqVO reqVO) {
        return success(service.create(reqVO, getLoginUserId()));
    }

    @PostMapping("/receipt")
    @Operation(summary = "按原请求核验本人提交回执，无匹配编号时返回 0")
    public CommonResult<Long> receipt(@Valid @RequestBody AppDataSubmissionCreateReqVO reqVO) {
        return success(service.receipt(reqVO, getLoginUserId()));
    }

    @GetMapping("/my-page")
    @Operation(summary = "查询我提交的数据")
    public CommonResult<PageResult<AppDataSubmissionRespVO>> getMyPage(@Valid AppDataSubmissionPageReqVO reqVO) {
        reqVO.setSubmitterId(getLoginUserId());
        return success(service.getPage(reqVO));
    }

    @GetMapping("/page")
    @Operation(summary = "管理端查询待审核数据")
    @PreAuthorize("@ss.hasPermission('app:submission:review')")
    public CommonResult<PageResult<AppDataSubmissionRespVO>> getPage(@Valid AppDataSubmissionPageReqVO reqVO) {
        return success(service.getPage(reqVO));
    }

    @GetMapping("/get")
    @Operation(summary = "管理端查询提交详情")
    @PreAuthorize("@ss.hasPermission('app:submission:review')")
    public CommonResult<AppDataSubmissionRespVO> get(@RequestParam("id") Long id) {
        return success(service.get(id));
    }

    @PutMapping("/edit")
    @Operation(summary = "保存待审核采集记录的修改，不执行审核")
    @PreAuthorize("@ss.hasPermission('app:submission:review')")
    public CommonResult<Boolean> edit(@Valid @RequestBody AppDataSubmissionEditReqVO reqVO) {
        service.edit(reqVO, getLoginUserId());
        return success(true);
    }

    @PutMapping("/review")
    @Operation(summary = "审核通过或驳回 App 数据")
    @PreAuthorize("@ss.hasPermission('app:submission:review')")
    public CommonResult<Boolean> review(@Valid @RequestBody AppDataSubmissionReviewReqVO reqVO) {
        service.review(reqVO, getLoginUserId());
        return success(true);
    }

    @GetMapping("/review-check")
    @PreAuthorize("@ss.hasPermission('app:submission:review')")
    public CommonResult<AppDataSubmissionReviewCheckRespVO> checkReview(@RequestParam("id") Long id) {
        return success(service.checkReview(id));
    }

    @PutMapping("/identity")
    @PreAuthorize("@ss.hasPermission('app:submission:review')")
    public CommonResult<Boolean> correctIdentity(@Valid @RequestBody AppDataSubmissionIdentityReqVO reqVO) {
        service.correctIdentity(reqVO, getLoginUserId());
        return success(true);
    }

    @PutMapping("/attachment")
    @Operation(summary = "管理端为待审核数据补充或替换附件")
    @PreAuthorize("@ss.hasPermission('app:submission:review')")
    public CommonResult<Boolean> replaceAttachment(
            @Valid @RequestBody AppDataSubmissionAttachmentReqVO reqVO) {
        service.replaceAttachment(reqVO);
        return success(true);
    }
}
