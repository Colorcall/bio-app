"""
单元测试：虚拟智能体编排器

测试虚拟智能体的功能：
1. 配置加载
2. 编排器模式执行
3. 专家模式执行
4. 审核器模式执行
"""

import pytest
import asyncio
from pathlib import Path

from app.agent.skills.base import SkillContext, IntentType
from app.agent.skills.virtual_agent import (
    VirtualAgent,
    VirtualAgentConfig,
    VirtualAgentLoader,
    AgentType,
    OrchestrationMode,
    get_virtual_agent_loader,
    create_virtual_agent,
)


class TestVirtualAgentConfig:
    """测试虚拟智能体配置类。"""

    def test_init(self):
        """测试初始化。"""
        data = {
            'name': 'test_agent',
            'version': '1.0',
            'description': '测试智能体',
            'type': 'orchestrator',
            'orchestration_mode': 'sequential',
        }
        config = VirtualAgentConfig(data, '/tmp/test.yaml')

        assert config.name == 'test_agent'
        assert config.version == '1.0'
        assert config.description == '测试智能体'
        assert config.agent_type == AgentType.ORCHESTRATOR
        assert config.orchestration_mode == OrchestrationMode.SEQUENTIAL

    def test_skill_chain(self):
        """测试技能链配置。"""
        data = {
            'name': 'test_agent',
            'skill_chain': [
                {'step': 1, 'skill': 'trend_analysis', 'output_as': 'trend_result'},
                {'step': 2, 'skill': 'summary_analysis', 'output_as': 'summary_result'},
            ],
        }
        config = VirtualAgentConfig(data, '/tmp/test.yaml')

        assert len(config.skill_chain) == 2
        assert config.skill_chain[0]['skill'] == 'trend_analysis'
        assert config.skill_chain[1]['output_as'] == 'summary_result'


class TestVirtualAgentLoader:
    """测试虚拟智能体加载器。"""

    @pytest.fixture
    def temp_agents_dir(self, tmp_path):
        """创建临时目录用于测试。"""
        agents_dir = tmp_path / "agents"
        agents_dir.mkdir()
        return str(agents_dir)

    @pytest.fixture
    def sample_agent_yaml(self, temp_agents_dir):
        """创建示例 YAML 文件。"""
        yaml_content = """
name: test_agent
version: "1.0"
description: 测试虚拟智能体
type: orchestrator
orchestration_mode: sequential

skill_chain:
  - step: 1
    skill: trend_analysis
    output_as: trend_result

quality_checks:
  - check: data_completeness
    threshold: 0.8
"""
        yaml_path = Path(temp_agents_dir) / "test_agent.yaml"
        yaml_path.write_text(yaml_content, encoding='utf-8')
        return yaml_path

    def test_load_agent(self, temp_agents_dir, sample_agent_yaml):
        """测试加载虚拟智能体配置。"""
        loader = VirtualAgentLoader(temp_agents_dir)
        config = loader.load_agent('test_agent')

        assert config is not None
        assert config.name == 'test_agent'
        assert config.version == '1.0'
        assert config.agent_type == AgentType.ORCHESTRATOR
        assert len(config.skill_chain) == 1

    def test_load_nonexistent_agent(self, temp_agents_dir):
        """测试加载不存在的智能体。"""
        loader = VirtualAgentLoader(temp_agents_dir)
        config = loader.load_agent('nonexistent')

        assert config is None

    def test_cache_hit(self, temp_agents_dir, sample_agent_yaml):
        """测试缓存命中。"""
        loader = VirtualAgentLoader(temp_agents_dir, cache_ttl=60)

        config1 = loader.load_agent('test_agent')
        config2 = loader.load_agent('test_agent')

        assert config1 is not None
        assert config2 is not None
        assert config1.load_time == config2.load_time


class TestGlobalLoader:
    """测试全局加载器函数。"""

    def test_get_virtual_agent_loader_singleton(self):
        """测试单例模式。"""
        loader1 = get_virtual_agent_loader()
        loader2 = get_virtual_agent_loader()

        assert loader1 is loader2

    def test_create_virtual_agent(self):
        """测试创建虚拟智能体实例。"""
        # 使用实际加载的智能体
        agent = create_virtual_agent('report_generator')

        assert agent is not None
        assert agent.config.name == 'report_generator'
        assert agent.config.agent_type == AgentType.ORCHESTRATOR


class TestVirtualAgentExecution:
    """测试虚拟智能体执行。"""

    def _create_context(self, columns, rows, intent=IntentType.UNKNOWN):
        """创建测试上下文。"""
        return SkillContext(
            tenant_id=1,
            question="测试查询",
            intent=intent,
            columns=columns,
            rows=rows,
            row_count=len(rows)
        )

    def test_orchestrator_mode(self):
        """测试编排器模式执行。"""
        from app.agent.skills.summary_analysis import SummaryAnalysisSkill
        from app.agent.skills.registry import get_skill_registry

        # 注册技能
        registry = get_skill_registry()
        registry.register(SummaryAnalysisSkill())

        config = VirtualAgentConfig({
            'name': 'test_orchestrator',
            'type': 'orchestrator',
            'orchestration_mode': 'sequential',
            'skill_chain': [
                {'step': 1, 'skill': 'summary_analysis', 'output_as': 'summary'},
            ],
        }, '/tmp/test.yaml')

        agent = VirtualAgent(config)
        context = self._create_context(
            columns=['area', 'count'],
            rows=[
                {'area': 'A', 'count': 100},
                {'area': 'B', 'count': 200},
            ]
        )

        result = asyncio.run(agent.execute(context))

        assert result.success
        assert len(result.report_sections) > 0

    def test_specialist_config(self):
        """测试专家模式配置加载。"""
        config = VirtualAgentConfig({
            'name': 'trend_analyzer',
            'type': 'specialist',
            'agent_config': {
                'skill': 'trend_analysis',
            },
        }, '/tmp/test.yaml')

        assert config.agent_type == AgentType.SPECIALIST
        assert config.agent_config.get('skill') == 'trend_analysis'

    def test_reviewer_config(self):
        """测试审核器模式配置。"""
        config = VirtualAgentConfig({
            'name': 'quality_reviewer',
            'type': 'reviewer',
            'quality_checks': [
                {'check': 'data_completeness', 'threshold': 0.8},
                {'check': 'insight_count', 'min': 3},
            ],
        }, '/tmp/test.yaml')

        assert config.agent_type == AgentType.REVIEWER
        assert len(config.quality_checks) == 2


class TestYamlAgentDefinitions:
    """测试 YAML 定义文件加载。"""

    def test_report_generator_loaded(self):
        """测试报告生成器配置加载。"""
        loader = get_virtual_agent_loader()
        config = loader.load_agent('report_generator')

        assert config is not None
        assert config.name == 'report_generator'
        assert config.agent_type == AgentType.ORCHESTRATOR
        assert len(config.skill_chain) > 0

    def test_trend_analyzer_loaded(self):
        """测试趋势分析器配置加载。"""
        loader = get_virtual_agent_loader()
        config = loader.load_agent('trend_analyzer')

        assert config is not None
        assert config.name == 'trend_analyzer'
        assert config.agent_type == AgentType.SPECIALIST

    def test_quality_reviewer_loaded(self):
        """测试质量审核器配置加载。"""
        loader = get_virtual_agent_loader()
        config = loader.load_agent('quality_reviewer')

        assert config is not None
        assert config.name == 'quality_reviewer'
        assert config.agent_type == AgentType.REVIEWER
        assert len(config.quality_checks) > 0


if __name__ == '__main__':
    pytest.main([__file__, '-v'])
