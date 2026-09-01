"""
Report Generator Service

报告生成服务：基于 YAML 模板和虚拟智能体生成专业报告

支持：
- 加载报告模板 YAML
- 实例化对应的虚拟智能体
- 执行技能链生成报告
- 导出为 Markdown/HTML/PDF
"""

import os
from datetime import datetime
from pathlib import Path
from typing import Any, Dict, List, Optional

import yaml

from app.agent.skills.base import SkillContext, SkillResult
from app.agent.skills.virtual_agent import (
    VirtualAgent,
    VirtualAgentConfig,
    VirtualAgentLoader,
    get_virtual_agent_loader,
    create_virtual_agent,
)
from app.utils.pdf_generator import BiodiversityReportPDF
from app.core.logging import get_logger

logger = get_logger(__name__)


class ReportTemplate:
    """报告模板类，封装从 YAML 加载的报告模板配置。"""

    def __init__(self, data: Dict[str, Any], source_file: str):
        self._data = data
        self._source_file = source_file
        self._load_time = datetime.now()

    @property
    def name(self) -> str:
        return self._data.get('name', '')

    @property
    def version(self) -> str:
        return self._data.get('version', '1.0')

    @property
    def description(self) -> str:
        return self._data.get('description', '')

    @property
    def agent_name(self) -> str:
        return self._data.get('agent', 'report_generator')

    @property
    def agent_config(self) -> Dict[str, Any]:
        return self._data.get('agent_config', {})

    @property
    def metadata(self) -> Dict[str, Any]:
        return self._data.get('metadata', {})

    @property
    def sections(self) -> List[Dict[str, Any]]:
        return self._data.get('sections', [])

    @property
    def quality_checks(self) -> List[Dict[str, Any]]:
        return self._data.get('quality_checks', [])

    @property
    def source_file(self) -> str:
        return self._source_file


class ReportTemplateLoader:
    """报告模板加载器，支持热更新。"""

    def __init__(self, templates_dir: str, auto_reload: bool = True, cache_ttl: int = 60):
        self.templates_dir = templates_dir
        self.auto_reload = auto_reload
        self.cache_ttl = cache_ttl
        self._cache: Dict[str, tuple] = {}  # template_name -> (template, mtime)

    def load_template(self, template_name: str) -> Optional[ReportTemplate]:
        """加载指定报告模板。"""
        yaml_file = Path(self.templates_dir) / f"{template_name}.yaml"
        if not yaml_file.exists():
            logger.warning(f"报告模板文件不存在：{yaml_file}")
            return None

        # 检查缓存
        cached = self._cache.get(template_name)
        if cached and not self._is_cache_expired(template_name, cached):
            return cached[0]

        # 加载文件
        try:
            with open(yaml_file, 'r', encoding='utf-8') as f:
                data = yaml.safe_load(f)

            if not isinstance(data, dict):
                logger.error(f"无效的 YAML 格式：{yaml_file}")
                return None

            template = ReportTemplate(data, str(yaml_file))
            mtime = yaml_file.stat().st_mtime
            self._cache[template_name] = (template, mtime)
            logger.debug(f"加载报告模板：{template_name}")
            return template

        except yaml.YAMLError as e:
            logger.error(f"YAML 解析错误 {yaml_file}: {e}")
            return None
        except Exception as e:
            logger.error(f"读取文件失败 {yaml_file}: {e}")
            return None

    def _is_cache_expired(self, template_name: str, cached: tuple) -> bool:
        """检查缓存是否过期。"""
        template, cached_mtime = cached

        # 检查时间过期
        if datetime.now().timestamp() - cached_mtime > self.cache_ttl:
            return True

        # 检查文件修改
        if self.auto_reload:
            yaml_file = Path(self.templates_dir) / f"{template_name}.yaml"
            if yaml_file.exists():
                current_mtime = yaml_file.stat().st_mtime
                if current_mtime != cached_mtime:
                    logger.debug(f"检测到报告模板变更：{template_name}")
                    return True

        return False


