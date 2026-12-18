package cn.iocoder.yudao.server.appsubmission.dal;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.server.appsubmission.controller.vo.AppDataSubmissionPageReqVO;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;
import java.util.List;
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

    default AppDataSubmissionDO lockForEdit(Long id, Long tenantId) {
        return selectOne(new LambdaQueryWrapperX<AppDataSubmissionDO>()
                .eq(AppDataSubmissionDO::getId, id).eq(AppDataSubmissionDO::getTenantId, tenantId)
                .last("FOR UPDATE"));
    }

    default int updatePendingDetails(AppDataSubmissionDO row, Long editorId) {
        return update(null, new LambdaUpdateWrapper<AppDataSubmissionDO>()
                .eq(AppDataSubmissionDO::getId, row.getId())
                .eq(AppDataSubmissionDO::getTenantId, row.getTenantId())
                .eq(AppDataSubmissionDO::getStatus, 0)
                .set(AppDataSubmissionDO::getBizTitle, row.getBizTitle())
                .set(AppDataSubmissionDO::getBizSummary, row.getBizSummary())
                .set(AppDataSubmissionDO::getPayload, row.getPayload())
                .set(AppDataSubmissionDO::getUpdater, String.valueOf(editorId))
                .set(AppDataSubmissionDO::getUpdateTime, LocalDateTime.now()));
    }

    @Insert("INSERT INTO app_submission_edit_log " +
            "(tenant_id,submission_id,editor_id,editor_name,reason,changes_json) " +
            "VALUES (#{tenantId},#{id},#{editorId},#{name},#{reason},#{changes})")
    int appendEdit(@Param("tenantId") Long tenantId, @Param("id") Long id,
                   @Param("editorId") Long editorId, @Param("name") String name,
                   @Param("reason") String reason, @Param("changes") String changes);

    @Select("SELECT editor_name,reason,changes_json,created_at FROM app_submission_edit_log " +
            "WHERE tenant_id=#{tenantId} AND submission_id=#{id} ORDER BY id DESC")
    List<AppSubmissionEditLog> selectEdits(@Param("tenantId") Long tenantId, @Param("id") Long id);
}
