package cn.iocoder.yudao.module.portal.biz.controller.admin.news.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;

/**
 * 门户新闻更新 Request VO
 *
 * @author 曾祥军
 */
@Schema(description = "管理后台 - 门户新闻更新 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class PortalNewsUpdateReqVO extends PortalNewsCreateReqVO {

    @Schema(description = "新闻ID", required = true, example = "1")
    @NotNull(message = "新闻ID不能为空")
    private Long id;

}
