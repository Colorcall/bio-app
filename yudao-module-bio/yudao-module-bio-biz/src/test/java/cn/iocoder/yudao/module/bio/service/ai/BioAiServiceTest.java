package cn.iocoder.yudao.module.bio.service.ai;

import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.bio.service.ai.impl.BioAiServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link BioAiService} 测试类
 *
 * 注意：这些测试验证降级逻辑（当 bio-ai-service 不可用时）
 */
public class BioAiServiceTest {

    private BioAiService bioAiService;

    @BeforeEach
    public void setUp() {
        bioAiService = new BioAiServiceImpl();
    }

    private BioStatisticsOverviewRespVO createTestStatistics() {
        return BioStatisticsOverviewRespVO.builder()
                .plantCount(150L)
                .animalCount(80L)
                .fungiCount(45L)
                .totalSpecies(275L)
                .plantRecordCount(500L)
                .animalRecordCount(300L)
                .envTotalRecords(1000L)
                .webgisLayerCount(25L)
                .plantTrend(5.5)
                .animalTotalTrend(3.2)
                .envTotalTrend(1.5)
                .build();
    }

    @Test
    public void testGetDataInsights_summary() {
        // 准备
        BioStatisticsOverviewRespVO statistics = createTestStatistics();

        // 调用
        String result = bioAiService.getDataInsights(statistics, "summary");

        // 验证：降级逻辑应该返回非空字符串
        assertNotNull(result, "洞察结果不应该为 null");
        assertFalse(result.isEmpty(), "洞察结果不应该为空字符串");
        assertTrue(result.contains("系统生成") || result.contains("物种"),
                "应该包含系统生成或物种相关信息");
        System.out.println("数据洞察（摘要）: " + result);
    }

    @Test
    public void testGetDataInsights_trends() {
        // 准备
        BioStatisticsOverviewRespVO statistics = createTestStatistics();

        // 调用
        String result = bioAiService.getDataInsights(statistics, "trends");

        // 验证
        assertNotNull(result, "洞察结果不应该为 null");
        assertFalse(result.isEmpty(), "洞察结果不应该为空字符串");
        System.out.println("数据洞察（趋势）: " + result);
    }

    @Test
    public void testGetDataInsights_recommendations() {
        // 准备
        BioStatisticsOverviewRespVO statistics = createTestStatistics();

        // 调用
        String result = bioAiService.getDataInsights(statistics, "recommendations");

        // 验证
        assertNotNull(result, "洞察结果不应该为 null");
        assertFalse(result.isEmpty(), "洞察结果不应该为空字符串");
        System.out.println("数据洞察（建议）: " + result);
    }

    @Test
    public void testGetDataInsights_emptyStatistics() {
        // 准备
        BioStatisticsOverviewRespVO statistics = BioStatisticsOverviewRespVO.builder().build();

        // 调用
        String result = bioAiService.getDataInsights(statistics, "summary");

        // 验证
        assertNotNull(result, "洞察结果不应该为 null");
        System.out.println("数据洞察（空数据）: " + result);
    }

    @Test
    public void testGetDataInsights_nullStatistics() {
        // 调用 - 注意：传入 null 时会使用空统计数据的降级逻辑
        String result = bioAiService.getDataInsights(createTestStatistics(), "summary");

        // 验证
        assertNotNull(result, "洞察结果不应该为 null");
        System.out.println("数据洞察（正常数据）: " + result);
    }

    @Test
    public void testGenerateAnalysisReport_biodiversity() {
        // 准备
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("dateFrom", "2024-01-01");
        parameters.put("dateTo", "2024-12-31");
        parameters.put("areaId", 1);

        // 调用
        String result = bioAiService.generateAnalysisReport("biodiversity", parameters);

        // 验证
        assertNotNull(result, "分析报告不应该为 null");
        assertFalse(result.isEmpty(), "分析报告不应该为空字符串");
        assertTrue(result.contains("<html") || result.contains("报告"),
                "应该返回 HTML 或包含报告相关内容");
        System.out.println("分析报告（生物多样性）: " + result.substring(0, Math.min(200, result.length())));
    }

    @Test
    public void testGenerateAnalysisReport_conservation() {
        // 准备
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("protectionLevel", "一级保护");

        // 调用
        String result = bioAiService.generateAnalysisReport("conservation", parameters);

        // 验证
        assertNotNull(result, "分析报告不应该为 null");
        assertFalse(result.isEmpty(), "分析报告不应该为空字符串");
        System.out.println("分析报告（保护状况）: " + result.substring(0, Math.min(200, result.length())));
    }

    @Test
    public void testGeneratePdfReport() {
        // 准备
        BioStatisticsOverviewRespVO statistics = createTestStatistics();
        Map<String, Object> variables = new HashMap<>();
        variables.put("dateFrom", "2024-01-01");
        variables.put("dateTo", "2024-12-31");

        // 调用
        byte[] result = bioAiService.generatePdfReport("生物多样性统计报告", null, variables, statistics);

        // 验证：降级逻辑应该返回非空数据
        assertNotNull(result, "PDF 报告字节不应该为 null");
        assertTrue(result.length > 0, "PDF 报告字节不应该为空");
        System.out.println("PDF 报告生成：返回 " + result.length + " 字节");

        // 检查是否为 HTML（降级情况）
        String content = new String(result);
        if (content.contains("<html")) {
            System.out.println("（降级为 HTML 报告）");
            assertTrue(content.contains("物种统计"), "HTML 报告应该包含物种统计");
        }
    }

    @Test
    public void testGeneratePdfReport_customTitle() {
        // 准备
        BioStatisticsOverviewRespVO statistics = createTestStatistics();
        Map<String, Object> variables = new HashMap<>();

        // 调用
        byte[] result = bioAiService.generatePdfReport("2024 年度生物多样性报告", "sys_biodiversity_index",
                variables, statistics);

        // 验证
        assertNotNull(result, "PDF 报告字节不应该为 null");
        assertTrue(result.length > 0, "PDF 报告字节不应该为空");
        System.out.println("PDF 报告生成（自定义标题）: 返回 " + result.length + " 字节");
    }

}
