package cn.iocoder.yudao.module.animal.controller.admin.Reptilemonitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Schema(description = "管理后台 - 爬行动物监测导入 Response VO")
@Data
@Builder
public class ReptileSurveyEventImportRespVO {

    @Schema(description = "创建成功的事件键数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> createEventKeys;

    @Schema(description = "复用/更新成功的事件键数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> updateEventKeys;

    @Schema(description = "导入失败的记录集合，key 为事件键或行号，value 为失败原因", requiredMode = Schema.RequiredMode.REQUIRED)
    private Map<String, String> failureEventKeys;
}
