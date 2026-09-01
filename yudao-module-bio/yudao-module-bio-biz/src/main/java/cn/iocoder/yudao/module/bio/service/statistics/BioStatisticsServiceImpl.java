package cn.iocoder.yudao.module.bio.service.statistics;

import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioProtectionLevelRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioRecentSpeciesRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioMediaStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioAnimalsDO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioFungiDO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioPlantsDO;
import cn.iocoder.yudao.module.bio.dal.mysql.species.BioAnimalsMapper;
import cn.iocoder.yudao.module.bio.dal.mysql.species.BioFungiMapper;
import cn.iocoder.yudao.module.bio.dal.mysql.species.BioPlantsMapper;
import cn.iocoder.yudao.module.bio.service.ai.BioAiService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.beans.factory.annotation.Autowired;

import javax.annotation.Resource;
import static cn.iocoder.yudao.module.bio.framework.cache.BioCacheConfiguration.CACHE_DASHBOARD;
import static cn.iocoder.yudao.module.bio.framework.cache.BioCacheConfiguration.CACHE_STATISTICS;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 生物多样性统计 Service 实现类
 *
 * 注意：跨模块数据聚合通过 HTTP 调用其他模块的 REST API 实现，
 * 避免循环依赖问题（plant-biz, animal-biz, env-biz, webgis-biz 之间存在循环依赖）
 */
@Service
@Validated
@Slf4j
public class BioStatisticsServiceImpl implements BioStatisticsService {

    @Resource
    private BioPlantsMapper bioPlantsMapper;

    @Resource
    private BioAnimalsMapper bioAnimalsMapper;

    @Resource
    private BioFungiMapper bioFungiMapper;

    @Autowired(required = false)
    private BioAiService bioAiService;

    @Override
    public BioStatisticsOverviewRespVO getOverview() {
        // 统计各类物种数量
        Long plantCount = bioPlantsMapper.selectCount(new LambdaQueryWrapper<>());
        Long animalCount = bioAnimalsMapper.selectCount(new LambdaQueryWrapper<>());
        Long fungiCount = bioFungiMapper.selectCount(new LambdaQueryWrapper<>());

        return BioStatisticsOverviewRespVO.builder()
                .plantCount(plantCount)
                .animalCount(animalCount)
                .fungiCount(fungiCount)
                .totalSpecies(plantCount + animalCount + fungiCount)
                .build();
    }

    @Override
    public BioMediaStatisticsOverviewRespVO getMediaOverview() {
        // 图片统计：基于各物种表中的图片 URL 字段；视频统计：基于动物表中的 videoUrls（逗号分隔）
        // 注意：使用 MyBatis-Plus 查询以复用租户插件的自动过滤。
        // 简化查询：直接查全部记录，避免 LambdaQueryWrapper.select() 列选择问题

        List<BioPlantsDO> plants = bioPlantsMapper.selectList(new LambdaQueryWrapper<>());
        long plantPicCount = plants.stream().mapToLong(p ->
                countIfNotBlank(p.getCommunityImageUrl())
                        + countIfNotBlank(p.getLeafImageUrl())
                        + countIfNotBlank(p.getRootImageUrl())
                        + countIfNotBlank(p.getStemImageUrl())
                        + countIfNotBlank(p.getFlowerImageUrl())
                        + countIfNotBlank(p.getFruitImageUrl())
                        + countIfNotBlank(p.getWholeImageUrl())
        ).sum();

        List<BioFungiDO> fungi = bioFungiMapper.selectList(new LambdaQueryWrapper<>());
        long fungiPicCount = fungi.stream().mapToLong(f -> countCommaSeparatedUrls(f.getFungiImageUrl())).sum();

        List<BioAnimalsDO> animals = bioAnimalsMapper.selectList(new LambdaQueryWrapper<>());
        long animalPicCount = animals.stream().mapToLong(a ->
                countIfNotBlank(a.getAppearanceImageUrl())
                        + countIfNotBlank(a.getHeadImageUrl())
                        + countIfNotBlank(a.getBodyImageUrl())
                        + countIfNotBlank(a.getHabitatImageUrl())
                        + countIfNotBlank(a.getLimpsImageUrl())
                        + countIfNotBlank(a.getTailImageUrl())
        ).sum();
        long animalVideoCount = animals.stream().mapToLong(a -> countCommaSeparatedUrls(a.getVideoUrls())).sum();

        return BioMediaStatisticsOverviewRespVO.builder()
                .plantPicCount(plantPicCount)
                .fungiPicCount(fungiPicCount)
                .animalPicCount(animalPicCount)
                .animalVideoCount(animalVideoCount)
                .build();
    }

