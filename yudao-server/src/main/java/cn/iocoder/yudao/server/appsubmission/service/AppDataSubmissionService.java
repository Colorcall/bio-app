package cn.iocoder.yudao.server.appsubmission.service;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.server.appsubmission.controller.vo.*;

public interface AppDataSubmissionService {
    Long create(AppDataSubmissionCreateReqVO reqVO, Long submitterId);
    Long receipt(AppDataSubmissionCreateReqVO reqVO, Long submitterId);
    PageResult<AppDataSubmissionRespVO> getPage(AppDataSubmissionPageReqVO reqVO);
    AppDataSubmissionRespVO get(Long id);
    void edit(AppDataSubmissionEditReqVO reqVO, Long editorId);
    void review(AppDataSubmissionReviewReqVO reqVO, Long reviewerId);
    void replaceAttachment(AppDataSubmissionAttachmentReqVO reqVO);
    AppDataSubmissionReviewCheckRespVO checkReview(Long id);
    void correctIdentity(AppDataSubmissionIdentityReqVO reqVO, Long reviewerId);
}
