package cn.iocoder.yudao.module.bio.service.index;

import java.util.List;
import java.util.Map;

/**
 * 生物多样性指数 Service 接口
 *
 * 提供生物多样性指数计算能力，包括：
 * - 香农 - 威纳指数 (Shannon-Wiener Index)
 * - 辛普森指数 (Simpson Index)
 * - Pielou 均匀度指数 (Pielou Evenness)
 * - Margalef 丰富度指数 (Margalef Richness)
 */
public interface BioIndexService {

    /**
     * 计算香农 - 威纳指数
     * <p>
     * 公式：H' = -Σ(pi * ln(pi))
     * 其中 pi = ni / N (ni 为第 i 个物种的个体数，N 为总个体数)
     * <p>
     * 解释：
     * - H' < 1: 多样性低
     * - 1 ≤ H' < 3: 多样性中等
     * - H' ≥ 3: 多样性高
     *
     * @param speciesAbundances 物种丰度列表（每个物种的个体数量）
     * @return 香农 - 威纳指数
     */
    double calculateShannonIndex(List<Integer> speciesAbundances);

    /**
     * 计算辛普森指数
     * <p>
     * 公式：D = 1 - Σ(pi²)
     * 其中 pi = ni / N
     * <p>
     * 解释：
     * - D 越接近 1，多样性越高
     * - D 越接近 0，多样性越低
     *
     * @param speciesAbundances 物种丰度列表
     * @return 辛普森指数
     */
    double calculateSimpsonIndex(List<Integer> speciesAbundances);

    /**
     * 计算 Pielou 均匀度指数
     * <p>
     * 公式：J = H' / ln(S)
     * 其中 H' 为香农指数，S 为物种总数
     * <p>
     * 解释：
     * - J 越接近 1，均匀度越高
     * - J 越接近 0，均匀度越低
     *
     * @param speciesAbundances 物种丰度列表
     * @return Pielou 均匀度指数
     */
    double calculatePielouEvenness(List<Integer> speciesAbundances);

    /**
     * 计算 Margalef 丰富度指数
     * <p>
     * 公式：R = (S - 1) / ln(N)
     * 其中 S 为物种数，N 为总个体数
     *
     * @param speciesAbundances 物种丰度列表
     * @return Margalef 丰富度指数
     */
    double calculateMargalefRichness(List<Integer> speciesAbundances);

    /**
     * 计算综合多样性指数
     * <p>
     * 返回所有指数的综合结果
     *
     * @param speciesAbundances 物种丰度列表
     * @return 多样性指数结果 Map
     */
    Map<String, Double> calculateAllIndices(List<Integer> speciesAbundances);

    /**
     * 评估多样性等级
     *
     * @param shannonIndex 香农指数
     * @return 多样性等级描述
     */
    String evaluateDiversityLevel(double shannonIndex);

}
