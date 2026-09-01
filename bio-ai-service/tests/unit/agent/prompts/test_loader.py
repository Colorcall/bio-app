"""
单元测试：YAML Skill Definition Loader

测试技能定义加载器的功能：
1. 加载单个技能定义
2. 加载所有技能定义
3. 缓存机制
4. 热更新检测
"""

import os
import time
import tempfile
import pytest
from pathlib import Path

from app.agent.prompts.loader import (
    SkillDefinition,
    SkillDefinitionLoader,
    get_skill_loader,
    load_skill_definition,
    load_all_skill_definitions,
)


class TestSkillDefinition:
    """测试 SkillDefinition 数据类。"""

    def test_init(self):
        """测试初始化。"""
        data = {
            'name': 'test_skill',
            'version': '1.0',
            'description': '测试技能',
            'category': 'analysis',
            'priority': 5,
        }
        sd = SkillDefinition(data, '/tmp/test.yaml')

        assert sd.name == 'test_skill'
        assert sd.version == '1.0'
        assert sd.description == '测试技能'
        assert sd.category == 'analysis'
        assert sd.priority == 5

    def test_get_prompt(self):
        """测试获取提示模板。"""
        data = {
            'prompts': {
                'analysis_template': '分析模板',
                'empty_data': '数据为空',
            }
        }
        sd = SkillDefinition(data, '/tmp/test.yaml')

        assert sd.get_prompt('analysis_template') == '分析模板'
        assert sd.get_prompt('empty_data') == '数据为空'
        assert sd.get_prompt('nonexistent', '默认') == '默认'

    def test_to_dict(self):
        """测试转换为字典。"""
        data = {'name': 'test', 'version': '2.0'}
        sd = SkillDefinition(data, '/tmp/test.yaml')
        result = sd.to_dict()

        assert result == data
        assert result is not data  # 应该是拷贝


class TestSkillDefinitionLoader:
    """测试 SkillDefinitionLoader。"""

    @pytest.fixture
    def temp_prompts_dir(self):
        """创建临时目录用于测试。"""
        with tempfile.TemporaryDirectory() as tmpdir:
            yield tmpdir

    @pytest.fixture
    def sample_yaml(self, temp_prompts_dir):
        """创建示例 YAML 文件。"""
        yaml_content = """
name: test_skill
version: "1.0"
description: 测试技能定义
category: analysis
priority: 10
supported_intents:
  - trend
  - comparison
prompts:
  analysis_template: |
    请分析以下数据：{data}
few_shot_examples:
  - name: 示例 1
    input: "测试输入"
    output: "测试输出"
"""
        yaml_path = Path(temp_prompts_dir) / "test_skill.yaml"
        yaml_path.write_text(yaml_content, encoding='utf-8')
        return yaml_path

    def test_load_skill(self, temp_prompts_dir, sample_yaml):
        """测试加载单个技能。"""
        loader = SkillDefinitionLoader(temp_prompts_dir)
        skill = loader.load_skill('test_skill')

        assert skill is not None
        assert skill.name == 'test_skill'
        assert skill.version == '1.0'
        assert skill.description == '测试技能定义'
        assert skill.priority == 10
        assert skill.supported_intents == ['trend', 'comparison']

    def test_load_nonexistent_skill(self, temp_prompts_dir):
        """测试加载不存在的技能。"""
        loader = SkillDefinitionLoader(temp_prompts_dir)
        skill = loader.load_skill('nonexistent')

        assert skill is None

    def test_load_all_skills(self, temp_prompts_dir, sample_yaml):
        """测试加载所有技能。"""
        # 创建第二个技能文件
        yaml2 = Path(temp_prompts_dir) / "another_skill.yaml"
        yaml2.write_text("name: another_skill\nversion: '1.0'\ndescription: 另一个技能", encoding='utf-8')

        loader = SkillDefinitionLoader(temp_prompts_dir)
        skills = loader.load_all_skills()

        assert len(skills) == 2
        skill_names = {s.name for s in skills}
        assert skill_names == {'test_skill', 'another_skill'}

    def test_cache_hit(self, temp_prompts_dir, sample_yaml):
        """测试缓存命中。"""
        loader = SkillDefinitionLoader(temp_prompts_dir, cache_ttl=60)

        # 第一次加载
        skill1 = loader.load_skill('test_skill')
        assert skill1 is not None

        # 第二次加载（应该命中缓存）
        skill2 = loader.load_skill('test_skill')
        assert skill2 is not None
        assert skill2.load_time == skill1.load_time

    def test_cache_expiry_by_time(self, temp_prompts_dir, sample_yaml):
        """测试缓存时间过期。"""
        loader = SkillDefinitionLoader(temp_prompts_dir, cache_ttl=0)  # 立即过期

        skill1 = loader.load_skill('test_skill')
        time.sleep(0.01)
        skill2 = loader.load_skill('test_skill')

        # 缓存已过期，应该重新加载
        assert skill2.load_time > skill1.load_time

    def test_cache_expiry_by_file_change(self, temp_prompts_dir, sample_yaml):
        """测试文件修改导致缓存过期。"""
        loader = SkillDefinitionLoader(temp_prompts_dir, cache_ttl=60)

        skill1 = loader.load_skill('test_skill')

        # 修改文件
        time.sleep(0.01)
        sample_yaml.write_text(
            sample_yaml.read_text(encoding='utf-8').replace('1.0', '2.0'),
            encoding='utf-8'
        )

        skill2 = loader.load_skill('test_skill')

        # 文件已修改，应该重新加载
        assert skill2.load_time > skill1.load_time
        assert skill2.version == '2.0'

    def test_reload_skill(self, temp_prompts_dir, sample_yaml):
        """测试强制重载。"""
        loader = SkillDefinitionLoader(temp_prompts_dir)

        skill1 = loader.load_skill('test_skill')

        # 修改文件
        sample_yaml.write_text(
            sample_yaml.read_text(encoding='utf-8').replace('1.0', '2.0'),
            encoding='utf-8'
        )

        # 强制重载
        skill2 = loader.reload_skill('test_skill')

        assert skill2 is not None
        assert skill2.version == '2.0'

    def test_clear_cache(self, temp_prompts_dir, sample_yaml):
        """测试清除缓存。"""
        loader = SkillDefinitionLoader(temp_prompts_dir)

        loader.load_skill('test_skill')
        loader.clear_cache()

        # 缓存已清空
        assert len(loader._cache) == 0


