package cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Schema(description = "管理后台 - 样方物种清单导入 Response VO")
@Data
@Builder
public class PlantQuadratSpeciesImportRespVO {

    @Schema(description = "创建成功的记录 Key 数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> createKeys;

    @Schema(description = "更新/恢复成功的记录 Key 数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> updateKeys;

    @Schema(description = "导入失败的记录集合,key为记录Key,value为失败原因", requiredMode = Schema.RequiredMode.REQUIRED)
    private Map<String, String> failureKeys;
}
