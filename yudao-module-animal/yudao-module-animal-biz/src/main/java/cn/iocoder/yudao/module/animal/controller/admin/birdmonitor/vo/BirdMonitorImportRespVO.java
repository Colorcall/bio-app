package cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;
import java.util.Map;

@Schema(description = "管理后台 - 鸟类监测导入 Response VO")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BirdMonitorImportRespVO {

    @Schema(description = "创建成功的观测事件键数组，例如 日期_地点_观测者", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> createEventKeys;

    @Schema(description = "复用/更新成功的观测事件键数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> updateEventKeys;

    @Schema(description = "导入失败的记录集合，key 为事件键或行号，value 为失败原因", requiredMode = Schema.RequiredMode.REQUIRED)
    private Map<String, String> failureEventKeys;
}
