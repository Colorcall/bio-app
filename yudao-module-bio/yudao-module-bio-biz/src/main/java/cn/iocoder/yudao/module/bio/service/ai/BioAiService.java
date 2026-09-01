package cn.iocoder.yudao.module.bio.service.ai;

import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioStatisticsOverviewRespVO;

import java.util.Map;

/**
 * Bio AI Service 接口
 *
 * 提供与 bio-ai-service 的集成能力，包括：
 * - PDF 报告生成
 * - AI 驱动的数据分析
 * - 自然语言查询
 */
public interface BioAiService {

    /**
     * 生成生物多样性统计 PDF 报告
     *
     * @param title 报告标题
     * @param templateId 模板 ID（可选，为空则使用默认模板）
     * @param variables 报告变量（日期范围、区域等）
     * @param statistics 统计数据
     * @return PDF 文件的字节数组
     */
    byte[] generatePdfReport(String title, String templateId, Map<String, Object> variables, BioStatisticsOverviewRespVO statistics);

    /**
     * 生成定制化的数据分析报告
     *
     * @param reportType 报告类型（biodiversity/conservation/monitoring）
     * @param parameters 分析参数
     * @return 分析报告 HTML 内容
     */
    String generateAnalysisReport(String reportType, Map<String, Object> parameters);

    /**
     * 获取 AI 驱动的数据洞察
     *
     * @param statistics 统计数据
     * @param insightType 洞察类型（summary/trends/anomalies/recommendations）
     * @return AI 生成的洞察文本
     */
    String getDataInsights(BioStatisticsOverviewRespVO statistics, String insightType);

}
