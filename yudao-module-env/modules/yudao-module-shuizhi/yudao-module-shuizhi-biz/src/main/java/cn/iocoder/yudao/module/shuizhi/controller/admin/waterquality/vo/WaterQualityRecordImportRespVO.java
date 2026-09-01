package cn.iocoder.yudao.module.shuizhi.controller.admin.waterquality.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 水质监测记录导入响应 VO
 */
@Schema(description = "水质监测记录导入响应 VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WaterQualityRecordImportRespVO {

    @Schema(description = "创建成功的记录数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "5")
    private Integer createCount;

    @Schema(description = "更新成功的记录数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "3")
    private Integer updateCount;

    @Schema(description = "导入失败的记录", requiredMode = Schema.RequiredMode.REQUIRED)
    private Map<Integer, String> failureRows;

    @Schema(description = "创建成功的记录ID列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> createIds;

    @Schema(description = "更新成功的记录ID列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> updateIds;
}