    @Override
    public BioProtectionLevelRespVO getProtectionLevels(String speciesType) {
        List<BioProtectionLevelRespVO.ProtectionLevelItem> allLevels = new ArrayList<>();

        // 根据类型统计保护级别
        if (speciesType == null || "plant".equals(speciesType)) {
            allLevels.addAll(getPlantProtectionLevels());
        }
        if (speciesType == null || "animal".equals(speciesType)) {
            allLevels.addAll(getAnimalProtectionLevels());
        }
        if (speciesType == null || "fungi".equals(speciesType)) {
            allLevels.addAll(getFungiProtectionLevels());
        }

        // 如果查询全部类型，按保护级别聚合
        if (speciesType == null) {
            Map<String, Long> aggregated = allLevels.stream()
                    .collect(Collectors.groupingBy(
                            BioProtectionLevelRespVO.ProtectionLevelItem::getLevel,
                            Collectors.summingLong(BioProtectionLevelRespVO.ProtectionLevelItem::getCount)
                    ));
            allLevels = aggregated.entrySet().stream()
                    .map(e -> BioProtectionLevelRespVO.ProtectionLevelItem.builder()
                            .level(e.getKey())
                            .count(e.getValue())
                            .speciesType("all")
                            .build())
                    .sorted((a, b) -> Long.compare(b.getCount(), a.getCount()))
                    .collect(Collectors.toList());
        }

        return BioProtectionLevelRespVO.builder()
                .levels(allLevels)
                .build();
    }

    @Override
    public List<BioRecentSpeciesRespVO> getRecentSpecies(Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 6;
        }

        List<BioRecentSpeciesRespVO> result = new ArrayList<>();

        // 获取最近的植物
        List<BioPlantsDO> recentPlants = bioPlantsMapper.selectList(
                new LambdaQueryWrapper<BioPlantsDO>()
                        .orderByDesc(BioPlantsDO::getCreateTime)
                        .last("LIMIT " + limit)
        );
        for (BioPlantsDO plant : recentPlants) {
            result.add(BioRecentSpeciesRespVO.builder()
                    .id(plant.getPlantId().longValue())
                    .chineseName(plant.getChineseName())
                    .latinName(plant.getSpeciesNameLatin())
                    .speciesType("plant")
                    .protectionLevel(plant.getProtectionLevel())
                    .imageUrl(plant.getCommunityImageUrl())
                    .createTime(plant.getCreateTime())
                    .build());
        }

        // 获取最近的动物
        List<BioAnimalsDO> recentAnimals = bioAnimalsMapper.selectList(
                new LambdaQueryWrapper<BioAnimalsDO>()
                        .orderByDesc(BioAnimalsDO::getCreateTime)
                        .last("LIMIT " + limit)
        );
        for (BioAnimalsDO animal : recentAnimals) {
            result.add(BioRecentSpeciesRespVO.builder()
                    .id(animal.getAnimalId())
                    .chineseName(animal.getChineseName())
                    .latinName(animal.getSpeciesNameLatin())
                    .speciesType("animal")
                    .protectionLevel(animal.getProtectionLevel())
                    .imageUrl(animal.getAppearanceImageUrl())
                    .createTime(animal.getCreateTime())
                    .build());
        }

