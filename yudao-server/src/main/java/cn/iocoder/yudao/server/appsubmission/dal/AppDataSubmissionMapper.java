package cn.iocoder.yudao.server.appsubmission.dal;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.server.appsubmission.controller.vo.AppDataSubmissionPageReqVO;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.apache.ibatis.annotations.Mapper;
import java.time.LocalDateTime;

@Mapper
public interface AppDataSubmissionMapper extends BaseMapperX<AppDataSubmissionDO> {

    default AppDataSubmissionDO selectByClientRecordId(Long tenantId, Long submitterId, String clientRecordId) {
        return selectOne(new LambdaQueryWrapperX<AppDataSubmissionDO>()
                .eq(AppDataSubmissionDO::getTenantId, tenantId)
                .eq(AppDataSubmissionDO::getSubmitterId, submitterId)
                .eq(AppDataSubmissionDO::getClientRecordId, clientRecordId));
    }

    default PageResult<AppDataSubmissionDO> selectPage(AppDataSubmissionPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<AppDataSubmissionDO>()
                .eqIfPresent(AppDataSubmissionDO::getModuleType, reqVO.getModuleType())
                .eqIfPresent(AppDataSubmissionDO::getStatus, reqVO.getStatus())
                .eqIfPresent(AppDataSubmissionDO::getSubmitterId, reqVO.getSubmitterId())
                .likeIfPresent(AppDataSubmissionDO::getBizTitle, reqVO.getBizTitle())
                .likeIfPresent(AppDataSubmissionDO::getSubmitterName, reqVO.getSubmitterName())
                .orderByDesc(AppDataSubmissionDO::getId));
    }

    default int claimForReview(Long id) {
        return update(null, new LambdaUpdateWrapper<AppDataSubmissionDO>()
                .eq(AppDataSubmissionDO::getId, id)
                .eq(AppDataSubmissionDO::getStatus, 0)
                .set(AppDataSubmissionDO::getStatus, 3));
    }

    default int updatePendingPayload(Long id, String expected, String payload) {
        return update(null, new LambdaUpdateWrapper<AppDataSubmissionDO>()
                .eq(AppDataSubmissionDO::getId, id).eq(AppDataSubmissionDO::getStatus, 0)
                .apply("SHA2(payload, 256) = SHA2({0}, 256)", expected)
                .set(AppDataSubmissionDO::getPayload, payload));
    }

    default int updatePendingPayload(Long id, String expected, String payload, Long reviewerId) {
        return update(null, new LambdaUpdateWrapper<AppDataSubmissionDO>()
                .eq(AppDataSubmissionDO::getId, id).eq(AppDataSubmissionDO::getStatus, 0)
                .apply("SHA2(payload, 256) = SHA2({0}, 256)", expected)
                .set(AppDataSubmissionDO::getPayload, payload)
                .set(AppDataSubmissionDO::getUpdater, String.valueOf(reviewerId))
                .set(AppDataSubmissionDO::getUpdateTime, LocalDateTime.now()));
    }
}