class ReportGeneratorService:
    """
    报告生成服务

    基于 YAML 模板和虚拟智能体生成专业报告：
    1. 加载报告模板 YAML
    2. 实例化对应的虚拟智能体
    3. 执行技能链生成报告
    4. 导出为 Markdown/HTML/PDF
    """

    def __init__(self, templates_dir: Optional[str] = None):
        """
        初始化报告生成服务

        Args:
            templates_dir: 报告模板目录（可选，默认使用内置路径）
        """
        if templates_dir is None:
            # 默认路径：app/agent/prompts/reports
            base_dir = Path(__file__).resolve().parent.parent  # app/
            templates_dir = str(base_dir / 'agent' / 'prompts' / 'reports')

        self.templates_dir = templates_dir
        self.template_loader = ReportTemplateLoader(templates_dir)
        self.agent_loader = get_virtual_agent_loader()

    def get_available_templates(self) -> List[Dict[str, str]]:
        """获取所有可用的报告模板列表。"""
        templates = []
        templates_path = Path(self.templates_dir)

        if not templates_path.exists():
            return templates

        for yaml_file in templates_path.glob("*.yaml"):
            template_name = yaml_file.stem
            template = self.template_loader.load_template(template_name)
            if template:
                templates.append({
                    'name': template.name,
                    'description': template.description,
                    'version': template.version,
                })

        return templates

    async def generate_report(
        self,
        template_name: str,
        context: SkillContext,
        variables: Optional[Dict[str, Any]] = None,
        export_format: str = "markdown"
    ) -> SkillResult:
        """
        生成报告

        Args:
            template_name: 报告模板名称
            context: 技能上下文
            variables: 模板变量（可选）
            export_format: 导出格式（markdown/html/pdf）

        Returns:
            技能执行结果
        """
        # 1. 加载报告模板
        template = self.template_loader.load_template(template_name)
        if not template:
            return SkillResult(
                success=False,
                error=f"报告模板不存在：{template_name}"
            )

        # 2. 实例化虚拟智能体
        agent_config_data = template.agent_config.copy()
        agent_config_data['name'] = f"{template_name}_agent"
        agent_config_data['type'] = 'orchestrator'
        agent_config_data['orchestration_mode'] = 'sequential'

        # 合并质量检查规则
        if template.quality_checks:
            agent_config_data['quality_checks'] = template.quality_checks

        config = VirtualAgentConfig(agent_config_data, template.source_file)
        agent = VirtualAgent(config)

        # 3. 执行虚拟智能体（技能链）
        logger.info(f"执行报告生成：{template_name}")
        result = await agent.execute(context)

        if not result.success:
            return result

        # 4. 导出报告
        if export_format == "pdf":
            pdf_bytes = self._export_pdf(template, result)
            result.pdf_output = pdf_bytes
            result.summary = f"PDF 报告生成完成，大小：{len(pdf_bytes) / 1024:.1f} KB"
        elif export_format == "html":
            html_content = self._export_html(template, result, variables)
            result.html_output = html_content
            result.summary = "HTML 报告生成完成"
        else:
            result.summary = "Markdown 报告生成完成"

        return result

    def _export_pdf(
        self,
        template: ReportTemplate,
        result: SkillResult
    ) -> bytes:
        """导出为 PDF。"""
        pdf_gen = BiodiversityReportPDF(
            title=template.name,
            subtitle=template.description
        )

        # 添加封面
        pdf_gen.add_cover_page()

        # 添加目录
        pdf_gen.add_toc()

        # 添加章节
        for section in result.report_sections or []:
            section_data = section if isinstance(section, dict) else {}
            pdf_gen.add_section(
                title=section_data.get('title', '章节'),
                content=section_data.get('content', ''),
                highlights=section_data.get('highlights', []),
                warnings=section_data.get('warnings', []),
                insights=section_data.get('insights', [])
            )

        return pdf_gen.build()

    def _export_html(
        self,
        template: ReportTemplate,
        result: SkillResult,
        variables: Optional[Dict[str, Any]] = None
    ) -> str:
        """导出为 HTML。"""
        # 简单的 HTML 模板
        html_template = """
        <!DOCTYPE html>
        <html lang="zh-CN">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>{{ title }}</title>
            <style>
                body {
                    font-family: "Helvetica Neue", Arial, "PingFang SC", "Microsoft YaHei", sans-serif;
                    max-width: 900px;
                    margin: 0 auto;
                    padding: 20px;
                    line-height: 1.6;
                }
                h1 { color: #1a5f7a; border-bottom: 2px solid #1a5f7a; padding-bottom: 10px; }
                h2 { color: #2e8b57; margin-top: 30px; }
                h3 { color: #444; margin-top: 20px; }
                .section { margin: 30px 0; }
                .highlight { background-color: #e8f4f8; border-left: 4px solid #1a5f7a; padding: 15px; }
                .warning { background-color: #fff3cd; border-left: 4px solid #ffc107; padding: 15px; }
                .insight { background-color: #d4edda; border-left: 4px solid #28a745; padding: 15px; }
                .footer { margin-top: 50px; border-top: 1px solid #ddd; padding-top: 10px; font-size: 0.9em; color: #666; }
            </style>
        </head>
        <body>
            <h1>{{ title }}</h1>
            <p class="subtitle">{{ subtitle }}</p>
            <p class="meta">生成日期：{{ generated_at }}</p>

            {% for section in sections %}
            <div class="section">
                <h2>{{ section.title }}</h2>
                {{ section.content | safe }}
                {% if section.highlights %}
                <div class="highlight">
                    <strong>要点：</strong>
                    <ul>{% for h in section.highlights %}<li>{{ h }}</li>{% endfor %}</ul>
                </div>
                {% endif %}
                {% if section.warnings %}
                <div class="warning">
                    <strong>注意：</strong>
                    <ul>{% for w in section.warnings %}<li>{{ w }}</li>{% endfor %}</ul>
                </div>
                {% endif %}
                {% if section.insights %}
                <div class="insight">
                    <strong>洞察：</strong>
                    <ul>{% for i in section.insights %}<li>{{ i }}</li>{% endfor %}</ul>
                </div>
                {% endif %}
            </div>
            {% endfor %}

            <div class="footer">
                <p>生物多样性监测系统 | 报告由 AI 生成</p>
            </div>
        </body>
        </html>
        """

        from jinja2 import Template

        tmpl = Template(html_template)
        return tmpl.render(
            title=template.name,
            subtitle=template.description,
            generated_at=datetime.now().strftime('%Y-%m-%d %H:%M'),
            sections=result.report_sections or [],
            **(variables or {})
        )


# 全局服务实例
_report_service: Optional[ReportGeneratorService] = None


def get_report_service(templates_dir: Optional[str] = None) -> ReportGeneratorService:
    """获取全局报告生成服务实例。"""
    global _report_service

    if _report_service is None:
        _report_service = ReportGeneratorService(templates_dir)
        logger.info(f"初始化报告生成服务：{templates_dir or 'default'}")

    return _report_service


async def generate_report(
    template_name: str,
    context: SkillContext,
    export_format: str = "markdown"
) -> SkillResult:
    """便捷函数：生成报告。"""
    service = get_report_service()
    return await service.generate_report(
        template_name=template_name,
        context=context,
        export_format=export_format
    )
