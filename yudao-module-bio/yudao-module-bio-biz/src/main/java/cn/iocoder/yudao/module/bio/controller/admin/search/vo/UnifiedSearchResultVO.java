package cn.iocoder.yudao.module.bio.controller.admin.search.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Schema(description = "管理后台 - 统一搜索结果")
@Data
public class UnifiedSearchResultVO {

    @Schema(description = "动物搜索结果")
    private List<SearchItemVO> animals = new ArrayList<>();

    @Schema(description = "植物搜索结果")
    private List<SearchItemVO> plants = new ArrayList<>();

    @Schema(description = "真菌搜索结果")
    private List<SearchItemVO> fungi = new ArrayList<>();

    @Schema(description = "动物总数")
    private Long animalsTotal = 0L;

    @Schema(description = "植物总数")
    private Long plantsTotal = 0L;

    @Schema(description = "真菌总数")
    private Long fungiTotal = 0L;

    @Schema(description = "搜索结果总数")
    private Long total = 0L;

    public void calculateTotal() {
        this.total = this.animalsTotal + this.plantsTotal + this.fungiTotal;
    }
}
