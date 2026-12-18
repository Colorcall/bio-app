package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import lombok.Data;

/** Counts are for all matching species, not only the currently loaded page. */
@Data
public class SpeciesCatalogFacetVO {
    private Long genusId;
    private String phylumName;
    private String className;
    private String orderName;
    private String familyName;
    private String genusName;
    private Boolean classificationIncomplete;
    private Long count;
}
