package cn.iocoder.yudao.module.bio.service.search;

import cn.iocoder.yudao.module.bio.controller.admin.search.vo.SearchItemVO;
import cn.iocoder.yudao.module.bio.controller.admin.search.vo.UnifiedSearchResultVO;
import cn.iocoder.yudao.module.bio.dal.mysql.species.BioAnimalsMapper;
import cn.iocoder.yudao.module.bio.dal.mysql.species.BioFungiMapper;
import cn.iocoder.yudao.module.bio.dal.mysql.species.BioPlantsMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 统一搜索服务
 * 使用MySQL FULLTEXT索引实现跨物种搜索
 */
@Service
@Slf4j
public class UnifiedSearchService {

    @Resource
    private BioAnimalsMapper animalsMapper;
    @Resource
    private BioPlantsMapper plantsMapper;
    @Resource
    private BioFungiMapper fungiMapper;

    /**
     * 统一搜索
     * @param keyword 搜索关键词
     * @param pageSize 每类物种返回数量
     * @return 搜索结果
     */
    public UnifiedSearchResultVO search(String keyword, Integer pageSize) {
        log.info("统一搜索开始, keyword: {}, pageSize: {}", keyword, pageSize);
        
        UnifiedSearchResultVO result = new UnifiedSearchResultVO();
        
        if (keyword == null || keyword.trim().isEmpty()) {
            return result;
        }
        
        int limit = pageSize != null ? pageSize : 10;
        String searchKeyword = keyword.trim();

        // 并行搜索三类物种
        CompletableFuture<Void> animalsFuture = CompletableFuture.runAsync(() -> {
            try {
                List<SearchItemVO> animals = animalsMapper.fullTextSearch(searchKeyword, limit)
                        .stream()
                        .map(a -> new SearchItemVO(
                                "animal",
                                a.getAnimalId(),
                                a.getChineseName(),
                                a.getSpeciesNameLatin(),
                                a.getAlias(),
                                a.getAppearanceImageUrl()
                        ))
                        .collect(Collectors.toList());
                result.setAnimals(animals);
                result.setAnimalsTotal((long) animals.size());
                log.info("动物搜索完成, 找到 {} 条结果", animals.size());
            } catch (Exception e) {
                log.error("动物搜索失败", e);
            }
        });

        CompletableFuture<Void> plantsFuture = CompletableFuture.runAsync(() -> {
            try {
                List<SearchItemVO> plants = plantsMapper.fullTextSearch(searchKeyword, limit)
                        .stream()
                        .map(p -> new SearchItemVO(
                                "plant",
                                p.getPlantId().longValue(),
                                p.getChineseName(),
                                p.getSpeciesNameLatin(),
                                p.getAlias(),
                                p.getCommunityImageUrl()
                        ))
                        .collect(Collectors.toList());
                result.setPlants(plants);
                result.setPlantsTotal((long) plants.size());
                log.info("植物搜索完成, 找到 {} 条结果", plants.size());
            } catch (Exception e) {
                log.error("植物搜索失败", e);
            }
        });

        CompletableFuture<Void> fungiFuture = CompletableFuture.runAsync(() -> {
            try {
                List<SearchItemVO> fungi = fungiMapper.fullTextSearch(searchKeyword, limit)
                        .stream()
                        .map(f -> new SearchItemVO(
                                "fungi",
                                f.getFungiId(),
                                f.getChineseName(),
                                f.getSpeciesNameLatin(),
                                f.getAlias(),
                                f.getFungiImageUrl()
                        ))
                        .collect(Collectors.toList());
                result.setFungi(fungi);
                result.setFungiTotal((long) fungi.size());
                log.info("真菌搜索完成, 找到 {} 条结果", fungi.size());
            } catch (Exception e) {
                log.error("真菌搜索失败", e);
            }
        });

        // 等待所有搜索完成
        CompletableFuture.allOf(animalsFuture, plantsFuture, fungiFuture).join();
        
        result.calculateTotal();
        log.info("统一搜索完成, 总共找到 {} 条结果", result.getTotal());
        
        return result;
    }

    /**
     * 快速搜索（用于搜索建议）
     * @param keyword 搜索关键词
     * @return 搜索结果，每类最多5条
     */
    public UnifiedSearchResultVO quickSearch(String keyword) {
        return search(keyword, 5);
    }
}
