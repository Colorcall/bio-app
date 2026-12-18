package cn.iocoder.yudao.server.appsubmission.controller.vo;

import lombok.Data;
import java.util.List;

@Data
public class AppDataSubmissionReviewCheckRespVO {
    private boolean canApprove;
    private Long conflictId;
    private String message;
    private List<FieldComparison> fields;

    @Data
    public static class FieldComparison {
        private String label;
        private String submitted;
        private String existing;
        private boolean different;
    }
}
