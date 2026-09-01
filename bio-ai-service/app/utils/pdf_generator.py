"""
PDF Report Generator

使用 WeasyPrint 生成专业 PDF 报告，支持：
- 封面页（Logo、标题、副标题、日期）
- 目录页（自动生成）
- 章节页（含图表）
- 页眉页脚（页码、水印）
- 多页支持

注意：WeasyPrint 需要系统级别的 Pango 库。如果无法安装，PDF 生成功能将不可用，
但 HTML 和 Markdown 导出仍然正常工作。
"""

import io
import base64
from datetime import datetime
from pathlib import Path
from typing import List, Dict, Any, Optional

from app.core.logging import get_logger

logger = get_logger(__name__)

# 尝试导入 WeasyPrint，如果失败则优雅降级
try:
    from weasyprint import HTML, CSS
    from weasyprint.text.fonts import FontConfiguration
    WEASYPRINT_AVAILABLE = True
except (ImportError, OSError) as e:
    WEASYPRINT_AVAILABLE = False
    logger.warning(f"WeasyPrint 不可用：{e}。PDF 生成功能将不可用，但 HTML/Markdown 导出仍然正常。")


class BiodiversityReportPDF:
    """
    生物多样性报告 PDF 生成器

    生成专业格式的 PDF 报告，包含：
    - 封面页
    - 目录页
    - 章节内容
    - 图表嵌入
    - 页眉页脚

    注意：如果 WeasyPrint 不可用，构造函数会记录警告，build() 方法返回空字节。
    """

    DEFAULT_CSS = """
    @page {
        size: A4;
        margin: 2cm;

        @top-center {
            content: "生物多样性监测系统";
            font-size: 9pt;
            color: #666;
        }

        @bottom-center {
            content: "第 " counter(page) " 页";
            font-size: 9pt;
            color: #666;
        }
    }

    @page :first {
        background: white;
        margin: 0;
    }

    body {
        font-family: "Helvetica Neue", Arial, "PingFang SC", "Microsoft YaHei", sans-serif;
        font-size: 11pt;
        line-height: 1.6;
        color: #333;
    }

    h1 {
        font-size: 24pt;
        color: #1a5f7a;
        border-bottom: 2px solid #1a5f7a;
        padding-bottom: 10px;
        margin-top: 30px;
        margin-bottom: 20px;
    }

    h2 {
        font-size: 18pt;
        color: #2e8b57;
        margin-top: 25px;
        margin-bottom: 15px;
    }

    h3 {
        font-size: 14pt;
        color: #444;
        margin-top: 20px;
        margin-bottom: 10px;
    }

    p {
        margin: 10px 0;
        text-align: justify;
    }

    ul, ol {
        margin: 10px 0;
        padding-left: 30px;
    }

    li {
        margin: 5px 0;
    }

    table {
        width: 100%;
        border-collapse: collapse;
        margin: 20px 0;
    }

    th, td {
        border: 1px solid #ddd;
        padding: 10px;
        text-align: left;
    }

    th {
        background-color: #1a5f7a;
        color: white;
        font-weight: bold;
    }

    tr:nth-child(even) {
        background-color: #f9f9f9;
    }

    .cover-page {
        height: 297mm;
        display: flex;
        flex-direction: column;
        justify-content: center;
        align-items: center;
        text-align: center;
        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        color: white;
    }

    .cover-title {
        font-size: 32pt;
        font-weight: bold;
        margin-bottom: 20px;
    }

    .cover-subtitle {
        font-size: 18pt;
        margin-bottom: 40px;
        opacity: 0.9;
    }

    .cover-meta {
        font-size: 12pt;
        opacity: 0.8;
    }

    .toc {
        page-break-after: always;
    }

    .toc h2 {
        text-align: center;
        margin-bottom: 30px;
    }

    .toc-entry {
        display: flex;
        justify-content: space-between;
        margin: 10px 0;
        border-bottom: 1px dotted #ccc;
        padding-bottom: 5px;
    }

    .toc-page {
        font-weight: bold;
    }

    .chart-container {
        text-align: center;
        margin: 30px 0;
        page-break-inside: avoid;
    }

    .chart-caption {
        font-size: 9pt;
        color: #666;
        text-align: center;
        margin-top: 10px;
    }

    .highlight-box {
        background-color: #e8f4f8;
        border-left: 4px solid #1a5f7a;
        padding: 15px;
        margin: 20px 0;
    }

    .warning-box {
        background-color: #fff3cd;
        border-left: 4px solid #ffc107;
        padding: 15px;
        margin: 20px 0;
    }

    .insight-box {
        background-color: #d4edda;
        border-left: 4px solid #28a745;
        padding: 15px;
        margin: 20px 0;
    }

    .footer-note {
        font-size: 8pt;
        color: #999;
        text-align: center;
        margin-top: 50px;
        border-top: 1px solid #ddd;
        padding-top: 10px;
    }
    """

    def __init__(self, title: str, subtitle: str = "", output_path: Optional[str] = None):
        """
        初始化 PDF 生成器

        Args:
            title: 报告标题
            subtitle: 报告副标题
            output_path: 输出文件路径（可选）
        """
        self.title = title
        self.subtitle = subtitle
        self.output_path = output_path
        self.sections: List[Dict[str, Any]] = []
        self.charts: List[Dict[str, Any]] = []

        if not WEASYPRINT_AVAILABLE:
            logger.warning("WeasyPrint 不可用，PDF 生成功能将受限")

        self.font_config = FontConfiguration() if WEASYPRINT_AVAILABLE else None

    def add_cover_page(self, logo_path: Optional[str] = None) -> 'BiodiversityReportPDF':
        """
        添加封面页

        Args:
            logo_path: Logo 文件路径（可选）

        Returns:
            self
        """
        logo_html = ""
        if logo_path and Path(logo_path).exists():
            with open(logo_path, 'rb') as f:
                logo_data = base64.b64encode(f.read()).decode('utf-8')
                logo_ext = Path(logo_path).suffix.lower()
                if logo_ext == '.png':
                    mime_type = 'image/png'
                elif logo_ext in ['.jpg', '.jpeg']:
                    mime_type = 'image/jpeg'
                elif logo_ext == '.svg':
                    mime_type = 'image/svg+xml'
                else:
                    mime_type = 'image/png'
                logo_html = f'<img src="data:{mime_type};base64,{logo_data}" style="max-width: 200px; margin-bottom: 30px;" />'

        cover_html = f"""
        <div class="cover-page">
            {logo_html}
            <div class="cover-title">{self.title}</div>
            <div class="cover-subtitle">{self.subtitle}</div>
            <div class="cover-meta">
                <p>生成日期：{datetime.now().strftime('%Y 年 %m 月 %d 日')}</p>
                <p>生物多样性监测系统</p>
            </div>
        </div>
        """
        self.sections.append({
            'id': 'cover',
            'title': '封面',
            'content': cover_html,
            'page_break': True
        })
        return self

    def add_toc(self) -> 'BiodiversityReportPDF':
        """
        添加目录页

        Returns:
            self
        """
        toc_entries = ""
        for i, section in enumerate(self.sections):
            if section.get('id') == 'cover':
                continue
            page_num = i  # 简化的页码计算（实际应从 1 开始，封面不计）
            toc_entries += f"""
            <div class="toc-entry">
                <span>{section.get('title', f'章节 {i}')}</span>
                <span class="toc-page">{page_num}</span>
            </div>
            """

        toc_html = f"""
        <div class="toc">
            <h2>目录</h2>
            {toc_entries}
        </div>
        """
        self.sections.append({
            'id': 'toc',
            'title': '目录',
            'content': toc_html,
            'page_break': True
        })
        return self

    def add_section(
        self,
        title: str,
        content: str,
        charts: Optional[List[str]] = None,
        section_id: Optional[str] = None,
        highlights: Optional[List[str]] = None,
        warnings: Optional[List[str]] = None,
        insights: Optional[List[str]] = None
    ) -> 'BiodiversityReportPDF':
        """
        添加章节

        Args:
            title: 章节标题
            content: 章节内容（Markdown 或 HTML）
            charts: 图表文件路径列表（可选）
            section_id: 章节 ID（可选）
            highlights: 高亮内容列表（可选）
            warnings: 警告内容列表（可选）
            insights: 洞察内容列表（可选）

        Returns:
            self
        """
        # 将 Markdown 转换为 HTML（简化版）
        html_content = self._markdown_to_html(content)

        # 添加高亮内容
        if highlights:
            for highlight in highlights:
                html_content += f'<div class="highlight-box">{highlight}</div>'

        # 添加警告内容
        if warnings:
            for warning in warnings:
                html_content += f'<div class="warning-box">{warning}</div>'

        # 添加洞察内容
        if insights:
            for insight in insights:
                html_content += f'<div class="insight-box">{insight}</div>'

        # 添加图表
        charts_html = ""
        if charts:
            for chart_path in charts:
                if Path(chart_path).exists():
                    with open(chart_path, 'rb') as f:
                        chart_data = base64.b64encode(f.read()).decode('utf-8')
                        chart_ext = Path(chart_path).suffix.lower()
                        mime_type = 'image/png' if chart_ext == '.png' else 'image/jpeg'
                        charts_html += f"""
                        <div class="chart-container">
                            <img src="data:{mime_type};base64,{chart_data}" style="max-width: 100%;" />
                            <div class="chart-caption">图表：{Path(chart_path).stem}</div>
                        </div>
                        """

        full_content = html_content + charts_html

        self.sections.append({
            'id': section_id or f'section_{len(self.sections)}',
            'title': title,
            'content': full_content,
            'page_break': True
        })
        return self

    def _markdown_to_html(self, markdown_content: str) -> str:
        """
        简单的 Markdown 转 HTML 转换器

        Args:
            markdown_content: Markdown 内容

        Returns:
            HTML 内容
        """
        if not markdown_content:
            return ""

        html = markdown_content

        # 标题转换
        html = html.replace('# ', '<h1>').replace('\n', '</h1>\n')
        html = html.replace('## ', '<h2>').replace('\n', '</h2>\n')
        html = html.replace('### ', '<h3>').replace('\n', '</h3>\n')

        # 列表转换（简化）
        lines = html.split('\n')
        for i, line in enumerate(lines):
            if line.strip().startswith('- '):
                lines[i] = f'<li>{line.strip()[2:]}</li>'
        html = '\n'.join(lines)

        # 段落转换
        paragraphs = html.split('\n\n')
        for i, para in enumerate(paragraphs):
            if not para.strip().startswith('<h') and not para.strip().startswith('<li'):
                if para.strip():
                    paragraphs[i] = f'<p>{para.strip()}</p>'
        html = '\n'.join(paragraphs)

        return html

    def build(self) -> bytes:
        """
        构建 PDF 文档

        Returns:
            PDF 文件的二进制数据

        Note:
            如果 WeasyPrint 不可用，返回空字节并记录警告日志。
        """
        if not WEASYPRINT_AVAILABLE:
            logger.error("WeasyPrint 不可用，无法生成 PDF。请安装系统依赖：brew install pango glib")
            return b""

        # 组装完整 HTML
        full_html = "<!DOCTYPE html><html><head><meta charset='utf-8'></head><body>"

        for section in self.sections:
            full_html += section['content']
            if section.get('page_break'):
                full_html += '<div style="page-break-after: always;"></div>'

        full_html += "</body></html>"

        # 生成 PDF
        css = CSS(string=self.DEFAULT_CSS, font_config=self.font_config)

        if self.output_path:
            # 保存到文件
            HTML(string=full_html, encoding='utf-8').write_pdf(
                self.output_path,
                stylesheets=[css]
            )
            logger.info(f"PDF 报告已保存到：{self.output_path}")
            return b""
        else:
            # 返回二进制数据
            pdf_buffer = io.BytesIO()
            HTML(string=full_html, encoding='utf-8').write_pdf(
                pdf_buffer,
                stylesheets=[css]
            )
            pdf_bytes = pdf_buffer.getvalue()
            logger.info(f"PDF 报告生成完成，大小：{len(pdf_bytes) / 1024:.1f} KB")
            return pdf_bytes

    @staticmethod
    def generate_from_template(
        template_path: str,
        variables: Dict[str, Any],
        output_path: Optional[str] = None
    ) -> bytes:
        """
        从 HTML 模板生成 PDF

        Args:
            template_path: HTML 模板文件路径
            variables: 模板变量字典
            output_path: 输出文件路径（可选）

        Returns:
            PDF 文件的二进制数据

        Note:
            如果 WeasyPrint 不可用，返回空字节并记录警告日志。
        """
        if not WEASYPRINT_AVAILABLE:
            logger.error("WeasyPrint 不可用，无法生成 PDF")
            return b""

        from jinja2 import Environment, FileSystemLoader

        template_dir = Path(template_path).parent
        template_name = Path(template_path).name

        env = Environment(loader=FileSystemLoader(template_dir))
        template = env.get_template(template_name)

        html_content = template.render(**variables)

        css = CSS(string=BiodiversityReportPDF.DEFAULT_CSS)

        if output_path:
            HTML(string=html_content, encoding='utf-8').write_pdf(
                output_path,
                stylesheets=[css]
            )
            logger.info(f"PDF 报告已保存到：{output_path}")
            return b""
        else:
            pdf_buffer = io.BytesIO()
            HTML(string=html_content, encoding='utf-8').write_pdf(
                pdf_buffer,
                stylesheets=[css]
            )
            return pdf_buffer.getvalue()
