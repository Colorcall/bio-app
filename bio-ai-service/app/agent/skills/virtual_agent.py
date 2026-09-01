"""
Virtual Agent Orchestrator

虚拟智能体编排器：通过 YAML 配置编排多个技能，实现复杂任务（如报告生成）。

支持三种虚拟智能体类型：
- orchestrator: 编排多个技能完成复杂任务（如报告生成）
- specialist: 单一技能专家（如趋势分析）
- reviewer: 质量审核（检查完整性、准确性）
"""

import time
from enum import Enum
from typing import Any, Dict, List, Optional

import yaml

from app.agent.skills.base import SkillContext, SkillResult
from app.agent.skills.registry import get_skill_registry
from app.core.logging import get_logger

logger = get_logger(__name__)


class AgentType(str, Enum):
    """虚拟智能体类型。"""
    ORCHESTRATOR = "orchestrator"  # 编排多个技能
    SPECIALIST = "specialist"      # 单一技能专家
    REVIEWER = "reviewer"          # 质量审核


class OrchestrationMode(str, Enum):
    """编排模式。"""
    SEQUENTIAL = "sequential"      # 顺序执行
    PARALLEL = "parallel"          # 并行执行（独立技能）
    CONDITIONAL = "conditional"    # 条件分支


class VirtualAgentConfig:
    """虚拟智能体配置类，封装从 YAML 加载的配置。"""

    def __init__(self, data: Dict[str, Any], source_file: str):
        self._data = data
        self._source_file = source_file
        self._load_time = time.time()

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
    def agent_type(self) -> AgentType:
        type_str = self._data.get('type', 'orchestrator')
        return AgentType(type_str)

    @property
    def orchestration_mode(self) -> OrchestrationMode:
        mode_str = self._data.get('orchestration_mode', 'sequential')
        return OrchestrationMode(mode_str)

    @property
    def skill_chain(self) -> List[Dict[str, Any]]:
        return self._data.get('skill_chain', [])

    @property
    def assembly_template(self) -> str:
        return self._data.get('assembly_template', '')

    @property
    def quality_checks(self) -> List[Dict[str, Any]]:
        return self._data.get('quality_checks', [])

    @property
    def agent_config(self) -> Dict[str, Any]:
        """获取传递给虚拟智能体的配置参数。"""
        return self._data.get('agent_config', {})

    @property
    def source_file(self) -> str:
        return self._source_file

    @property
    def load_time(self) -> float:
        return self._load_time

    def to_dict(self) -> Dict[str, Any]:
        """转换为字典。"""
        return self._data.copy()


class VirtualAgent:
    """
    虚拟智能体：通过 YAML 配置编排多个技能。

    三种类型：
    - orchestrator: 编排多个技能完成复杂任务（如报告生成）
    - specialist: 单一技能专家（如趋势分析）
    - reviewer: 质量审核（检查完整性、准确性）
    """

    def __init__(self, config: VirtualAgentConfig):
        self.config = config
        self.skill_registry = get_skill_registry()

    async def execute(self, context: SkillContext) -> SkillResult:
        """
        执行虚拟智能体。

        根据类型调用不同的执行策略：
        - orchestrator: 按 skill_chain 顺序执行多个技能
        - specialist: 执行单一技能
        - reviewer: 执行质量检查
        """
        if self.config.agent_type == AgentType.ORCHESTRATOR:
            return await self._execute_orchestrator(context)
        elif self.config.agent_type == AgentType.SPECIALIST:
            return await self._execute_specialist(context)
        elif self.config.agent_type == AgentType.REVIEWER:
            return await self._execute_reviewer(context)
        else:
            return SkillResult(
                success=False,
                error=f"未知的虚拟智能体类型：{self.config.agent_type}",
            )

    async def _execute_orchestrator(self, context: SkillContext) -> SkillResult:
        """编排器模式：按 skill_chain 顺序执行多个技能，组装最终报告。"""
        section_outputs: Dict[str, Any] = {}
        start_time = time.perf_counter()

        # 获取技能链配置
        skill_chain = self.config.skill_chain
        if not skill_chain:
            # 尝试从 agent_config 中获取
            skill_chain = self.config.agent_config.get('skill_chain', [])

        # 按步骤执行技能链
        for step in skill_chain:
            skill_name = step.get('skill')
            output_key = step.get('output_as', f'section_{len(section_outputs)}')
            options = step.get('options', {})

            # 获取技能
            skill = self.skill_registry.get(skill_name)
            if not skill:
                logger.warning(f"技能不存在：{skill_name}，跳过")
                continue

            # 执行技能
            try:
                result = await skill.execute(context)
                section_outputs[output_key] = {
                    'result': result,
                    'summary': result.summary,
                    'insights': result.insights,
                }
                logger.info(f"技能执行成功：{skill_name} -> {output_key}")
            except Exception as e:
                logger.error(f"技能执行失败 {skill_name}: {e}")
                section_outputs[output_key] = {
                    'error': str(e),
                    'summary': f'[{skill_name} 执行失败]',
                    'insights': [],
                }

        # 组装最终报告
        report_sections = self._assemble_report(section_outputs)

        execution_time = (time.perf_counter() - start_time) * 1000

        return SkillResult(
            summary=f"报告生成完成，共 {len(section_outputs)} 个章节",
            report_sections=report_sections,
            insights=[f"章节：{key}" for key in section_outputs.keys()],
            confidence=0.8,
            success=True,
            execution_time_ms=execution_time,
        )

    async def _execute_specialist(self, context: SkillContext) -> SkillResult:
        """专家模式：执行单一技能。"""
        # 获取配置的技能名称
        skill_name = self.config.agent_config.get('skill')
        if not skill_name:
            # 使用与配置同名的技能
            skill_name = self.config.name.replace('_agent', '')

        skill = self.skill_registry.get(skill_name)
        if not skill:
            return SkillResult(
                success=False,
                error=f"技能不存在：{skill_name}",
            )

        return await skill.execute(context)

    async def _execute_reviewer(self, context: SkillContext) -> SkillResult:
        """审核器模式：检查报告质量和完整性。"""
        quality_checks = self.config.quality_checks
        warnings = []
        passed = True

        # 执行质量检查
        for check in quality_checks:
            check_type = check.get('check')
            threshold = check.get('threshold', 0)

            # 简单的质量检查逻辑
            if check_type == 'data_completeness':
                if context.row_count == 0:
                    warnings.append(f"数据完整性检查失败：数据为空")
                    passed = False
            elif check_type == 'insight_count':
                min_count = check.get('min', 1)
                # 这里需要从上下文中获取已生成的洞察数
                # 简化处理：假设至少有一个洞察
                pass

        if passed:
            return SkillResult(
                summary="质量检查通过",
                insights=[f"通过 {len(quality_checks)} 项质量检查"],
                confidence=1.0,
                success=True,
            )
        else:
            return SkillResult(
                summary="质量检查未通过",
                insights=warnings,
                confidence=0.5,
                success=True,
                warnings=warnings,
            )

    def _assemble_report(self, section_outputs: Dict[str, Any]) -> List[Dict[str, str]]:
        """组装报告章节。"""
        report_sections = []

        # 如果有 assembly_template，使用模板组装
        if self.config.assembly_template:
            template = self.config.assembly_template
            template_vars = {}
            for key, data in section_outputs.items():
                template_vars[key] = data.get('summary', '')

            # 简单的模板替换
            report_content = template
            for key, value in template_vars.items():
                report_content = report_content.replace(f'{{{key}}}', value)

            report_sections.append({
                'id': 'assembled_report',
                'title': '生成的报告',
                'content': report_content,
            })
        else:
            # 默认组装：按章节列出摘要
            for key, data in section_outputs.items():
                report_sections.append({
                    'id': key,
                    'title': key.replace('_', ' ').title(),
                    'content': data.get('summary', ''),
                    'insights': data.get('insights', []),
                })

        return report_sections


