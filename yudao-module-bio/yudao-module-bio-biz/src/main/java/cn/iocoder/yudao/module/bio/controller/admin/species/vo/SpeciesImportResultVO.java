package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 物种导入结果 VO
 */
@Schema(description = "管理后台 - 物种导入结果")
@Data
public class SpeciesImportResultVO {

    @Schema(description = "导入成功数量")
    private Integer successCount = 0;

    @Schema(description = "跳过数量（重复记录）")
    private Integer skipCount = 0;

    @Schema(description = "失败数量")
    private Integer failCount = 0;

    @Schema(description = "失败详情列表")
    private List<FailedRecord> failedRecords = new ArrayList<>();

    @Schema(description = "是否全部成功")
    public Boolean isAllSuccess() {
        return failCount == 0;
    }

    @Schema(description = "总处理数量")
    public Integer getTotalCount() {
        return successCount + skipCount + failCount;
    }

    /**
     * 失败记录详情
     */
    @Data
    public static class FailedRecord {
        @Schema(description = "物种名称（中文名）")
        private String speciesName;

        @Schema(description = "物种拉丁名")
        private String latinName;

        @Schema(description = "失败原因")
        private String reason;

        public FailedRecord() {
        }

        public FailedRecord(String speciesName, String latinName, String reason) {
            this.speciesName = speciesName;
            this.latinName = latinName;
            this.reason = reason;
        }
    }

    /**
     * 添加失败记录
     */
    public void addFailedRecord(String speciesName, String latinName, String reason) {
        this.failedRecords.add(new FailedRecord(speciesName, latinName, reason));
        this.failCount++;
    }

    /**
     * 增加成功计数
     */
    public void incrementSuccess() {
        this.successCount++;
    }

    /**
     * 增加跳过计数
     */
    public void incrementSkip() {
        this.skipCount++;
    }
}
