"""Initial bio_ai_* tables including workflow_definition and report

Revision ID: 001
Revises: None
Create Date: 2026-02-24

Phase 1.6: Baseline migration covering all ORM models.
Existing tables use CREATE TABLE IF NOT EXISTS so this is safe to run
against databases that already have them.
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "001"
down_revision: Union[str, None] = None
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    # --- bio_ai_api_key (already exists via CREATE TABLE IF NOT EXISTS) ---
    op.create_table(
        "bio_ai_api_key",
        sa.Column("id", sa.BigInteger, primary_key=True, autoincrement=True),
        sa.Column("tenant_id", sa.BigInteger, nullable=False, index=True),
        sa.Column("provider", sa.String(64), nullable=False),
        sa.Column("name", sa.String(128), nullable=False),
        sa.Column("api_key", sa.String(512), nullable=False),
        sa.Column("base_url", sa.String(256), nullable=True),
        sa.Column("status", sa.String(16), nullable=False, server_default="active"),
        sa.Column("available_models", sa.Text, nullable=True),
        sa.Column("last_verified_at", sa.DateTime, nullable=True),
        sa.Column("create_time", sa.DateTime, nullable=False),
        sa.Column("update_time", sa.DateTime, nullable=True),
        sa.Column("deleted", sa.SmallInteger, nullable=False, server_default="0"),
        if_not_exists=True,
    )

    # --- bio_ai_model_config ---
    op.create_table(
        "bio_ai_model_config",
        sa.Column("id", sa.BigInteger, primary_key=True, autoincrement=True),
        sa.Column("tenant_id", sa.BigInteger, nullable=False, index=True),
        sa.Column("model_id", sa.String(128), nullable=False),
        sa.Column("enabled", sa.SmallInteger, nullable=False, server_default="1"),
        sa.Column("priority", sa.Integer, nullable=False, server_default="0"),
        sa.Column("temperature", sa.Float, nullable=True),
        sa.Column("max_tokens", sa.Integer, nullable=True),
        sa.Column("config_json", sa.Text, nullable=True),
        sa.Column("create_time", sa.DateTime, nullable=False),
        sa.Column("update_time", sa.DateTime, nullable=True),
        sa.Column("deleted", sa.SmallInteger, nullable=False, server_default="0"),
        if_not_exists=True,
    )

    # --- bio_ai_conversation ---
    op.create_table(
        "bio_ai_conversation",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("tenant_id", sa.BigInteger, nullable=False, index=True),
        sa.Column("user_id", sa.BigInteger, nullable=True),
        sa.Column("title", sa.String(256), nullable=False, server_default="新对话"),
        sa.Column("knowledge_base_id", sa.String(36), nullable=True),
        sa.Column("message_count", sa.Integer, nullable=False, server_default="0"),
        sa.Column("summary", sa.Text, nullable=True),
        sa.Column("create_time", sa.DateTime, nullable=False),
        sa.Column("update_time", sa.DateTime, nullable=True),
        sa.Column("deleted", sa.SmallInteger, nullable=False, server_default="0"),
        if_not_exists=True,
    )

    # --- bio_ai_message ---
    op.create_table(
        "bio_ai_message",
        sa.Column("id", sa.BigInteger, primary_key=True, autoincrement=True),
        sa.Column("tenant_id", sa.BigInteger, nullable=False, index=True),
        sa.Column("conversation_id", sa.String(36), nullable=False, index=True),
        sa.Column("role", sa.String(16), nullable=False),
        sa.Column("content", sa.Text, nullable=False),
        sa.Column("metadata", sa.Text, nullable=True),
        sa.Column("create_time", sa.DateTime, nullable=True),
        sa.Column("deleted", sa.SmallInteger, nullable=False, server_default="0"),
        if_not_exists=True,
    )

    # --- bio_ai_knowledge_base ---
    op.create_table(
        "bio_ai_knowledge_base",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("tenant_id", sa.BigInteger, nullable=False, index=True),
        sa.Column("name", sa.String(256), nullable=False),
        sa.Column("description", sa.Text, nullable=True),
        sa.Column("document_count", sa.Integer, nullable=False, server_default="0"),
        sa.Column("chunk_count", sa.Integer, nullable=False, server_default="0"),
        sa.Column("created_by", sa.BigInteger, nullable=True),
        sa.Column("create_time", sa.DateTime, nullable=False),
        sa.Column("update_time", sa.DateTime, nullable=True),
        sa.Column("deleted", sa.SmallInteger, nullable=False, server_default="0"),
        if_not_exists=True,
    )

    # --- bio_ai_document ---
    op.create_table(
        "bio_ai_document",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("tenant_id", sa.BigInteger, nullable=False, index=True),
        sa.Column("knowledge_base_id", sa.String(36), nullable=False, index=True),
        sa.Column("filename", sa.String(512), nullable=False),
        sa.Column("file_type", sa.String(32), nullable=False),
        sa.Column("file_size", sa.BigInteger, nullable=False, server_default="0"),
        sa.Column("file_path", sa.String(1024), nullable=True),
        sa.Column("status", sa.String(16), nullable=False, server_default="pending"),
        sa.Column("chunk_count", sa.Integer, nullable=False, server_default="0"),
        sa.Column("error_message", sa.Text, nullable=True),
        sa.Column("created_by", sa.BigInteger, nullable=True),
        sa.Column("create_time", sa.DateTime, nullable=True),
        sa.Column("processed_at", sa.DateTime, nullable=True),
        sa.Column("deleted", sa.SmallInteger, nullable=False, server_default="0"),
        if_not_exists=True,
    )

    # --- bio_ai_datasource ---
    op.create_table(
        "bio_ai_datasource",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("tenant_id", sa.BigInteger, nullable=False, index=True),
        sa.Column("name", sa.String(256), nullable=False),
        sa.Column("type", sa.String(32), nullable=False),
        sa.Column("host", sa.String(256), nullable=False),
        sa.Column("port", sa.Integer, nullable=False),
        sa.Column("database_name", sa.String(256), nullable=False),
        sa.Column("username", sa.String(128), nullable=False),
        sa.Column("password", sa.String(512), nullable=True),
        sa.Column("description", sa.Text, nullable=True),
        sa.Column("status", sa.String(16), nullable=False, server_default="disconnected"),
        sa.Column("table_count", sa.Integer, nullable=False, server_default="0"),
        sa.Column("last_connected_at", sa.DateTime, nullable=True),
        sa.Column("create_time", sa.DateTime, nullable=False),
        sa.Column("update_time", sa.DateTime, nullable=True),
        sa.Column("deleted", sa.SmallInteger, nullable=False, server_default="0"),
        if_not_exists=True,
    )

    # --- bio_ai_query_history ---
    op.create_table(
        "bio_ai_query_history",
        sa.Column("id", sa.BigInteger, primary_key=True, autoincrement=True),
        sa.Column("tenant_id", sa.BigInteger, nullable=False, index=True),
        sa.Column("user_id", sa.BigInteger, nullable=True),
        sa.Column("datasource_id", sa.String(36), nullable=True),
        sa.Column("natural_query", sa.Text, nullable=False),
        sa.Column("generated_sql", sa.Text, nullable=True),
        sa.Column("execution_result", sa.Text, nullable=True),
        sa.Column("row_count", sa.Integer, nullable=True),
        sa.Column("execution_time_ms", sa.Integer, nullable=True),
        sa.Column("status", sa.String(16), nullable=False, server_default="success"),
        sa.Column("error_message", sa.Text, nullable=True),
        sa.Column("feedback", sa.SmallInteger, nullable=True),
        sa.Column("create_time", sa.DateTime, nullable=True),
        sa.Column("deleted", sa.SmallInteger, nullable=False, server_default="0"),
        if_not_exists=True,
    )

    # --- bio_ai_audit_log ---
    op.create_table(
        "bio_ai_audit_log",
        sa.Column("id", sa.String(32), primary_key=True),
        sa.Column("tenant_id", sa.BigInteger, nullable=False, index=True),
        sa.Column("user_id", sa.BigInteger, nullable=False),
        sa.Column("action", sa.String(64), nullable=False),
        sa.Column("status", sa.String(16), nullable=False),
        sa.Column("resource", sa.String(128), nullable=True),
        sa.Column("request_summary", sa.String(200), nullable=True),
        sa.Column("response_time_ms", sa.Integer, nullable=False, server_default="0"),
        sa.Column("row_count", sa.Integer, nullable=True),
        sa.Column("error_message", sa.String(500), nullable=True),
        sa.Column("metadata_json", sa.Text, nullable=True),
        sa.Column("create_time", sa.DateTime, nullable=True),
        sa.Column("deleted", sa.SmallInteger, nullable=False, server_default="0"),
        if_not_exists=True,
    )

    # --- bio_ai_job ---
    op.create_table(
        "bio_ai_job",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("tenant_id", sa.BigInteger, nullable=False, index=True),
        sa.Column("type", sa.String(64), nullable=False),
        sa.Column("status", sa.String(16), nullable=False, server_default="pending"),
        sa.Column("progress", sa.Integer, nullable=False, server_default="0"),
        sa.Column("payload", sa.Text, nullable=True),
        sa.Column("result", sa.Text, nullable=True),
        sa.Column("error", sa.String(500), nullable=True),
        sa.Column("created_by", sa.BigInteger, nullable=True),
        sa.Column("idempotency_key", sa.String(128), nullable=True, unique=True),
        sa.Column("create_time", sa.DateTime, nullable=False),
        sa.Column("update_time", sa.DateTime, nullable=True),
        sa.Column("deleted", sa.SmallInteger, nullable=False, server_default="0"),
        if_not_exists=True,
    )

    # --- NEW: bio_ai_workflow_definition (Phase 1.7) ---
    op.create_table(
        "bio_ai_workflow_definition",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("tenant_id", sa.BigInteger, nullable=False, index=True),
        sa.Column("name", sa.String(100), nullable=False),
        sa.Column("description", sa.String(500), nullable=True),
        sa.Column("nodes_json", sa.Text, nullable=True),
        sa.Column("edges_json", sa.Text, nullable=True),
        sa.Column("input_schema_json", sa.Text, nullable=True),
        sa.Column("output_schema_json", sa.Text, nullable=True),
        sa.Column("status", sa.String(16), nullable=False, server_default="draft"),
        sa.Column("version", sa.Integer, nullable=False, server_default="1"),
        sa.Column("execution_count", sa.Integer, nullable=False, server_default="0"),
        sa.Column("success_count", sa.Integer, nullable=False, server_default="0"),
        sa.Column("create_time", sa.DateTime, nullable=False),
        sa.Column("update_time", sa.DateTime, nullable=True),
        sa.Column("deleted", sa.SmallInteger, nullable=False, server_default="0"),
        if_not_exists=True,
    )

    # --- NEW: bio_ai_report (Phase 1.8) ---
    op.create_table(
        "bio_ai_report",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("tenant_id", sa.BigInteger, nullable=False, index=True),
        sa.Column("user_id", sa.BigInteger, nullable=True),
        sa.Column("title", sa.String(256), nullable=False),
        sa.Column("analysis_type", sa.String(64), nullable=True),
        sa.Column("status", sa.String(16), nullable=False, server_default="pending"),
        sa.Column("output_format", sa.String(16), nullable=True),
        sa.Column("request_json", sa.Text, nullable=True),
        sa.Column("result_json", sa.Text, nullable=True),
        sa.Column("html_content", sa.Text, nullable=True),
        sa.Column("file_path", sa.String(1024), nullable=True),
        sa.Column("error_message", sa.Text, nullable=True),
        sa.Column("create_time", sa.DateTime, nullable=True),
        sa.Column("completed_at", sa.DateTime, nullable=True),
        sa.Column("deleted", sa.SmallInteger, nullable=False, server_default="0"),
        if_not_exists=True,
    )


def downgrade() -> None:
    op.drop_table("bio_ai_report")
    op.drop_table("bio_ai_workflow_definition")
    op.drop_table("bio_ai_job")
    op.drop_table("bio_ai_audit_log")
    op.drop_table("bio_ai_query_history")
    op.drop_table("bio_ai_datasource")
    op.drop_table("bio_ai_document")
    op.drop_table("bio_ai_knowledge_base")
    op.drop_table("bio_ai_message")
    op.drop_table("bio_ai_conversation")
    op.drop_table("bio_ai_model_config")
    op.drop_table("bio_ai_api_key")
