package cn.iocoder.yudao.module.animal.controller.admin.mammalmonitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Schema(description = "管理后台 - 兽类监测导入 Response VO")
@Data
@Builder
public class MammalMonitorImportRespVO {

    @Schema(description = "创建成功的记录编号数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> createRecordCodes;

    @Schema(description = "更新/复用成功的记录编号数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> updateRecordCodes;

    @Schema(description = "导入失败的记录集合，key 为记录编号或行号，value 为失败原因", requiredMode = Schema.RequiredMode.REQUIRED)
    private Map<String, String> failureRecordCodes;
}
