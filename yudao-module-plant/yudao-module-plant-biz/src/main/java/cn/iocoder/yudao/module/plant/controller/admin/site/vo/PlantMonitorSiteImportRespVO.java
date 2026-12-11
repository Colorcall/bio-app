package cn.iocoder.yudao.module.plant.controller.admin.site.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Schema(description = "管理后台 - 植物样地导入 Response VO")
@Data
@Builder
public class PlantMonitorSiteImportRespVO {

    @Schema(description = "创建成功的样地 Key 数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> createKeys;

    @Schema(description = "更新成功的样地 Key 数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> updateKeys;

    @Schema(description = "导入失败的样地集合,key为样地Key,value为失败原因", requiredMode = Schema.RequiredMode.REQUIRED)
    private Map<String, String> failureKeys;
}
