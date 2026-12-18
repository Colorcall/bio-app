package cn.iocoder.yudao.server.appsubmission.dal;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@TableName("app_data_submission")
@Data
@EqualsAndHashCode(callSuper = true)
public class AppDataSubmissionDO extends TenantBaseDO {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String submissionNo;
    private String clientRecordId;
    private String clientRequestHash;
    private String moduleType;
    private String bizTitle;
    private String bizSummary;
    private String payload;
    /** 0 待审核，1 已通过，2 已驳回，3 审核处理中 */
    private Integer status;
    private Long submitterId;
    private String submitterName;
    private LocalDateTime submitTime;
    private Long reviewerId;
    private String reviewerName;
    private LocalDateTime reviewTime;
    private String reviewComment;
    private Long bizId;
}
