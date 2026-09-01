"""
YAML Skill Definition Loader

负责加载和管理技能 YAML 定义文件，支持：
1. 从 YAML 文件加载技能定义
2. 热更新支持（检测文件修改时间）
3. 缓存机制避免频繁读取
4. 支持从目录批量加载所有技能定义
"""

import os
import time
from pathlib import Path
from typing import Any, Dict, List, Optional

import yaml

from app.core.logging import get_logger

logger = get_logger(__name__)


class SkillDefinition:
    """技能定义数据类，封装从 YAML 加载的定义。"""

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
    def category(self) -> str:
        return self._data.get('category', 'analysis')

    @property
    def priority(self) -> int:
        return self._data.get('priority', 0)

    @property
    def supported_intents(self) -> List[str]:
        return self._data.get('supported_intents', [])

    @property
    def requirements(self) -> Dict[str, Any]:
        return self._data.get('requirements', {})

    @property
    def prompts(self) -> Dict[str, str]:
        return self._data.get('prompts', {})

    @property
    def few_shot_examples(self) -> List[Dict[str, Any]]:
        return self._data.get('few_shot_examples', [])

    @property
    def biodiversity_knowledge(self) -> Dict[str, Any]:
        return self._data.get('biodiversity_knowledge', {})

    @property
    def visualization_hints(self) -> Dict[str, Any]:
        return self._data.get('visualization_hints', {})

    @property
    def followup_questions(self) -> List[str]:
        return self._data.get('followup_questions', [])

    @property
    def output_config(self) -> Dict[str, Any]:
        return self._data.get('output_config', {})

    @property
    def source_file(self) -> str:
        return self._source_file

    @property
    def load_time(self) -> float:
        return self._load_time

    def get_prompt(self, key: str, default: str = '') -> str:
        """获取指定提示模板。"""
        return self.prompts.get(key, default)

    def to_dict(self) -> Dict[str, Any]:
        """转换为字典。"""
        return self._data.copy()