class TestGlobalLoader:
    """测试全局加载器函数。"""

    def test_get_skill_loader_singleton(self):
        """测试单例模式。"""
        loader1 = get_skill_loader()
        loader2 = get_skill_loader()

        assert loader1 is loader2

    def test_load_skill_definition(self):
        """测试便捷函数 load_skill_definition。"""
        # 使用实际加载的技能
        skill = load_skill_definition('trend_analysis')

        assert skill is not None
        assert skill.name == 'trend_analysis'
        assert skill.version == '2.0'

    def test_load_all_skill_definitions(self):
        """测试便捷函数 load_all_skill_definitions。"""
        skills = load_all_skill_definitions()

        assert len(skills) >= 6
        skill_names = {s.name for s in skills}
        assert 'trend_analysis' in skill_names
        assert 'summary_analysis' in skill_names


class TestHotReload:
    """测试热更新功能。"""

    @pytest.fixture
    def temp_prompts_dir(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            yield tmpdir

    def test_auto_reload_enabled(self, temp_prompts_dir):
        """测试自动重载启用。"""
        yaml_path = Path(temp_prompts_dir) / "hot_reload_skill.yaml"
        yaml_path.write_text(
            "name: hot_reload_skill\nversion: '1.0'\ndescription: 初始版本",
            encoding='utf-8'
        )

        loader = SkillDefinitionLoader(temp_prompts_dir, auto_reload=True, cache_ttl=60)

        skill1 = loader.load_skill('hot_reload_skill')
        assert skill1.version == '1.0'

        # 修改文件
        time.sleep(0.01)
        yaml_path.write_text(
            "name: hot_reload_skill\nversion: '2.0'\ndescription: 更新版本",
            encoding='utf-8'
        )

        # 应该自动检测到变更并重新加载
        skill2 = loader.load_skill('hot_reload_skill')
        assert skill2.version == '2.0'

    def test_auto_reload_disabled(self, temp_prompts_dir):
        """测试自动重载禁用。"""
        yaml_path = Path(temp_prompts_dir) / "no_reload_skill.yaml"
        yaml_path.write_text(
            "name: no_reload_skill\nversion: '1.0'\ndescription: 初始版本",
            encoding='utf-8'
        )

        loader = SkillDefinitionLoader(temp_prompts_dir, auto_reload=False, cache_ttl=60)

        skill1 = loader.load_skill('no_reload_skill')

        # 修改文件
        time.sleep(0.01)
        yaml_path.write_text(
            "name: no_reload_skill\nversion: '2.0'\ndescription: 更新版本",
            encoding='utf-8'
        )

        # 不会自动重载（仍在缓存有效期内）
        skill2 = loader.load_skill('no_reload_skill')
        assert skill2.version == '1.0'  # 仍然是旧版本


if __name__ == '__main__':
    pytest.main([__file__, '-v'])
