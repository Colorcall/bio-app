package cn.iocoder.yudao.module.system.controller.admin.bioai.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * Bio-AI 部门数据权限响应 VO
 * 供 Python bio-ai-service 调用，用于 Text2SQL 行级权限注入
 *
 * @author bio-ai
 */
@Schema(description = "管理后台 - Bio-AI 部门数据权限响应 VO")
@Data
public class BioAiDeptPermissionRespVO {

    @Schema(description = "租户 ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Long tenantId;

    @Schema(description = "用户 ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "100")
    private Long userId;

    @Schema(description = "用户所属部门 ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    private Long deptId;

    @Schema(description = "用户可访问的部门 ID 列表（含子部门）", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> deptIds;

    @Schema(description = "是否为管理员（可查看全部数据）", requiredMode = Schema.RequiredMode.REQUIRED, example = "false")
    private Boolean isAdmin;

}