class SkillDefinitionLoader:
    """
    技能定义加载器，负责从 YAML 文件加载和管理技能定义。

    支持热更新：
    - 缓存技能定义
    - 检测文件修改时间
    - 自动重新加载变更的文件
    """

    def __init__(self, prompts_dir: str, auto_reload: bool = True, cache_ttl: int = 60):
        """
        初始化加载器。

        Args:
            prompts_dir: YAML 定义文件目录
            auto_reload: 是否启用自动重载
            cache_ttl: 缓存有效期（秒），默认 60 秒
        """
        self.prompts_dir = Path(prompts_dir)
        self.auto_reload = auto_reload
        self.cache_ttl = cache_ttl

        # 缓存：skill_name -> (SkillDefinition, file_mtime)
        self._cache: Dict[str, tuple] = {}

        # 确保目录存在
        if not self.prompts_dir.exists():
            logger.warning(f"技能定义目录不存在：{prompts_dir}")
            self.prompts_dir.mkdir(parents=True, exist_ok=True)

    def load_skill(self, skill_name: str) -> Optional[SkillDefinition]:
        """
        加载指定技能的定义。

        如果已缓存且未过期，直接返回缓存版本。
        如果启用了 auto_reload，会检查文件修改时间。

        Args:
            skill_name: 技能名称（不含.yaml 后缀）

        Returns:
            SkillDefinition 或 None（如果文件不存在）
        """
        # 规范化技能名称
        skill_name = skill_name.replace('.yaml', '')
        yaml_file = self.prompts_dir / f"{skill_name}.yaml"

        if not yaml_file.exists():
            logger.warning(f"技能定义文件不存在：{yaml_file}")
            return None

        # 检查缓存
        cached = self._cache.get(skill_name)
        if cached and not self._is_cache_expired(skill_name, cached):
            return cached[0]

        # 加载文件
        try:
            definition = self._load_from_file(yaml_file)
            if definition:
                mtime = yaml_file.stat().st_mtime
                self._cache[skill_name] = (definition, mtime)
                logger.debug(f"加载技能定义：{skill_name} (from {yaml_file})")
            return definition
        except Exception as e:
            logger.error(f"加载技能定义失败 {skill_name}: {e}")
            return None

    def load_all_skills(self) -> List[SkillDefinition]:
        """
        加载目录下所有技能定义。

        Returns:
            技能定义列表
        """
        skills = []
        for yaml_file in self.prompts_dir.glob("*.yaml"):
            skill_name = yaml_file.stem
            definition = self.load_skill(skill_name)
            if definition:
                skills.append(definition)

        logger.info(f"加载了 {len(skills)} 个技能定义")
        return skills

    def reload_skill(self, skill_name: str) -> Optional[SkillDefinition]:
        """
        强制重新加载技能定义（忽略缓存）。

        Args:
            skill_name: 技能名称

        Returns:
            SkillDefinition 或 None
        """
        skill_name = skill_name.replace('.yaml', '')
        yaml_file = self.prompts_dir / f"{skill_name}.yaml"

        if not yaml_file.exists():
            return None

        # 清除缓存
        self._cache.pop(skill_name, None)

        # 重新加载
        definition = self._load_from_file(yaml_file)
        if definition:
            mtime = yaml_file.stat().st_mtime
            self._cache[skill_name] = (definition, mtime)
            logger.info(f"强制重载技能定义：{skill_name}")

        return definition

    def clear_cache(self) -> None:
        """清除所有缓存。"""
        self._cache.clear()
        logger.info("已清除技能定义缓存")

    def _is_cache_expired(self, skill_name: str, cached: tuple) -> bool:
        """
        检查缓存是否过期。

        检查条件：
        1. 超过 cache_ttl 时间
        2. 文件被修改（mtime 变化）- 仅在 auto_reload=True 时检查
        """
        definition, cached_mtime = cached

        # 检查时间过期
        if time.time() - definition.load_time > self.cache_ttl:
            return True

        # 检查文件修改（仅在 auto_reload=True 时）
        if self.auto_reload:
            yaml_file = self.prompts_dir / f"{skill_name}.yaml"
            if yaml_file.exists():
                current_mtime = yaml_file.stat().st_mtime
                if current_mtime != cached_mtime:
                    logger.debug(f"检测到技能定义文件变更：{skill_name}")
                    return True

        return False

    def _load_from_file(self, yaml_file: Path) -> Optional[SkillDefinition]:
        """
        从 YAML 文件加载技能定义。

        Args:
            yaml_file: YAML 文件路径

        Returns:
            SkillDefinition 或 None
        """
        try:
            with open(yaml_file, 'r', encoding='utf-8') as f:
                data = yaml.safe_load(f)

            if not isinstance(data, dict):
                logger.error(f"无效的 YAML 格式：{yaml_file}")
                return None

            return SkillDefinition(data, str(yaml_file))

        except yaml.YAMLError as e:
            logger.error(f"YAML 解析错误 {yaml_file}: {e}")
            return None
        except Exception as e:
            logger.error(f"读取文件失败 {yaml_file}: {e}")
            return None


# 全局加载器实例（懒加载）
_loader: Optional[SkillDefinitionLoader] = None


def get_skill_loader(
    prompts_dir: Optional[str] = None,
    auto_reload: bool = True,
    cache_ttl: int = 60
) -> SkillDefinitionLoader:
    """
    获取全局技能定义加载器实例。

    Args:
        prompts_dir: YAML 定义目录（默认：app/agent/prompts/skills）
        auto_reload: 是否启用自动重载
        cache_ttl: 缓存有效期（秒）

    Returns:
        SkillDefinitionLoader 实例
    """
    global _loader

    if _loader is None:
        if prompts_dir is None:
            # 默认路径：相对于 bio-ai-service 根目录
            base_dir = Path(__file__).resolve().parent
            prompts_dir = str(base_dir / 'skills')
            logger.debug(f"使用默认技能定义目录：{prompts_dir}")

        _loader = SkillDefinitionLoader(
            prompts_dir=prompts_dir,
            auto_reload=auto_reload,
            cache_ttl=cache_ttl
        )
        logger.info(f"初始化技能定义加载器：{prompts_dir}")

    return _loader


# 便捷函数
def load_skill_definition(skill_name: str) -> Optional[SkillDefinition]:
    """便捷函数：加载指定技能定义。"""
    loader = get_skill_loader()
    return loader.load_skill(skill_name)


def load_all_skill_definitions() -> List[SkillDefinition]:
    """便捷函数：加载所有技能定义。"""
    loader = get_skill_loader()
    return loader.load_all_skills()
