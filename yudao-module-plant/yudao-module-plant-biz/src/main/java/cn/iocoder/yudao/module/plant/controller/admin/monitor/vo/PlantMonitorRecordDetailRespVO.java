package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 监测记录详情响应，包含主表展示字段与 speciesData（用于前端回显表单）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlantMonitorRecordDetailRespVO extends PlantMonitorRecordRespVO {

    @Schema(description = "物种数据列表；与前端提交 monitorData.speciesData 结构一致")
    private List<PlantMonitorSpeciesItemVO> speciesData;
}
