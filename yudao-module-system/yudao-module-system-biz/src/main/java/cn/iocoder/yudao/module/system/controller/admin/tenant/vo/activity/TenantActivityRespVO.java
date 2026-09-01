package cn.iocoder.yudao.module.system.controller.admin.tenant.vo.activity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 租户活动概览 Response VO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "管理后台 - 租户活动概览 Response VO")
public class TenantActivityRespVO {

    @Schema(description = "租户ID")
    private Long tenantId;

    @Schema(description = "租户名称")
    private String tenantName;

    @Schema(description = "联系人")
    private String contactName;

    @Schema(description = "租户状态：0禁用 1启用")
    private Integer status;

    @Schema(description = "植物物种数量")
    private Long plantCount;

    @Schema(description = "动物物种数量")
    private Long animalCount;

    @Schema(description = "真菌物种数量")
    private Long fungiCount;

    @Schema(description = "图片/媒体文件数量")
    private Long mediaCount;

    @Schema(description = "植物监测样地数量")
    private Long plantSiteCount;

    @Schema(description = "植物监测记录数量")
    private Long plantMonitorCount;

    @Schema(description = "动物监测记录数量")
    private Long animalMonitorCount;

    @Schema(description = "最近7天新增物种数（植物+动物+真菌）")
    private Long recentSpeciesAdded;

    @Schema(description = "最近7天新增监测记录数")
    private Long recentMonitorAdded;

    @Schema(description = "角色数量")
    private Long roleCount;

    @Schema(description = "用户数量")
    private Long userCount;

    @Schema(description = "最近一次操作时间")
    private LocalDateTime lastActiveTime;

    @Schema(description = "最近活动记录列表（最新10条）")
    private List<ActivityItem> recentActivities;

    /**
     * 单条活动记录
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ActivityItem {

        @Schema(description = "活动类型：species_plant/species_animal/species_fungi/monitor_plant/monitor_animal/site/image")
        private String type;

        @Schema(description = "活动类型中文描述")
        private String typeLabel;

        @Schema(description = "记录名称/描述")
        private String name;

        @Schema(description = "操作时间")
        private LocalDateTime createTime;

        @Schema(description = "操作人（creator字段）")
        private String creator;
    }
}
