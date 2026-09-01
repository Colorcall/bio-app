package cn.iocoder.yudao.module.portal.biz.controller.admin.species.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * Portal 物种分页请求 VO
 */
@Schema(description = "Portal - 物种分页请求 VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PortalSpeciesPageReqVO extends PageParam {

    @Schema(description = "物种类型: animal-动物, plant-植物, fungi-真菌")
    private String type;

    @Schema(description = "分类: birds, mammals, plants, insects, amphibians, fungi")
    private String category;

    @Schema(description = "搜索关键词（中文名或学名）")
    private String keyword;

    @Schema(description = "是否仅显示保护物种")
    private Boolean protectedOnly;

    @Schema(description = "保护等级")
    private String protectionLevel;

    /**
     * 计算分页起始位置（OFFSET）
     */
    public Integer getStart() {
        return (getPageNo() - 1) * getPageSize();
    }
}
