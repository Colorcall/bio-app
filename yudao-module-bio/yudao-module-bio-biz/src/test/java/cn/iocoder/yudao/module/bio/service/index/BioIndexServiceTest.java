package cn.iocoder.yudao.module.bio.service.index;

import cn.iocoder.yudao.module.bio.service.index.impl.BioIndexServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link BioIndexService} 纯单元测试类
 * 不依赖 Spring 容器
 */
public class BioIndexServiceTest {

    private BioIndexService bioIndexService;

    @BeforeEach
    public void setUp() {
        bioIndexService = new BioIndexServiceImpl();
    }

    @Test
    public void testCalculateShannonIndex_normal() {
        // 准备
        List<Integer> testAbundances = Arrays.asList(10, 20, 30, 40, 50);

        // 调用
        double result = bioIndexService.calculateShannonIndex(testAbundances);

        // 验证：香农指数应该在合理范围内（对于 5 个物种，约 1.5-1.7）
        assertTrue(result > 0, "香农指数应该大于 0");
        assertTrue(result < 3, "香农指数应该小于 3（5 个物种的最大值约 1.61）");
        System.out.println("香农指数：" + result);
    }

    @Test
    public void testCalculateShannonIndex_empty() {
        // 调用
        double result = bioIndexService.calculateShannonIndex(Arrays.asList());

        // 验证
        assertEquals(0.0, result, "空列表应该返回 0");
    }

    @Test
    public void testCalculateShannonIndex_null() {
        // 调用
        double result = bioIndexService.calculateShannonIndex(null);

        // 验证
        assertEquals(0.0, result, "null 应该返回 0");
    }

    @Test
    public void testCalculateShannonIndex_singleSpecies() {
        // 调用
        double result = bioIndexService.calculateShannonIndex(Arrays.asList(100));

        // 验证：单一物种，多样性为 0
        assertEquals(0.0, result, "单一物种的香农指数应该为 0");
    }

    @Test
    public void testCalculateSimpsonIndex_normal() {
        // 准备
        List<Integer> testAbundances = Arrays.asList(10, 20, 30, 40, 50);

        // 调用
        double result = bioIndexService.calculateSimpsonIndex(testAbundances);

        // 验证：辛普森指数应该在 0-1 之间
        assertTrue(result >= 0 && result <= 1, "辛普森指数应该在 0-1 之间");
        assertTrue(result > 0.5, "均匀分布的辛普森指数应该大于 0.5");
        System.out.println("辛普森指数：" + result);
    }

    @Test
    public void testCalculateSimpsonIndex_empty() {
        // 调用
        double result = bioIndexService.calculateSimpsonIndex(Arrays.asList());

        // 验证
        assertEquals(0.0, result, "空列表应该返回 0");
    }

    @Test
    public void testCalculatePielouEvenness_normal() {
        // 准备
        List<Integer> testAbundances = Arrays.asList(10, 20, 30, 40, 50);

        // 调用
        double result = bioIndexService.calculatePielouEvenness(testAbundances);

        // 验证：均匀度应该在 0-1 之间
        assertTrue(result >= 0 && result <= 1, "Pielou 均匀度应该在 0-1 之间");
        assertTrue(result > 0.8, "均匀分布的均匀度应该接近 1");
        System.out.println("Pielou 均匀度：" + result);
    }

    @Test
    public void testCalculatePielouEvenness_singleSpecies() {
        // 调用
        double result = bioIndexService.calculatePielouEvenness(Arrays.asList(50));

        // 验证：单一物种均匀度为 1
        assertEquals(1.0, result, "单一物种的均匀度应该为 1");
    }

    @Test
    public void testCalculateMargalefRichness_normal() {
        // 准备
        List<Integer> testAbundances = Arrays.asList(10, 20, 30, 40, 50);

        // 调用
        double result = bioIndexService.calculateMargalefRichness(testAbundances);

        // 验证：丰富度应该大于 0
        assertTrue(result > 0, "Margalef 丰富度应该大于 0");
        System.out.println("Margalef 丰富度：" + result);
    }

    @Test
    public void testCalculateMargalefRichness_empty() {
        // 调用
        double result = bioIndexService.calculateMargalefRichness(Arrays.asList());

        // 验证
        assertEquals(0.0, result, "空列表应该返回 0");
    }

    @Test
    public void testCalculateAllIndices() {
        // 准备
        List<Integer> testAbundances = Arrays.asList(10, 20, 30, 40, 50);

        // 调用
        Map<String, Double> result = bioIndexService.calculateAllIndices(testAbundances);

        // 验证
        assertNotNull(result, "结果不应该为 null");
        assertTrue(result.containsKey("shannonIndex"), "应该包含香农指数");
        assertTrue(result.containsKey("simpsonIndex"), "应该包含辛普森指数");
        assertTrue(result.containsKey("pielouEvenness"), "应该包含 Pielou 均匀度");
        assertTrue(result.containsKey("margalefRichness"), "应该包含 Margalef 丰富度");

        // 验证值的有效性
        assertTrue(result.get("shannonIndex") > 0, "香农指数应该大于 0");
        assertTrue(result.get("simpsonIndex") > 0, "辛普森指数应该大于 0");
        assertTrue(result.get("pielouEvenness") > 0, "均匀度应该大于 0");

        System.out.println("所有指数：" + result);
    }

    @Test
    public void testEvaluateDiversityLevel_low() {
        // 调用
        String result = bioIndexService.evaluateDiversityLevel(0.5);

        // 验证
        assertTrue(result.contains("低多样性"), "应该返回低多样性描述");
        System.out.println("低多样性评估：" + result);
    }

    @Test
    public void testEvaluateDiversityLevel_medium() {
        // 调用
        String result = bioIndexService.evaluateDiversityLevel(2.5);

        // 验证
        assertTrue(result.contains("中等多样性") || result.contains("中低多样性") || result.contains("中高多样性"),
                "应该返回中等多样性描述");
        System.out.println("中等多样性评估：" + result);
    }

    @Test
    public void testEvaluateDiversityLevel_high() {
        // 调用
        String result = bioIndexService.evaluateDiversityLevel(4.5);

        // 验证
        assertTrue(result.contains("高多样性"), "应该返回高多样性描述");
        System.out.println("高多样性评估：" + result);
    }

}
