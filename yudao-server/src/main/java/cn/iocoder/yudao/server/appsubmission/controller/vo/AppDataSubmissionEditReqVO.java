package cn.iocoder.yudao.server.appsubmission.controller.vo;

import lombok.Data;
import javax.validation.Valid;
import javax.validation.constraints.*;
import java.util.List;

@Data
public class AppDataSubmissionEditReqVO {
    @NotNull private Long id;
    @NotBlank @Pattern(regexp = "[0-9a-f]{64}") private String editVersion;
    @Size(max = 500) private String reason;
    @Valid @NotEmpty @Size(max = 500)
    private List<@NotNull Change> changes;

    @Data
    public static class Change {
        @NotBlank @Size(max = 150) private String path;
        @Size(max = 4000) private String value;
    }
}