        // 获取最近的真菌
        List<BioFungiDO> recentFungi = bioFungiMapper.selectList(
                new LambdaQueryWrapper<BioFungiDO>()
                        .orderByDesc(BioFungiDO::getCreateTime)
                        .last("LIMIT " + limit)
        );
        for (BioFungiDO fungi : recentFungi) {
            result.add(BioRecentSpeciesRespVO.builder()
                    .id(fungi.getFungiId())
                    .chineseName(fungi.getChineseName())
                    .latinName(fungi.getSpeciesNameLatin())
                    .speciesType("fungi")
                    .protectionLevel(fungi.getProtectionLevel())
                    .imageUrl(fungi.getFungiImageUrl())
                    .createTime(fungi.getCreateTime())
                    .build());
        }

        // 按创建时间降序排序，取前limit条
        return result.stream()
                .sorted((a, b) -> b.getCreateTime().compareTo(a.getCreateTime()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    private List<BioProtectionLevelRespVO.ProtectionLevelItem> getPlantProtectionLevels() {
        return getProtectionLevelStats(bioPlantsMapper.selectList(new LambdaQueryWrapper<>()), "plant");
    }

    private List<BioProtectionLevelRespVO.ProtectionLevelItem> getAnimalProtectionLevels() {
        return getProtectionLevelStats(bioAnimalsMapper.selectList(new LambdaQueryWrapper<>()), "animal");
    }

    private List<BioProtectionLevelRespVO.ProtectionLevelItem> getFungiProtectionLevels() {
        return getProtectionLevelStats(bioFungiMapper.selectList(new LambdaQueryWrapper<>()), "fungi");
    }

    private <T> List<BioProtectionLevelRespVO.ProtectionLevelItem> getProtectionLevelStats(
            List<T> entities, String speciesType) {
        Map<String, Long> levelCounts = new HashMap<>();

        for (T entity : entities) {
            String level = getProtectionLevel(entity);
            if (level == null || level.isEmpty()) {
                // 没有保护级别的统计为普通物种
                levelCounts.merge("6", 1L, Long::sum);
            } else {
                // 处理逗号分隔的多个保护级别，如"1,5,6"拆分成1、5、6分别统计
                String[] levels = level.split("[,，]");
                for (String singleLevel : levels) {
                    String trimmedLevel = singleLevel.trim();
                    if (!trimmedLevel.isEmpty()) {
                        levelCounts.merge(trimmedLevel, 1L, Long::sum);
                    }
                }
            }
        }

        return levelCounts.entrySet().stream()
                .map(e -> BioProtectionLevelRespVO.ProtectionLevelItem.builder()
                        .level(e.getKey())
                        .count(e.getValue())
                        .speciesType(speciesType)
                        .build())
                .sorted((a, b) -> Long.compare(b.getCount(), a.getCount()))
                .collect(Collectors.toList());
    }

    private <T> String getProtectionLevel(T entity) {
        if (entity instanceof BioPlantsDO) {
            return ((BioPlantsDO) entity).getProtectionLevel();
        } else if (entity instanceof BioAnimalsDO) {
            return ((BioAnimalsDO) entity).getProtectionLevel();
        } else if (entity instanceof BioFungiDO) {
            return ((BioFungiDO) entity).getProtectionLevel();
        }
        return null;
    }

    private static long countIfNotBlank(String value) {
        return (value != null && !value.trim().isEmpty()) ? 1L : 0L;
    }

    private static long countCommaSeparatedUrls(String value) {
        if (value == null) {
            return 0L;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return 0L;
        }
        return Arrays.stream(trimmed.split("[,，]"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .count();
    }

    @Override
    @Cacheable(value = CACHE_DASHBOARD, key = "'dashboard:overview'", unless = "#result == null")
    public BioStatisticsOverviewRespVO getDashboardOverview() {
        // 获取基础物种统计
        return getOverview();
    }

}
