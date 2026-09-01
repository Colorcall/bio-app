package cn.iocoder.yudao.module.bio.service.index.impl;

import cn.iocoder.yudao.module.bio.service.index.BioIndexService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 生物多样性指数 Service 实现类
 *
 * 提供生物多样性指数计算能力
 */
@Service
@Slf4j
public class BioIndexServiceImpl implements BioIndexService {

    @Override
    public double calculateShannonIndex(List<Integer> speciesAbundances) {
        if (speciesAbundances == null || speciesAbundances.isEmpty()) {
            return 0.0;
        }

        // 计算总个体数
        int totalN = speciesAbundances.stream()
                .mapToInt(Integer::intValue)
                .sum();

        if (totalN == 0) {
            return 0.0;
        }

        // 计算香农 - 威纳指数：H' = -Σ(pi * ln(pi))
        double shannonIndex = 0.0;
        for (int abundance : speciesAbundances) {
            if (abundance > 0) {
                double pi = (double) abundance / totalN;
                shannonIndex -= pi * Math.log(pi);
            }
        }

        log.debug("[BioIndexService] Calculated Shannon Index: {} for {} species with total abundance {}",
                shannonIndex, speciesAbundances.size(), totalN);

        return Math.round(shannonIndex * 1000.0) / 1000.0; // 保留 3 位小数
    }

    @Override
    public double calculateSimpsonIndex(List<Integer> speciesAbundances) {
        if (speciesAbundances == null || speciesAbundances.isEmpty()) {
            return 0.0;
        }

        // 计算总个体数
        int totalN = speciesAbundances.stream()
                .mapToInt(Integer::intValue)
                .sum();

        if (totalN == 0) {
            return 0.0;
        }

        // 计算辛普森指数：D = 1 - Σ(pi²)
        double sumPiSquared = 0.0;
        for (int abundance : speciesAbundances) {
            double pi = (double) abundance / totalN;
            sumPiSquared += pi * pi;
        }

        double simpsonIndex = 1.0 - sumPiSquared;

        log.debug("[BioIndexService] Calculated Simpson Index: {} for {} species",
                simpsonIndex, speciesAbundances.size());

        return Math.round(simpsonIndex * 1000.0) / 1000.0; // 保留 3 位小数
    }

    @Override
    public double calculatePielouEvenness(List<Integer> speciesAbundances) {
        if (speciesAbundances == null || speciesAbundances.isEmpty()) {
            return 0.0;
        }

        int speciesCount = speciesAbundances.size();
        if (speciesCount <= 1) {
            return 1.0; // 只有一个物种时，均匀度为 1
        }

        double shannonIndex = calculateShannonIndex(speciesAbundances);

        // Pielou 均匀度：J = H' / ln(S)
        double pielouEvenness = shannonIndex / Math.log(speciesCount);

        log.debug("[BioIndexService] Calculated Pielou Evenness: {} for {} species",
                pielouEvenness, speciesCount);

        return Math.round(pielouEvenness * 1000.0) / 1000.0;
    }

    @Override
    public double calculateMargalefRichness(List<Integer> speciesAbundances) {
        if (speciesAbundances == null || speciesAbundances.isEmpty()) {
            return 0.0;
        }

        int speciesCount = speciesAbundances.size();
        int totalN = speciesAbundances.stream()
                .mapToInt(Integer::intValue)
                .sum();

        if (totalN <= 1) {
            return 0.0;
        }

        // Margalef 丰富度：R = (S - 1) / ln(N)
        double margalefRichness = (speciesCount - 1) / Math.log(totalN);

        log.debug("[BioIndexService] Calculated Margalef Richness: {} for {} species with total abundance {}",
                margalefRichness, speciesCount, totalN);

        return Math.round(margalefRichness * 1000.0) / 1000.0;
    }

    @Override
    public Map<String, Double> calculateAllIndices(List<Integer> speciesAbundances) {
        Map<String, Double> indices = new HashMap<>();

        double shannonIndex = calculateShannonIndex(speciesAbundances);
        indices.put("shannonIndex", shannonIndex);

        indices.put("simpsonIndex", calculateSimpsonIndex(speciesAbundances));
        indices.put("pielouEvenness", calculatePielouEvenness(speciesAbundances));
        indices.put("margalefRichness", calculateMargalefRichness(speciesAbundances));

        log.info("[BioIndexService] Calculated all diversity indices for {} species",
                speciesAbundances != null ? speciesAbundances.size() : 0);

        return indices;
    }

    @Override
    public String evaluateDiversityLevel(double shannonIndex) {
        if (shannonIndex < 1.0) {
            return "低多样性 - 生态系统可能受到干扰或处于演替早期";
        } else if (shannonIndex < 2.0) {
            return "中低多样性 - 生态系统结构相对简单";
        } else if (shannonIndex < 3.0) {
            return "中等多样性 - 生态系统结构较为复杂";
        } else if (shannonIndex < 4.0) {
            return "中高多样性 - 生态系统结构复杂，稳定性较好";
        } else {
            return "高多样性 - 生态系统结构非常复杂，稳定性高";
        }
    }

}
