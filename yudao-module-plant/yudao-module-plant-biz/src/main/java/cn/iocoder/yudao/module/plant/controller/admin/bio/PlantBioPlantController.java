package cn.iocoder.yudao.module.plant.controller.admin.bio;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsPageReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioPlantsDO;
import cn.iocoder.yudao.module.bio.service.species.BioPlantsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 植物监测模块使用的植物搜索接口
 *
 * 作用：为植物监测中的“选择已有物种”提供简化搜索能力，
 * 从 Bio 模块的植物名录（bio_plants）中按名称/拉丁名模糊查询，
 * 并返回精简字段列表。
 */
@Tag(name = "管理后台 - 植物监测 - 植物名录搜索")
@RestController
@RequestMapping("/plant/bio/plant")
@Validated
public class PlantBioPlantController {

    @Resource
    private BioPlantsService bioPlantsService;

    @GetMapping("/list-by-name")
    @Operation(summary = "根据名称模糊查询植物（监测使用）")
    @PreAuthorize("@ss.hasPermission('bio:plants:query')")
    public CommonResult<List<PlantSimpleRespVO>> listByName(@RequestParam("name") String name) {
        // 构造分页查询条件：根据输入智能匹配中文名或拉丁名，默认只查显示中的植物
        BioPlantsPageReqVO req = new BioPlantsPageReqVO();
        req.setPageNo(1);
        req.setPageSize(20);
        if (name != null && !name.trim().isEmpty()) {
            String keyword = name.trim();
            // 如果包含英文字母，则按拉丁名搜索；否则按中文名搜索，避免 AND 条件导致查不到
            if (keyword.matches(".*[a-zA-Z].*")) {
                req.setSpeciesNameLatin(keyword);
            } else {
                req.setChineseName(keyword);
            }
        }
        req.setDisplayed(true);

        PageResult<BioPlantsDO> pageResult = bioPlantsService.getPlantsPage(req);

        List<PlantSimpleRespVO> list = pageResult.getList().stream().map(plant -> {
            PlantSimpleRespVO vo = new PlantSimpleRespVO();
            vo.setId(plant.getPlantId());
            vo.setChineseName(plant.getChineseName());
            vo.setLatinName(plant.getSpeciesNameLatin());
            vo.setFamily(plant.getFamilyName());
            vo.setGenus(plant.getGenusName());
            return vo;
        }).collect(Collectors.toList());

        return success(list);
    }

    /**
     * 植物简要信息 VO：仅提供监测模块下拉选择所需字段。
     */
    public static class PlantSimpleRespVO {
        /** 植物ID（对应 bio_plants.plant_id） */
        private Integer id;
        /** 中文名 */
        private String chineseName;
        /** 拉丁名 */
        private String latinName;
        /** 科名（可选） */
        private String family;
        /** 属名（可选） */
        private String genus;

        public Integer getId() {
            return id;
        }

        public void setId(Integer id) {
            this.id = id;
        }

        public String getChineseName() {
            return chineseName;
        }

        public void setChineseName(String chineseName) {
            this.chineseName = chineseName;
        }

        public String getLatinName() {
            return latinName;
        }

        public void setLatinName(String latinName) {
            this.latinName = latinName;
        }

        public String getFamily() {
            return family;
        }

        public void setFamily(String family) {
            this.family = family;
        }

        public String getGenus() {
            return genus;
        }

        public void setGenus(String genus) {
            this.genus = genus;
        }
    }
}
