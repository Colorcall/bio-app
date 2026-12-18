package cn.iocoder.yudao.server.appsubmission.controller.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
public class AppDataSubmissionRespVO {
    private Long id;
    private String submissionNo;
    private String moduleType;
    private String bizTitle;
    private String bizSummary;
    private Map<String, Object> payload;
    private String payloadVersion;
    private Integer status;
    private Long submitterId;
    private String submitterName;
    private LocalDateTime submitTime;
    private Long reviewerId;
    private String reviewerName;
    private LocalDateTime reviewTime;
    private String reviewComment;
    private Long bizId;
    private LocalDateTime createTime;
}
