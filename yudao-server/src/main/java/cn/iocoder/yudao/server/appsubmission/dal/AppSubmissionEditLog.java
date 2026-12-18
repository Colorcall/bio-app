package cn.iocoder.yudao.server.appsubmission.dal;

import com.fasterxml.jackson.annotation.JsonIgnore;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class AppSubmissionEditLog {
    private String editorName;
    private String reason;
    private LocalDateTime createdAt;
    @JsonIgnore private String changesJson;

    public List<?> getChanges() {
        return JsonUtils.parseObject(changesJson, List.class);
    }
}
