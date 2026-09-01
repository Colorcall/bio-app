package cn.iocoder.yudao.module.sw.controller.admin.hydrology.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

@Schema(description = "管理后台 - 水文监测记录导入 Response VO")
public class HydrologyRecordImportRespVO {

    @Schema(description = "创建成功的数量", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer createCount;

    @Schema(description = "更新成功的数量", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer updateCount;

    @Schema(description = "失败的行号和原因", requiredMode = Schema.RequiredMode.REQUIRED)
    private Map<Integer, String> failureRows;

    @Schema(description = "创建成功的记录ID列表")
    private List<Long> createIds;

    @Schema(description = "更新成功的记录ID列表")
    private List<Long> updateIds;

    @Schema(description = "自动创建的站点名称列表")
    private List<String> autoCreatedStations;

    public HydrologyRecordImportRespVO() {
    }

    public HydrologyRecordImportRespVO(Integer createCount, Integer updateCount, Map<Integer, String> failureRows,
                                       List<Long> createIds, List<Long> updateIds) {
        this.createCount = createCount;
        this.updateCount = updateCount;
        this.failureRows = failureRows;
        this.createIds = createIds;
        this.updateIds = updateIds;
    }

    public Integer getCreateCount() {
        return createCount;
    }

    public void setCreateCount(Integer createCount) {
        this.createCount = createCount;
    }

    public Integer getUpdateCount() {
        return updateCount;
    }

    public void setUpdateCount(Integer updateCount) {
        this.updateCount = updateCount;
    }

    public Map<Integer, String> getFailureRows() {
        return failureRows;
    }

    public void setFailureRows(Map<Integer, String> failureRows) {
        this.failureRows = failureRows;
    }

    public List<Long> getCreateIds() {
        return createIds;
    }

    public void setCreateIds(List<Long> createIds) {
        this.createIds = createIds;
    }

    public List<Long> getUpdateIds() {
        return updateIds;
    }

    public void setUpdateIds(List<Long> updateIds) {
        this.updateIds = updateIds;
    }

    public List<String> getAutoCreatedStations() {
        return autoCreatedStations;
    }

    public void setAutoCreatedStations(List<String> autoCreatedStations) {
        this.autoCreatedStations = autoCreatedStations;
    }
}
