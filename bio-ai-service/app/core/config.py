"""
配置管理模块

从环境变量加载配置，支持 .env 文件
"""

import os
from typing import Optional
from pydantic_settings import BaseSettings
from functools import lru_cache


class Settings(BaseSettings):
    """应用配置"""

    # 服务配置
    service_host: str = "0.0.0.0"
    service_port: int = 8000
    debug: bool = False

    # Redis (OAuth2 Token验证)
    # 支持 REDIS_URL 或 OAUTH_REDIS_URL 环境变量
    oauth_redis_url: str = "redis://host.docker.internal:6379/0"

    # Java后端
    java_api_base: str = "http://host.docker.internal:48080"

    # Qdrant
    qdrant_host: str = "qdrant"
    qdrant_port: int = 6333

    # Bio AI 元数据存储库（用于 bio_ai_* 表）
    bio_ai_db_url: str = "mysql+pymysql://root:145780@host.docker.internal:3306/ruoyi_vue_pro?charset=utf8mb4"

    # LLM
    deepseek_api_key: Optional[str] = None
    deepseek_api_base: str = "https://api.deepseek.com"
    qwen_api_key: Optional[str] = None

    # 嵌入模型
    embedding_model: str = "BAAI/bge-small-zh-v1.5"
    hf_endpoint: Optional[str] = None  # Hugging Face 镜像地址

    # 日志
    log_level: str = "INFO"

    # 限流
    rate_limit: int = 60  # requests/minute

    # 文件上传
    max_upload_size: int = 100  # MB
    allowed_extensions: list = [".pdf", ".docx", ".doc", ".xlsx", ".xls", ".txt", ".md"]

    # 知识库 - 分块配置
    chunk_size: int = 256  # 每个块的目标大小（字符数），中文建议256-512
    chunk_overlap: int = 64  # 块之间的重叠大小，建议chunk_size的20-25%
    min_chunk_size: int = 50  # 最小块大小，小于此值会合并

    # 知识库 - 嵌入配置
    embedding_batch_size: int = 16  # 嵌入批处理大小
    embedding_max_workers: int = 4  # 并行嵌入工作线程数

    # 知识库 - 搜索配置
    search_top_k: int = 10  # 默认返回结果数
    search_score_threshold: float = 0.0  # 默认分数阈值（0.0表示不过滤，cosine相似度可为负）
    search_rerank: bool = False  # 是否启用重排序
    search_hybrid: bool = False  # 是否启用混合检索 BM25+Vector (Phase C)

    # ====== Feature Flags (P4: 回滚策略) ======
    enable_dept_permission: bool = True  # 启用部门权限注入
    enable_bi_analyze: bool = True  # 启用BI分析输出
    enable_schema_linking: bool = True  # 启用Schema Linking
    enable_model_routing: bool = True  # 启用模型路由
    enable_structured_output: bool = True  # 启用结构化输出 (Phase B)
    enable_otel: bool = False  # 启用 OpenTelemetry (Phase 4.8)

    # ====== Wiki Module Feature Flags ======
    wiki_enabled: bool = True  # 总开关：启用Wiki子模块
    wiki_auto_ingest_on_document_process: bool = False  # 文档处理时自动触发Wiki摄入
    wiki_auto_ingest_analysis_results: bool = False  # 分析结果自动生成Wiki页面
    wiki_enrich_analysis: bool = False  # 分析时注入Wiki上下文
    wiki_enrich_reports: bool = False  # 报告生成时注入Wiki叙事内容
    wiki_max_pages_per_source: int = 10  # 单次摄入最大生成页面数
    wiki_default_max_pages: int = 5  # 查询默认返回页面数
    wiki_stale_page_days: int = 90  # 页面过期天数
    wiki_lint_cron: str = "0 2 * * *"  # 定时维护Cron表达式

    # B2: Permission fallback policy when permission service is unavailable
    # Options: "admin" (allow all, dev mode), "deny" (reject query), "skip_dept_only" (keep tenant filter, skip dept)
    permission_fallback_mode: str = "skip_dept_only"

    # Schema Linking 配置
    schema_link_top_k: int = 10  # 最多选择的表数量
    schema_link_fallback_tables: int = 15  # 回退时最大表数量

    # Schema Linking（Phase 5B）- LLM 精炼
    enable_schema_link_llm_refine: bool = False  # 是否启用 LLM 精炼筛表
    schema_link_candidate_k: int = 20  # LLM 精炼前的候选表数量

    # 租户约束
    enforce_tenant_header: bool = True  # 是否强制要求请求携带 tenant-id
    default_tenant_id: int = 1  # 默认租户ID（仅当enforce_tenant_header=False时使用）
    strict_tenant_mode: bool = False  # 严格模式：未认证请求拒绝而非使用默认租户
    enforce_tenant_db_user: bool = False  # 是否强制数据源使用租户专属数据库用户

    # CORS 配置
    cors_allow_origins: Optional[str] = None  # 逗号分隔的允许来源列表

    # SQL 配置
    sql_max_rows: int = 1000  # SQL执行最大返回行数（增大以支持完整数据导出）
    sql_timeout_seconds: int = 30  # SQL执行超时时间
    sql_tenant_exempt_tables: list[str] = [
        "bio_classification",
        "bio_kingdom",
        "bio_phylum",
        "bio_class",
        "bio_order",
        "bio_family",
        "bio_genus",
    ]  # 共享分类字典表，不注入租户过滤

    # 启动检查
    startup_check: bool = True  # 是否在启动时执行依赖检查（Docker环境可设为false）

    class Config:
        env_file = ".env"
        env_file_encoding = "utf-8"
        case_sensitive = False


@lru_cache()
def get_settings() -> Settings:
    """获取配置单例"""
    return Settings()


# 全局配置实例
settings = get_settings()