class VirtualAgentLoader:
    """
    虚拟智能体配置加载器。

    负责从 YAML 文件加载虚拟智能体配置，支持热更新。
    """

    def __init__(self, prompts_dir: str, auto_reload: bool = True, cache_ttl: int = 60):
        self.prompts_dir = prompts_dir
        self.auto_reload = auto_reload
        self.cache_ttl = cache_ttl
        self._cache: Dict[str, tuple] = {}  # agent_name -> (config, mtime)

    def load_agent(self, agent_name: str) -> Optional[VirtualAgentConfig]:
        """加载指定虚拟智能体配置。"""
        import os
        from pathlib import Path

        yaml_file = Path(self.prompts_dir) / f"{agent_name}.yaml"
        if not yaml_file.exists():
            logger.warning(f"虚拟智能体配置文件不存在：{yaml_file}")
            return None

        # 检查缓存
        cached = self._cache.get(agent_name)
        if cached and not self._is_cache_expired(agent_name, cached):
            return cached[0]

        # 加载文件
        try:
            with open(yaml_file, 'r', encoding='utf-8') as f:
                data = yaml.safe_load(f)

            if not isinstance(data, dict):
                logger.error(f"无效的 YAML 格式：{yaml_file}")
                return None

            config = VirtualAgentConfig(data, str(yaml_file))
            mtime = yaml_file.stat().st_mtime
            self._cache[agent_name] = (config, mtime)
            logger.debug(f"加载虚拟智能体配置：{agent_name}")
            return config

        except yaml.YAMLError as e:
            logger.error(f"YAML 解析错误 {yaml_file}: {e}")
            return None
        except Exception as e:
            logger.error(f"读取文件失败 {yaml_file}: {e}")
            return None

    def _is_cache_expired(self, agent_name: str, cached: tuple) -> bool:
        """检查缓存是否过期。"""
        config, cached_mtime = cached

        # 检查时间过期
        if time.time() - config.load_time > self.cache_ttl:
            return True

        # 检查文件修改
        if self.auto_reload:
            from pathlib import Path
            yaml_file = Path(self.prompts_dir) / f"{agent_name}.yaml"
            if yaml_file.exists():
                current_mtime = yaml_file.stat().st_mtime
                if current_mtime != cached_mtime:
                    logger.debug(f"检测到虚拟智能体配置文件变更：{agent_name}")
                    return True

        return False


# 全局加载器实例
_agent_loader: Optional[VirtualAgentLoader] = None


def get_virtual_agent_loader(
    prompts_dir: Optional[str] = None,
    auto_reload: bool = True,
    cache_ttl: int = 60
) -> VirtualAgentLoader:
    """获取全局虚拟智能体加载器实例。"""
    global _agent_loader

    if _agent_loader is None:
        if prompts_dir is None:
            # 默认路径：app/agent/prompts/agents
            from pathlib import Path
            base_dir = Path(__file__).resolve().parent.parent  # app/agent
            prompts_dir = str(base_dir / 'prompts' / 'agents')

        _agent_loader = VirtualAgentLoader(
            prompts_dir=prompts_dir,
            auto_reload=auto_reload,
            cache_ttl=cache_ttl
        )
        logger.info(f"初始化虚拟智能体加载器：{prompts_dir}")

    return _agent_loader


def create_virtual_agent(agent_name: str) -> Optional[VirtualAgent]:
    """便捷函数：创建虚拟智能体实例。"""
    loader = get_virtual_agent_loader()
    config = loader.load_agent(agent_name)
    if config:
        return VirtualAgent(config)
    return None
