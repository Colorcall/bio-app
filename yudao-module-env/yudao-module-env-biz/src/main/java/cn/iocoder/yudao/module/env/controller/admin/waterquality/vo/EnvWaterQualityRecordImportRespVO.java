package cn.iocoder.yudao.module.env.controller.admin.waterquality.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class EnvWaterQualityRecordImportRespVO {
    private Integer createCount;
    private Integer updateCount;
    private Map<Integer, String> failureRows; // 行号 -> 错误信息
    private List<Long> createIds;
    private List<Long> updateIds;
    private List<String> autoCreatedStations; // 自动创建的站点名称列表
}
