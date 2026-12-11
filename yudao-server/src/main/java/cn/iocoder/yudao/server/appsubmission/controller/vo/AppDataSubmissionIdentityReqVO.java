package cn.iocoder.yudao.server.appsubmission.controller.vo;

import lombok.Data;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import javax.validation.constraints.Pattern;
import java.time.LocalDateTime;

@Data
public class AppDataSubmissionIdentityReqVO {
    @NotNull private Long id;
    @NotBlank @Size(max = 64) private String recordCode;
    @NotNull private LocalDateTime surveyDate;
    @Size(max = 100) private String noteTaker;
    @Size(max = 200) private String surveyLocation;
    @Size(max = 100) private String sampleLinenumber;
    @NotBlank @Size(max = 500) private String reason;
    @NotBlank @Pattern(regexp = "[a-f0-9]{64}") private String payloadVersion;
}
