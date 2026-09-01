"""
数据库服务 - API Key和模型配置持久化存储

使用MySQL数据库存储API Key和模型配置
"""

import json
import uuid
from typing import List, Optional, Dict, Any
from datetime import datetime
from contextlib import contextmanager

from sqlalchemy import create_engine, text
from sqlalchemy.engine import Engine

from app.core.config import settings
from app.core.logging import get_logger

logger = get_logger(__name__)

# 数据库连接配置
DB_URL = settings.bio_ai_db_url

_engine: Optional[Engine] = None


def get_db_engine() -> Engine:
    """获取数据库引擎"""
    global _engine
    if _engine is None:
        _engine = create_engine(
            DB_URL,
            pool_pre_ping=True,
            pool_size=5,
            max_overflow=10,
            pool_recycle=3600,
            connect_args={"connect_timeout": 3, "read_timeout": 5, "write_timeout": 5}
        )
    return _engine


@contextmanager
def get_connection():
    """获取数据库连接上下文"""
    engine = get_db_engine()
    conn = engine.connect()
    try:
        yield conn
        conn.commit()
    except Exception as e:
        conn.rollback()
        raise e
    finally:
        conn.close()


# ========== API Key 数据库操作 ==========

def db_get_api_keys(tenant_id: int) -> List[Dict[str, Any]]:
    """获取租户的所有API Key"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, provider, name, api_key, base_url, status, 
                   available_models, last_verified_at, create_time
            FROM bio_ai_api_key 
            WHERE tenant_id = :tenant_id AND deleted = 0
            ORDER BY create_time DESC
        """), {"tenant_id": tenant_id})
        
        rows = result.fetchall()
        keys = []
        for row in rows:
            available_models = []
            if row.available_models:
                try:
                    available_models = json.loads(row.available_models)
                except Exception as e:
                    logger.warning(f"Failed to parse available_models for key {row.id}: {e}")
            
            from app.core.crypto import get_cipher
            cipher = get_cipher()
            keys.append({
                "id": str(row.id),
                "tenant_id": row.tenant_id,
                "provider": row.provider,
                "name": row.name,
                "api_key": cipher.decrypt(row.api_key) if row.api_key else row.api_key,
                "base_url": row.base_url,
                "status": row.status,
                "available_models": available_models,
                "last_verified_at": row.last_verified_at,
                "created_at": row.create_time
            })
        return keys


def db_get_api_key(key_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
    """获取单个API Key"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, provider, name, api_key, base_url, status, 
                   available_models, last_verified_at, create_time
            FROM bio_ai_api_key 
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": int(key_id), "tenant_id": tenant_id})
        
        row = result.fetchone()
        if not row:
            return None
        
        available_models = []
        if row.available_models:
            try:
                available_models = json.loads(row.available_models)
            except Exception as e:
                logger.warning(f"Failed to parse available_models for key {row.id}: {e}")
        
        from app.core.crypto import get_cipher
        cipher = get_cipher()
        return {
            "id": str(row.id),
            "tenant_id": row.tenant_id,
            "provider": row.provider,
            "name": row.name,
            "api_key": cipher.decrypt(row.api_key) if row.api_key else row.api_key,
            "base_url": row.base_url,
            "status": row.status,
            "available_models": available_models,
            "last_verified_at": row.last_verified_at,
            "created_at": row.create_time
        }


def db_create_api_key(tenant_id: int, provider: str, name: str, api_key: str, base_url: Optional[str] = None) -> Dict[str, Any]:
    """创建API Key"""
    from app.core.crypto import get_cipher
    cipher = get_cipher()
    encrypted_key = cipher.encrypt(api_key)
    with get_connection() as conn:
        result = conn.execute(text("""
            INSERT INTO bio_ai_api_key (tenant_id, provider, name, api_key, base_url, status, create_time, update_time)
            VALUES (:tenant_id, :provider, :name, :api_key, :base_url, 'active', NOW(), NOW())
        """), {
            "tenant_id": tenant_id,
            "provider": provider,
            "name": name,
            "api_key": encrypted_key,
            "base_url": base_url
        })
        
        key_id = result.lastrowid
        logger.info(f"Created API Key: {key_id} for tenant {tenant_id}")
        
        return db_get_api_key(str(key_id), tenant_id)


def db_update_api_key(key_id: str, tenant_id: int, updates: Dict[str, Any]) -> Optional[Dict[str, Any]]:
    """更新API Key"""
    set_clauses = []
    params = {"id": int(key_id), "tenant_id": tenant_id}
    
    if "name" in updates and updates["name"]:
        set_clauses.append("name = :name")
        params["name"] = updates["name"]
    if "api_key" in updates and updates["api_key"]:
        from app.core.crypto import get_cipher
        cipher = get_cipher()
        set_clauses.append("api_key = :api_key")
        params["api_key"] = cipher.encrypt(updates["api_key"])
    if "base_url" in updates:
        set_clauses.append("base_url = :base_url")
        params["base_url"] = updates["base_url"]
    if "status" in updates:
        set_clauses.append("status = :status")
        params["status"] = updates["status"]
    if "available_models" in updates:
        set_clauses.append("available_models = :available_models")
        params["available_models"] = json.dumps(updates["available_models"]) if updates["available_models"] else None
    if "last_verified_at" in updates:
        set_clauses.append("last_verified_at = :last_verified_at")
        params["last_verified_at"] = updates["last_verified_at"]
    
    if not set_clauses:
        return db_get_api_key(key_id, tenant_id)
    
    set_clauses.append("update_time = NOW()")
    
    with get_connection() as conn:
        conn.execute(text(f"""
            UPDATE bio_ai_api_key 
            SET {', '.join(set_clauses)}
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), params)
    
    return db_get_api_key(key_id, tenant_id)


def db_delete_api_key(key_id: str, tenant_id: int) -> bool:
    """删除API Key (软删除)"""
    with get_connection() as conn:
        result = conn.execute(text("""
            UPDATE bio_ai_api_key 
            SET deleted = 1, update_time = NOW()
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": int(key_id), "tenant_id": tenant_id})
        
        return result.rowcount > 0


# ========== 模型配置 数据库操作 ==========

def db_get_model_config(model_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
    """获取模型配置"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, model_id, enabled, priority, temperature, max_tokens, config_json
            FROM bio_ai_model_config 
            WHERE model_id = :model_id AND tenant_id = :tenant_id AND deleted = 0
        """), {"model_id": model_id, "tenant_id": tenant_id})
        
        row = result.fetchone()
        if not row:
            return None
        
        config = {}
        if row.config_json:
            try:
                config = json.loads(row.config_json)
            except Exception as e:
                logger.warning(f"Failed to parse config_json for model {row.model_id}: {e}")
        
        return {
            "model_id": row.model_id,
            "enabled": bool(row.enabled),
            "priority": row.priority,
            "temperature": float(row.temperature) if row.temperature else 0.7,
            "max_tokens": row.max_tokens or 4096,
            "config": config
        }


def db_upsert_model_config(model_id: str, tenant_id: int, config: Dict[str, Any]) -> Dict[str, Any]:
    """创建或更新模型配置"""
    existing = db_get_model_config(model_id, tenant_id)
    
    with get_connection() as conn:
        if existing:
            # 更新
            set_clauses = ["update_time = NOW()"]
            params = {"model_id": model_id, "tenant_id": tenant_id}
            
            if "enabled" in config:
                set_clauses.append("enabled = :enabled")
                params["enabled"] = 1 if config["enabled"] else 0
            if "priority" in config:
                set_clauses.append("priority = :priority")
                params["priority"] = config["priority"]
            if "temperature" in config:
                set_clauses.append("temperature = :temperature")
                params["temperature"] = config["temperature"]
            if "max_tokens" in config:
                set_clauses.append("max_tokens = :max_tokens")
                params["max_tokens"] = config["max_tokens"]
            
            conn.execute(text(f"""
                UPDATE bio_ai_model_config 
                SET {', '.join(set_clauses)}
                WHERE model_id = :model_id AND tenant_id = :tenant_id AND deleted = 0
            """), params)
        else:
            # 创建
            conn.execute(text("""
                INSERT INTO bio_ai_model_config (tenant_id, model_id, enabled, priority, temperature, max_tokens, create_time, update_time)
                VALUES (:tenant_id, :model_id, :enabled, :priority, :temperature, :max_tokens, NOW(), NOW())
            """), {
                "tenant_id": tenant_id,
                "model_id": model_id,
                "enabled": 1 if config.get("enabled", True) else 0,
                "priority": config.get("priority", 0),
                "temperature": config.get("temperature", 0.7),
                "max_tokens": config.get("max_tokens", 4096)
            })
    
    return db_get_model_config(model_id, tenant_id) or {
        "model_id": model_id,
        "enabled": config.get("enabled", True),
        "priority": config.get("priority", 0),
        "temperature": config.get("temperature", 0.7),
        "max_tokens": config.get("max_tokens", 4096),
        "config": {}
    }


def db_get_all_model_configs(tenant_id: int) -> Dict[str, Dict[str, Any]]:
    """获取租户的所有模型配置"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT model_id, enabled, priority, temperature, max_tokens
            FROM bio_ai_model_config 
            WHERE tenant_id = :tenant_id AND deleted = 0
        """), {"tenant_id": tenant_id})
        
        configs = {}
        for row in result.fetchall():
            configs[row.model_id] = {
                "enabled": bool(row.enabled),
                "priority": row.priority,
                "temperature": float(row.temperature) if row.temperature else 0.7,
                "max_tokens": row.max_tokens or 4096
            }
        return configs


# ========== 会话管理 ==========

def db_create_conversation(
    conversation_id: str,
    tenant_id: int,
    user_id: int = None,
    title: str = "新对话",
    knowledge_base_id: str = None
) -> Dict[str, Any]:
    """创建会话"""
    with get_connection() as conn:
        conn.execute(text("""
            INSERT INTO bio_ai_conversation (id, tenant_id, user_id, title, knowledge_base_id, message_count, create_time, update_time)
            VALUES (:id, :tenant_id, :user_id, :title, :knowledge_base_id, 0, NOW(), NOW())
        """), {
            "id": conversation_id,
            "tenant_id": tenant_id,
            "user_id": user_id,
            "title": title,
            "knowledge_base_id": knowledge_base_id
        })
    
    return {
        "id": conversation_id,
        "tenant_id": tenant_id,
        "user_id": user_id,
        "title": title,
        "knowledge_base_id": knowledge_base_id,
        "message_count": 0
    }


def db_get_conversation(conversation_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
    """获取会话"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, user_id, title, knowledge_base_id, message_count, summary, create_time, update_time
            FROM bio_ai_conversation 
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": conversation_id, "tenant_id": tenant_id})
        
        row = result.fetchone()
        if not row:
            return None
        
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "user_id": row.user_id,
            "title": row.title,
            "knowledge_base_id": row.knowledge_base_id,
            "message_count": row.message_count,
            "summary": getattr(row, 'summary', None),
            "created_at": row.create_time,
            "updated_at": row.update_time
        }


def db_list_conversations(tenant_id: int, user_id: int = None) -> List[Dict[str, Any]]:
    """列出会话"""
    with get_connection() as conn:
        if user_id:
            result = conn.execute(text("""
                SELECT id, tenant_id, user_id, title, knowledge_base_id, message_count, create_time, update_time
                FROM bio_ai_conversation 
                WHERE tenant_id = :tenant_id AND user_id = :user_id AND deleted = 0
                ORDER BY update_time DESC
            """), {"tenant_id": tenant_id, "user_id": user_id})
        else:
            result = conn.execute(text("""
                SELECT id, tenant_id, user_id, title, knowledge_base_id, message_count, create_time, update_time
                FROM bio_ai_conversation 
                WHERE tenant_id = :tenant_id AND deleted = 0
                ORDER BY update_time DESC
            """), {"tenant_id": tenant_id})
        
        conversations = []
        for row in result.fetchall():
            conversations.append({
                "id": row.id,
                "tenant_id": row.tenant_id,
                "user_id": row.user_id,
                "title": row.title,
                "knowledge_base_id": row.knowledge_base_id,
                "message_count": row.message_count,
                "created_at": row.create_time,
                "updated_at": row.update_time
            })
        return conversations


def db_update_conversation(conversation_id: str, tenant_id: int, updates: Dict[str, Any]) -> bool:
    """更新会话"""
    set_clauses = ["update_time = NOW()"]
    params = {"id": conversation_id, "tenant_id": tenant_id}
    
    if "title" in updates:
        set_clauses.append("title = :title")
        params["title"] = updates["title"]
    if "message_count" in updates:
        set_clauses.append("message_count = :message_count")
        params["message_count"] = updates["message_count"]
    if "summary" in updates:
        set_clauses.append("summary = :summary")
        params["summary"] = updates["summary"]
    
    with get_connection() as conn:
        result = conn.execute(text(f"""
            UPDATE bio_ai_conversation 
            SET {', '.join(set_clauses)}
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), params)
        return result.rowcount > 0


def db_delete_conversation(conversation_id: str, tenant_id: int) -> bool:
    """删除会话(软删除)"""
    with get_connection() as conn:
        result = conn.execute(text("""
            UPDATE bio_ai_conversation SET deleted = 1, update_time = NOW()
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": conversation_id, "tenant_id": tenant_id})
        
        # 同时删除消息
        conn.execute(text("""
            UPDATE bio_ai_message SET deleted = 1
            WHERE conversation_id = :conversation_id AND tenant_id = :tenant_id
        """), {"conversation_id": conversation_id, "tenant_id": tenant_id})
        
        return result.rowcount > 0


# ========== 消息管理 ==========

def db_add_message(
    conversation_id: str,
    tenant_id: int,
    role: str,
    content: str,
    metadata: Dict[str, Any] = None
) -> int:
    """添加消息"""
    import json
    
    with get_connection() as conn:
        result = conn.execute(text("""
            INSERT INTO bio_ai_message (tenant_id, conversation_id, role, content, metadata, create_time)
            VALUES (:tenant_id, :conversation_id, :role, :content, :metadata, NOW())
        """), {
            "tenant_id": tenant_id,
            "conversation_id": conversation_id,
            "role": role,
            "content": content,
            "metadata": json.dumps(metadata, ensure_ascii=False) if metadata else None
        })
        
        # 更新会话消息计数和标题
        conn.execute(text("""
            UPDATE bio_ai_conversation 
            SET message_count = message_count + 1, update_time = NOW()
            WHERE id = :conversation_id AND tenant_id = :tenant_id
        """), {"conversation_id": conversation_id, "tenant_id": tenant_id})
        
        return result.lastrowid


def db_get_messages(conversation_id: str, tenant_id: int) -> List[Dict[str, Any]]:
    """获取会话消息"""
    import json
    
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, role, content, metadata, create_time
            FROM bio_ai_message 
            WHERE conversation_id = :conversation_id AND tenant_id = :tenant_id AND deleted = 0
            ORDER BY create_time ASC
        """), {"conversation_id": conversation_id, "tenant_id": tenant_id})
        
        messages = []
        for row in result.fetchall():
            metadata = None
            if row.metadata:
                try:
                    metadata = json.loads(row.metadata) if isinstance(row.metadata, str) else row.metadata
                except Exception as e:
                    logger.warning(f"Failed to parse message metadata for msg {row.id}: {e}")
            
            messages.append({
                "id": row.id,
                "role": row.role,
                "content": row.content,
                "metadata": metadata,
                "created_at": row.create_time
            })
        return messages


def db_update_conversation_title(conversation_id: str, tenant_id: int, title: str) -> bool:
    """更新会话标题"""
    with get_connection() as conn:
        result = conn.execute(text("""
            UPDATE bio_ai_conversation 
            SET title = :title, update_time = NOW()
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": conversation_id, "tenant_id": tenant_id, "title": title})
        return result.rowcount > 0


# ========== 知识库管理 ==========

def db_create_knowledge_base(
    kb_id: str,
    tenant_id: int,
    name: str,
    description: str = None,
    created_by: int = None,
    embedding_model: str = None,
) -> Dict[str, Any]:
    """创建知识库"""
    with get_connection() as conn:
        conn.execute(text("""
            INSERT INTO bio_ai_knowledge_base (id, tenant_id, name, description, created_by, embedding_model, document_count, chunk_count, create_time, update_time)
            VALUES (:id, :tenant_id, :name, :description, :created_by, :embedding_model, 0, 0, NOW(), NOW())
        """), {
            "id": kb_id,
            "tenant_id": tenant_id,
            "name": name,
            "description": description,
            "created_by": created_by,
            "embedding_model": embedding_model,
        })
    
    return {
        "id": kb_id,
        "tenant_id": tenant_id,
        "name": name,
        "description": description,
        "embedding_model": embedding_model,
        "document_count": 0,
        "chunk_count": 0
    }


def db_get_knowledge_base(kb_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
    """获取知识库"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, name, description, embedding_model, document_count, chunk_count, created_by, create_time, update_time
            FROM bio_ai_knowledge_base 
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": kb_id, "tenant_id": tenant_id})
        
        row = result.fetchone()
        if not row:
            return None
        
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "name": row.name,
            "description": row.description,
            "embedding_model": getattr(row, 'embedding_model', None),
            "document_count": row.document_count,
            "chunk_count": row.chunk_count,
            "created_by": row.created_by,
            "created_at": row.create_time,
            "updated_at": row.update_time
        }


def db_list_knowledge_bases(tenant_id: int) -> List[Dict[str, Any]]:
    """列出知识库"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, name, description, embedding_model, document_count, chunk_count, created_by, create_time, update_time
            FROM bio_ai_knowledge_base 
            WHERE tenant_id = :tenant_id AND deleted = 0
            ORDER BY create_time DESC
        """), {"tenant_id": tenant_id})
        
        kbs = []
        for row in result.fetchall():
            kbs.append({
                "id": row.id,
                "tenant_id": row.tenant_id,
                "name": row.name,
                "description": row.description,
                "embedding_model": getattr(row, 'embedding_model', None),
                "document_count": row.document_count,
                "chunk_count": row.chunk_count,
                "created_by": row.created_by,
                "created_at": row.create_time,
                "updated_at": row.update_time
            })
        return kbs


def db_update_knowledge_base(kb_id: str, tenant_id: int, updates: Dict[str, Any]) -> bool:
    """更新知识库"""
    set_clauses = ["update_time = NOW()"]
    params = {"id": kb_id, "tenant_id": tenant_id}
    
    if "name" in updates:
        set_clauses.append("name = :name")
        params["name"] = updates["name"]
    if "description" in updates:
        set_clauses.append("description = :description")
        params["description"] = updates["description"]
    if "document_count" in updates:
        set_clauses.append("document_count = :document_count")
        params["document_count"] = updates["document_count"]
    if "chunk_count" in updates:
        set_clauses.append("chunk_count = :chunk_count")
        params["chunk_count"] = updates["chunk_count"]
    if "embedding_model" in updates:
        set_clauses.append("embedding_model = :embedding_model")
        params["embedding_model"] = updates["embedding_model"]
    
    with get_connection() as conn:
        result = conn.execute(text(f"""
            UPDATE bio_ai_knowledge_base 
            SET {', '.join(set_clauses)}
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), params)
        return result.rowcount > 0


def db_delete_knowledge_base(kb_id: str, tenant_id: int) -> bool:
    """删除知识库(软删除)"""
    with get_connection() as conn:
        result = conn.execute(text("""
            UPDATE bio_ai_knowledge_base SET deleted = 1, update_time = NOW()
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": kb_id, "tenant_id": tenant_id})
        
        # 同时删除文档
        conn.execute(text("""
            UPDATE bio_ai_document SET deleted = 1
            WHERE knowledge_base_id = :kb_id AND tenant_id = :tenant_id
        """), {"kb_id": kb_id, "tenant_id": tenant_id})
        
        return result.rowcount > 0


# ========== 文档管理 ==========

def db_create_document(
    doc_id: str,
    tenant_id: int,
    knowledge_base_id: str,
    filename: str,
    file_type: str,
    file_size: int,
    file_path: str = None,
    created_by: int = None
) -> Dict[str, Any]:
    """创建文档记录"""
    with get_connection() as conn:
        conn.execute(text("""
            INSERT INTO bio_ai_document (id, tenant_id, knowledge_base_id, filename, file_type, file_size, file_path, status, chunk_count, created_by, create_time)
            VALUES (:id, :tenant_id, :kb_id, :filename, :file_type, :file_size, :file_path, 'pending', 0, :created_by, NOW())
        """), {
            "id": doc_id,
            "tenant_id": tenant_id,
            "kb_id": knowledge_base_id,
            "filename": filename,
            "file_type": file_type,
            "file_size": file_size,
            "file_path": file_path,
            "created_by": created_by
        })
    
    return {
        "id": doc_id,
        "knowledge_base_id": knowledge_base_id,
        "filename": filename,
        "file_type": file_type,
        "file_size": file_size,
        "status": "pending",
        "chunk_count": 0
    }


def db_get_document(doc_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
    """获取文档"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, knowledge_base_id, filename, file_type, file_size, file_path, status, chunk_count, error_message, create_time, processed_at
            FROM bio_ai_document 
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": doc_id, "tenant_id": tenant_id})
        
        row = result.fetchone()
        if not row:
            return None
        
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "knowledge_base_id": row.knowledge_base_id,
            "filename": row.filename,
            "file_type": row.file_type,
            "file_size": row.file_size,
            "file_path": row.file_path,
            "status": row.status,
            "chunk_count": row.chunk_count,
            "error_message": row.error_message,
            "created_at": row.create_time,
            "processed_at": row.processed_at
        }


def db_list_documents(knowledge_base_id: str, tenant_id: int) -> List[Dict[str, Any]]:
    """列出知识库文档"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, knowledge_base_id, filename, file_type, file_size, file_path, status, chunk_count, error_message, create_time, processed_at
            FROM bio_ai_document 
            WHERE knowledge_base_id = :kb_id AND tenant_id = :tenant_id AND deleted = 0
            ORDER BY create_time DESC
        """), {"kb_id": knowledge_base_id, "tenant_id": tenant_id})
        
        docs = []
        for row in result.fetchall():
            docs.append({
                "id": row.id,
                "knowledge_base_id": row.knowledge_base_id,
                "filename": row.filename,
                "file_type": row.file_type,
                "file_size": row.file_size,
                "file_path": row.file_path,
                "status": row.status,
                "chunk_count": row.chunk_count,
                "error_message": row.error_message,
                "created_at": row.create_time,
                "processed_at": row.processed_at
            })
        return docs


def db_update_document(doc_id: str, tenant_id: int, updates: Dict[str, Any]) -> bool:
    """更新文档"""
    set_clauses = []
    params = {"id": doc_id, "tenant_id": tenant_id}
    
    if "status" in updates:
        set_clauses.append("status = :status")
        params["status"] = updates["status"]
    if "chunk_count" in updates:
        set_clauses.append("chunk_count = :chunk_count")
        params["chunk_count"] = updates["chunk_count"]
    if "error_message" in updates:
        set_clauses.append("error_message = :error_message")
        params["error_message"] = updates["error_message"]
    if "processed_at" in updates:
        set_clauses.append("processed_at = :processed_at")
        params["processed_at"] = updates["processed_at"]
    
    if not set_clauses:
        return False
    
    with get_connection() as conn:
        result = conn.execute(text(f"""
            UPDATE bio_ai_document 
            SET {', '.join(set_clauses)}
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), params)
        return result.rowcount > 0


def db_delete_document(doc_id: str, tenant_id: int) -> bool:
    """删除文档(软删除)"""
    with get_connection() as conn:
        result = conn.execute(text("""
            UPDATE bio_ai_document SET deleted = 1
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": doc_id, "tenant_id": tenant_id})
        return result.rowcount > 0


# ============== 数据源相关 ==============

def db_create_datasource(
    ds_id: str,
    tenant_id: int,
    name: str,
    ds_type: str,
    host: str,
    port: int,
    database: str,
    username: str,
    password: str = None,
    description: str = None,
    status: str = "disconnected",
    table_count: int = 0
) -> bool:
    """创建数据源"""
    with get_connection() as conn:
        result = conn.execute(text("""
            INSERT INTO bio_ai_datasource 
            (id, tenant_id, name, type, host, port, database_name, username, password, description, status, table_count)
            VALUES (:id, :tenant_id, :name, :type, :host, :port, :database_name, :username, :password, :description, :status, :table_count)
        """), {
            "id": ds_id,
            "tenant_id": tenant_id,
            "name": name,
            "type": ds_type,
            "host": host,
            "port": port,
            "database_name": database,
            "username": username,
            "password": password,
            "description": description,
            "status": status,
            "table_count": table_count
        })
        return result.rowcount > 0


def db_count_audit_logs(
    tenant_id: int,
    user_id: int = None,
    action: str = None,
    status: str = None,
    resource: str = None,
    from_time: Any = None,
    to_time: Any = None,
) -> int:
    """统计审计日志数量（tenant 隔离）"""
    where_clauses = ["tenant_id = :tenant_id", "deleted = 0"]
    params: Dict[str, Any] = {"tenant_id": tenant_id}

    if user_id is not None:
        where_clauses.append("user_id = :user_id")
        params["user_id"] = user_id
    if action:
        where_clauses.append("action = :action")
        params["action"] = action
    if status:
        where_clauses.append("status = :status")
        params["status"] = status
    if resource:
        where_clauses.append("resource = :resource")
        params["resource"] = resource
    if from_time is not None:
        where_clauses.append("create_time >= :from_time")
        params["from_time"] = from_time
    if to_time is not None:
        where_clauses.append("create_time <= :to_time")
        params["to_time"] = to_time

    with get_connection() as conn:
        result = conn.execute(text(f"""
            SELECT COUNT(1) AS cnt
            FROM bio_ai_audit_log
            WHERE {' AND '.join(where_clauses)}
        """), params)
        row = result.fetchone()
        return int(row.cnt) if row else 0


def db_list_audit_logs(
    tenant_id: int,
    user_id: int = None,
    action: str = None,
    status: str = None,
    resource: str = None,
    from_time: Any = None,
    to_time: Any = None,
    limit: int = 50,
    offset: int = 0,
) -> List[Dict[str, Any]]:
    """分页查询审计日志（tenant 隔离）"""
    where_clauses = ["tenant_id = :tenant_id", "deleted = 0"]
    params: Dict[str, Any] = {
        "tenant_id": tenant_id,
        "limit": int(limit),
        "offset": int(offset),
    }

    if user_id is not None:
        where_clauses.append("user_id = :user_id")
        params["user_id"] = user_id
    if action:
        where_clauses.append("action = :action")
        params["action"] = action
    if status:
        where_clauses.append("status = :status")
        params["status"] = status
    if resource:
        where_clauses.append("resource = :resource")
        params["resource"] = resource
    if from_time is not None:
        where_clauses.append("create_time >= :from_time")
        params["from_time"] = from_time
    if to_time is not None:
        where_clauses.append("create_time <= :to_time")
        params["to_time"] = to_time

    with get_connection() as conn:
        result = conn.execute(text(f"""
            SELECT
              id, tenant_id, user_id, action, status, resource, request_summary,
              response_time_ms, row_count, error_message, metadata_json, create_time
            FROM bio_ai_audit_log
            WHERE {' AND '.join(where_clauses)}
            ORDER BY create_time DESC
            LIMIT :limit OFFSET :offset
        """), params)

        rows = []
        for row in result.fetchall():
            metadata = None
            if getattr(row, "metadata_json", None):
                try:
                    metadata = json.loads(row.metadata_json)
                except Exception:
                    metadata = None

            rows.append({
                "id": str(row.id),
                "tenant_id": row.tenant_id,
                "user_id": row.user_id,
                "action": row.action,
                "status": row.status,
                "resource": row.resource,
                "request_summary": row.request_summary,
                "response_time_ms": row.response_time_ms,
                "row_count": row.row_count,
                "error_message": row.error_message,
                "metadata": metadata,
                "created_at": row.create_time,
            })
        return rows


def db_list_all_datasources() -> List[Dict]:
    """获取所有租户的数据源（仅租户1调用）"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, name, type, host, port, database_name, username,
                   description, status, table_count, last_connected_at, create_time, update_time
            FROM bio_ai_datasource
            WHERE deleted = 0
            ORDER BY tenant_id, create_time DESC
        """))
        rows = result.fetchall()
        return [{
            "id": row[0],
            "tenant_id": row[1],
            "name": row[2],
            "type": row[3],
            "host": row[4],
            "port": row[5],
            "database": row[6],
            "username": row[7],
            "description": row[8],
            "status": row[9],
            "table_count": row[10],
            "last_connected_at": row[11],
            "created_at": row[12],
            "updated_at": row[13]
        } for row in rows]


def db_get_datasource(ds_id: str, tenant_id: int) -> Optional[Dict]:
    """获取数据源"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, name, type, host, port, database_name, username, password,
                   description, status, table_count, last_connected_at, create_time, update_time
            FROM bio_ai_datasource
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": ds_id, "tenant_id": tenant_id})
        row = result.fetchone()
        if row:
            return {
                "id": row[0],
                "tenant_id": row[1],
                "name": row[2],
                "type": row[3],
                "host": row[4],
                "port": row[5],
                "database": row[6],
                "username": row[7],
                "password": row[8],
                "description": row[9],
                "status": row[10],
                "table_count": row[11],
                "last_connected_at": row[12],
                "created_at": row[13],
                "updated_at": row[14]
            }
        return None


def db_list_datasources(tenant_id: int) -> List[Dict]:
    """获取租户的所有数据源"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, name, type, host, port, database_name, username,
                   description, status, table_count, last_connected_at, create_time, update_time
            FROM bio_ai_datasource
            WHERE tenant_id = :tenant_id AND deleted = 0
            ORDER BY create_time DESC
        """), {"tenant_id": tenant_id})
        rows = result.fetchall()
        return [{
            "id": row[0],
            "tenant_id": row[1],
            "name": row[2],
            "type": row[3],
            "host": row[4],
            "port": row[5],
            "database": row[6],
            "username": row[7],
            "description": row[8],
            "status": row[9],
            "table_count": row[10],
            "last_connected_at": row[11],
            "created_at": row[12],
            "updated_at": row[13]
        } for row in rows]


def db_update_datasource(ds_id: str, tenant_id: int, **kwargs) -> bool:
    """更新数据源"""
    if not kwargs:
        return True
    
    field_mapping = {
        "name": "name",
        "type": "type",
        "host": "host",
        "port": "port",
        "database": "database_name",
        "username": "username",
        "password": "password",
        "description": "description",
        "status": "status",
        "table_count": "table_count",
        "last_connected_at": "last_connected_at"
    }
    
    set_clauses = []
    params = {"id": ds_id, "tenant_id": tenant_id}
    
    for key, value in kwargs.items():
        if key in field_mapping and value is not None:
            db_field = field_mapping[key]
            set_clauses.append(f"{db_field} = :{key}")
            params[key] = value
    
    if not set_clauses:
        return True
    
    with get_connection() as conn:
        result = conn.execute(text(f"""
            UPDATE bio_ai_datasource 
            SET {', '.join(set_clauses)}
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), params)
        return result.rowcount > 0


def db_delete_datasource(ds_id: str, tenant_id: int) -> bool:
    """删除数据源(软删除)"""
    with get_connection() as conn:
        result = conn.execute(text("""
            UPDATE bio_ai_datasource SET deleted = 1
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": ds_id, "tenant_id": tenant_id})
        return result.rowcount > 0


# ============== 查询历史相关 ==============

def db_save_query_history(
    tenant_id: int,
    user_id: int,
    datasource_id: str,
    natural_query: str,
    generated_sql: str = None,
    execution_result: str = None,
    row_count: int = None,
    execution_time_ms: int = None,
    status: str = "success",
    error_message: str = None
) -> int:
    """保存查询历史"""
    with get_connection() as conn:
        result = conn.execute(text("""
            INSERT INTO bio_ai_query_history 
            (tenant_id, user_id, datasource_id, natural_query, generated_sql, execution_result, 
             row_count, execution_time_ms, status, error_message, create_time)
            VALUES (:tenant_id, :user_id, :datasource_id, :natural_query, :generated_sql, :execution_result,
                    :row_count, :execution_time_ms, :status, :error_message, NOW())
        """), {
            "tenant_id": tenant_id,
            "user_id": user_id,
            "datasource_id": datasource_id,
            "natural_query": natural_query,
            "generated_sql": generated_sql,
            "execution_result": execution_result,
            "row_count": row_count,
            "execution_time_ms": execution_time_ms,
            "status": status,
            "error_message": error_message
        })
        return result.lastrowid


def db_list_query_history(
    tenant_id: int,
    user_id: int = None,
    datasource_id: str = None,
    limit: int = 50,
    offset: int = 0
) -> List[Dict[str, Any]]:
    """获取查询历史列表"""
    params = {"tenant_id": tenant_id, "limit": limit, "offset": offset}
    
    where_clauses = ["tenant_id = :tenant_id", "deleted = 0"]
    if user_id:
        where_clauses.append("user_id = :user_id")
        params["user_id"] = user_id
    if datasource_id:
        where_clauses.append("datasource_id = :datasource_id")
        params["datasource_id"] = datasource_id
    
    with get_connection() as conn:
        result = conn.execute(text(f"""
            SELECT id, tenant_id, user_id, datasource_id, natural_query, generated_sql, 
                   execution_result, row_count, execution_time_ms, status, error_message, 
                   feedback, create_time
            FROM bio_ai_query_history 
            WHERE {' AND '.join(where_clauses)}
            ORDER BY create_time DESC
            LIMIT :limit OFFSET :offset
        """), params)
        
        histories = []
        for row in result.fetchall():
            histories.append({
                "id": row.id,
                "tenant_id": row.tenant_id,
                "user_id": row.user_id,
                "datasource_id": row.datasource_id,
                "natural_query": row.natural_query,
                "generated_sql": row.generated_sql,
                "execution_result": row.execution_result,
                "row_count": row.row_count,
                "execution_time_ms": row.execution_time_ms,
                "status": row.status,
                "error_message": row.error_message,
                "feedback": row.feedback,
                "created_at": row.create_time
            })
        return histories


def db_update_query_feedback(history_id: int, tenant_id: int, feedback: int) -> bool:
    """更新查询反馈 (1=好, -1=差)"""
    with get_connection() as conn:
        result = conn.execute(text("""
            UPDATE bio_ai_query_history 
            SET feedback = :feedback
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": history_id, "tenant_id": tenant_id, "feedback": feedback})
        return result.rowcount > 0


def db_delete_query_history(history_id: int, tenant_id: int) -> bool:
    """删除查询历史(软删除)"""
    with get_connection() as conn:
        result = conn.execute(text("""
            UPDATE bio_ai_query_history SET deleted = 1
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": history_id, "tenant_id": tenant_id})
        return result.rowcount > 0


# ============== Audit Log（Phase 5） ==============

def db_ensure_audit_log_table() -> None:
    """确保 bio_ai_audit_log 表存在（best-effort）"""
    with get_connection() as conn:
        conn.execute(text("""
            CREATE TABLE IF NOT EXISTS bio_ai_audit_log (
              id VARCHAR(32) NOT NULL,
              tenant_id BIGINT NOT NULL,
              user_id BIGINT NOT NULL,
              action VARCHAR(64) NOT NULL,
              status VARCHAR(16) NOT NULL,
              resource VARCHAR(128) NULL,
              request_summary VARCHAR(200) NULL,
              response_time_ms INT NOT NULL DEFAULT 0,
              row_count INT NULL,
              error_message VARCHAR(500) NULL,
              metadata_json LONGTEXT NULL,
              create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
              deleted TINYINT NOT NULL DEFAULT 0,
              PRIMARY KEY (id),
              KEY idx_tenant_time (tenant_id, create_time),
              KEY idx_tenant_action (tenant_id, action, create_time),
              KEY idx_tenant_user (tenant_id, user_id, create_time)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
        """))


def db_save_audit_log(
    audit_id: str,
    tenant_id: int,
    user_id: int,
    action: str,
    status: str,
    resource: str = None,
    request_summary: str = None,
    response_time_ms: int = 0,
    row_count: int = None,
    error_message: str = None,
    metadata: Dict[str, Any] = None,
) -> bool:
    """保存审计日志（best-effort）"""
    metadata_json = None
    if metadata is not None:
        try:
            metadata_json = json.dumps(metadata, ensure_ascii=False, default=str)
        except Exception:
            metadata_json = None

    with get_connection() as conn:
        result = conn.execute(text("""
            INSERT INTO bio_ai_audit_log
            (id, tenant_id, user_id, action, status, resource, request_summary, response_time_ms, row_count, error_message, metadata_json, create_time, deleted)
            VALUES
            (:id, :tenant_id, :user_id, :action, :status, :resource, :request_summary, :response_time_ms, :row_count, :error_message, :metadata_json, NOW(), 0)
        """), {
            "id": audit_id,
            "tenant_id": tenant_id,
            "user_id": user_id,
            "action": action,
            "status": status,
            "resource": resource,
            "request_summary": request_summary[:200] if request_summary else None,
            "response_time_ms": int(response_time_ms or 0),
            "row_count": row_count,
            "error_message": error_message[:500] if error_message else None,
            "metadata_json": metadata_json,
        })
        return result.rowcount > 0


# ============== Job 任务系统（Phase 2） ==============

def db_ensure_job_table() -> None:
    """确保 bio_ai_job 表存在（best-effort）"""
    with get_connection() as conn:
        conn.execute(text("""
            CREATE TABLE IF NOT EXISTS bio_ai_job (
              id VARCHAR(36) NOT NULL,
              tenant_id BIGINT NOT NULL,
              type VARCHAR(64) NOT NULL,
              status VARCHAR(16) NOT NULL,
              progress INT NOT NULL DEFAULT 0,
              payload LONGTEXT NULL,
              result LONGTEXT NULL,
              error VARCHAR(500) NULL,
              created_by BIGINT NULL,
              idempotency_key VARCHAR(128) NULL,
              create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
              update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
              deleted TINYINT NOT NULL DEFAULT 0,
              PRIMARY KEY (id),
              KEY idx_tenant_time (tenant_id, create_time),
              KEY idx_tenant_type_status (tenant_id, type, status),
              UNIQUE KEY uk_tenant_idem (tenant_id, idempotency_key)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
        """))

def db_create_job(
    tenant_id: int,
    job_type: str,
    payload: Dict[str, Any],
    created_by: int = None,
    idempotency_key: str = None,
) -> Dict[str, Any]:
    """创建 Job"""
    job_id = str(uuid.uuid4())
    with get_connection() as conn:
        conn.execute(text("""
            INSERT INTO bio_ai_job
            (id, tenant_id, type, status, progress, payload, result, error, created_by, idempotency_key, create_time, update_time, deleted)
            VALUES
            (:id, :tenant_id, :type, 'pending', 0, :payload, NULL, NULL, :created_by, :idempotency_key, NOW(), NOW(), 0)
        """), {
            "id": job_id,
            "tenant_id": tenant_id,
            "type": job_type,
            "payload": json.dumps(payload, ensure_ascii=False) if payload is not None else "{}",
            "created_by": created_by,
            "idempotency_key": idempotency_key,
        })

    return db_get_job(job_id, tenant_id) or {
        "id": job_id,
        "tenant_id": tenant_id,
        "type": job_type,
        "status": "pending",
        "progress": 0,
        "payload": payload or {},
    }


def db_get_job(job_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
    """获取 Job"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, type, status, progress, payload, result, error, create_time, update_time
            FROM bio_ai_job
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": job_id, "tenant_id": tenant_id})
        row = result.fetchone()
        if not row:
            return None

        def _load_json(value: Any) -> Any:
            if value is None:
                return None
            if isinstance(value, (dict, list)):
                return value
            if isinstance(value, str) and value:
                try:
                    return json.loads(value)
                except Exception:
                    return None
            return None

        return {
            "id": str(row.id),
            "tenant_id": row.tenant_id,
            "type": row.type,
            "status": row.status,
            "progress": row.progress,
            "payload": _load_json(row.payload) or {},
            "result": _load_json(row.result),
            "error": row.error,
            "created_at": row.create_time,
            "updated_at": row.update_time,
        }


def db_get_job_any(job_id: str) -> Optional[Dict[str, Any]]:
    """获取 Job（不做 tenant 过滤，仅供 worker 内部使用）"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, type, status, progress, payload, result, error, create_time, update_time
            FROM bio_ai_job
            WHERE id = :id AND deleted = 0
        """), {"id": job_id})
        row = result.fetchone()
        if not row:
            return None

        def _load_json(value: Any) -> Any:
            if value is None:
                return None
            if isinstance(value, (dict, list)):
                return value
            if isinstance(value, str) and value:
                try:
                    return json.loads(value)
                except Exception:
                    return None
            return None

        return {
            "id": str(row.id),
            "tenant_id": row.tenant_id,
            "type": row.type,
            "status": row.status,
            "progress": row.progress,
            "payload": _load_json(row.payload) or {},
            "result": _load_json(row.result),
            "error": row.error,
            "created_at": row.create_time,
            "updated_at": row.update_time,
        }


def db_get_job_by_idempotency_key(tenant_id: int, idempotency_key: str) -> Optional[Dict[str, Any]]:
    """通过幂等 Key 获取 Job"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id
            FROM bio_ai_job
            WHERE tenant_id = :tenant_id AND idempotency_key = :idempotency_key AND deleted = 0
            ORDER BY create_time DESC
            LIMIT 1
        """), {"tenant_id": tenant_id, "idempotency_key": idempotency_key})
        row = result.fetchone()
        if not row:
            return None
        return db_get_job(str(row.id), tenant_id)


def db_list_jobs(
    tenant_id: int,
    job_type: str = None,
    status: str = None,
    limit: int = 50,
    offset: int = 0,
) -> List[Dict[str, Any]]:
    """列出 Job"""
    params: Dict[str, Any] = {"tenant_id": tenant_id, "limit": limit, "offset": offset}
    where_clauses = ["tenant_id = :tenant_id", "deleted = 0"]
    if job_type:
        where_clauses.append("type = :type")
        params["type"] = job_type
    if status:
        where_clauses.append("status = :status")
        params["status"] = status

    with get_connection() as conn:
        result = conn.execute(text(f"""
            SELECT id, tenant_id, type, status, progress, payload, result, error, create_time, update_time
            FROM bio_ai_job
            WHERE {' AND '.join(where_clauses)}
            ORDER BY create_time DESC
            LIMIT :limit OFFSET :offset
        """), params)
        jobs = []
        for row in result.fetchall():
            jobs.append({
                "id": str(row.id),
                "tenant_id": row.tenant_id,
                "type": row.type,
                "status": row.status,
                "progress": row.progress,
                "payload": json.loads(row.payload) if row.payload else {},
                "result": json.loads(row.result) if row.result else None,
                "error": row.error,
                "created_at": row.create_time,
                "updated_at": row.update_time,
            })
        return jobs


def db_count_jobs(
    tenant_id: int,
    job_type: str = None,
    status: str = None,
) -> int:
    """统计 Job 数量"""
    params: Dict[str, Any] = {"tenant_id": tenant_id}
    where_clauses = ["tenant_id = :tenant_id", "deleted = 0"]
    if job_type:
        where_clauses.append("type = :type")
        params["type"] = job_type
    if status:
        where_clauses.append("status = :status")
        params["status"] = status

    with get_connection() as conn:
        result = conn.execute(text(f"""
            SELECT COUNT(1)
            FROM bio_ai_job
            WHERE {' AND '.join(where_clauses)}
        """), params)
        row = result.fetchone()
        return int(row[0]) if row else 0


def db_update_job(job_id: str, tenant_id: int, updates: Dict[str, Any]) -> bool:
    """更新 Job"""
    if not updates:
        return False

    set_clauses = []
    params: Dict[str, Any] = {"id": job_id, "tenant_id": tenant_id}

    if "status" in updates and updates["status"] is not None:
        set_clauses.append("status = :status")
        params["status"] = updates["status"]
    if "progress" in updates and updates["progress"] is not None:
        set_clauses.append("progress = :progress")
        params["progress"] = int(updates["progress"])
    if "payload" in updates and updates["payload"] is not None:
        set_clauses.append("payload = :payload")
        params["payload"] = json.dumps(updates["payload"], ensure_ascii=False)
    if "result" in updates:
        set_clauses.append("result = :result")
        params["result"] = json.dumps(updates["result"], ensure_ascii=False) if updates["result"] is not None else None
    if "error" in updates:
        set_clauses.append("error = :error")
        params["error"] = updates["error"]

    if not set_clauses:
        return False

    set_clauses.append("update_time = NOW()")

    with get_connection() as conn:
        result = conn.execute(text(f"""
            UPDATE bio_ai_job
            SET {', '.join(set_clauses)}
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), params)
        return result.rowcount > 0


def db_cancel_job(job_id: str, tenant_id: int) -> bool:
    """取消 Job（best-effort）"""
    with get_connection() as conn:
        result = conn.execute(text("""
            UPDATE bio_ai_job
            SET status = 'canceled', update_time = NOW()
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
              AND status IN ('pending', 'running')
        """), {"id": job_id, "tenant_id": tenant_id})
        return result.rowcount > 0


def db_retry_job(job_id: str, tenant_id: int) -> bool:
    """重试 Job（将状态重置为 pending）"""
    with get_connection() as conn:
        result = conn.execute(text("""
            UPDATE bio_ai_job
            SET status = 'pending', progress = 0, result = NULL, error = NULL, update_time = NOW()
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
              AND status IN ('failed', 'canceled')
        """), {"id": job_id, "tenant_id": tenant_id})
        return result.rowcount > 0


# ============== 租户数据库用户管理 (Tenant DB User) ==============

def db_ensure_tenant_db_user_table() -> None:
    """确保 bio_ai_tenant_db_user 表存在"""
    with get_connection() as conn:
        conn.execute(text("""
            CREATE TABLE IF NOT EXISTS bio_ai_tenant_db_user (
              id BIGINT NOT NULL AUTO_INCREMENT,
              tenant_id BIGINT NOT NULL,
              db_username VARCHAR(64) NOT NULL COMMENT '数据库用户名',
              db_password_encrypted VARCHAR(512) NOT NULL COMMENT '加密后的数据库密码',
              db_host VARCHAR(255) NOT NULL DEFAULT '%' COMMENT '允许连接的主机',
              privileges VARCHAR(255) NOT NULL DEFAULT 'SELECT,INSERT,UPDATE,DELETE' COMMENT '权限列表',
              status VARCHAR(16) NOT NULL DEFAULT 'active' COMMENT 'active/disabled',
              created_by BIGINT NULL COMMENT '创建者用户ID',
              create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
              update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
              deleted TINYINT NOT NULL DEFAULT 0,
              PRIMARY KEY (id),
              UNIQUE KEY uk_tenant_username (tenant_id, db_username, deleted),
              KEY idx_tenant (tenant_id)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户数据库用户表';
        """))


def db_create_tenant_db_user(
    tenant_id: int,
    db_username: str,
    db_password: str,
    db_host: str = "%",
    privileges: str = "SELECT,INSERT,UPDATE,DELETE",
    created_by: int = None
) -> Dict[str, Any]:
    """创建租户数据库用户记录"""
    from app.core.crypto import get_cipher
    cipher = get_cipher()
    encrypted_password = cipher.encrypt(db_password)
    
    with get_connection() as conn:
        result = conn.execute(text("""
            INSERT INTO bio_ai_tenant_db_user 
            (tenant_id, db_username, db_password_encrypted, db_host, privileges, status, created_by, create_time, update_time)
            VALUES (:tenant_id, :db_username, :db_password_encrypted, :db_host, :privileges, 'active', :created_by, NOW(), NOW())
        """), {
            "tenant_id": tenant_id,
            "db_username": db_username,
            "db_password_encrypted": encrypted_password,
            "db_host": db_host,
            "privileges": privileges,
            "created_by": created_by
        })
        user_id = result.lastrowid
        
    return db_get_tenant_db_user(user_id, tenant_id)


def db_get_tenant_db_user(user_id: int, tenant_id: int) -> Optional[Dict[str, Any]]:
    """获取单个租户数据库用户"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, db_username, db_password_encrypted, db_host, privileges, status, created_by, create_time, update_time
            FROM bio_ai_tenant_db_user 
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": user_id, "tenant_id": tenant_id})
        
        row = result.fetchone()
        if not row:
            return None
        
        from app.core.crypto import get_cipher
        cipher = get_cipher()
        
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "db_username": row.db_username,
            "db_password": cipher.decrypt(row.db_password_encrypted) if row.db_password_encrypted else None,
            "db_host": row.db_host,
            "privileges": row.privileges,
            "status": row.status,
            "created_by": row.created_by,
            "created_at": row.create_time,
            "updated_at": row.update_time
        }


def db_get_tenant_db_user_by_username(tenant_id: int, db_username: str) -> Optional[Dict[str, Any]]:
    """通过用户名获取租户数据库用户"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, db_username, db_password_encrypted, db_host, privileges, status, created_by, create_time, update_time
            FROM bio_ai_tenant_db_user 
            WHERE tenant_id = :tenant_id AND db_username = :db_username AND deleted = 0
        """), {"tenant_id": tenant_id, "db_username": db_username})
        
        row = result.fetchone()
        if not row:
            return None
        
        from app.core.crypto import get_cipher
        cipher = get_cipher()
        
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "db_username": row.db_username,
            "db_password": cipher.decrypt(row.db_password_encrypted) if row.db_password_encrypted else None,
            "db_host": row.db_host,
            "privileges": row.privileges,
            "status": row.status,
            "created_by": row.created_by,
            "created_at": row.create_time,
            "updated_at": row.update_time
        }


def db_list_tenant_db_users(tenant_id: int) -> List[Dict[str, Any]]:
    """获取租户的所有数据库用户"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT id, tenant_id, db_username, db_host, privileges, status, created_by, create_time, update_time
            FROM bio_ai_tenant_db_user 
            WHERE tenant_id = :tenant_id AND deleted = 0
            ORDER BY create_time DESC
        """), {"tenant_id": tenant_id})
        
        users = []
        for row in result.fetchall():
            users.append({
                "id": row.id,
                "tenant_id": row.tenant_id,
                "db_username": row.db_username,
                "db_host": row.db_host,
                "privileges": row.privileges,
                "status": row.status,
                "created_by": row.created_by,
                "created_at": row.create_time,
                "updated_at": row.update_time
            })
        return users


def db_update_tenant_db_user(
    user_id: int,
    tenant_id: int,
    updates: Dict[str, Any]
) -> Optional[Dict[str, Any]]:
    """更新租户数据库用户"""
    set_clauses = []
    params = {"id": user_id, "tenant_id": tenant_id}
    
    if "db_password" in updates and updates["db_password"]:
        from app.core.crypto import get_cipher
        cipher = get_cipher()
        set_clauses.append("db_password_encrypted = :db_password_encrypted")
        params["db_password_encrypted"] = cipher.encrypt(updates["db_password"])
    if "db_host" in updates:
        set_clauses.append("db_host = :db_host")
        params["db_host"] = updates["db_host"]
    if "privileges" in updates:
        set_clauses.append("privileges = :privileges")
        params["privileges"] = updates["privileges"]
    if "status" in updates:
        set_clauses.append("status = :status")
        params["status"] = updates["status"]
    
    if not set_clauses:
        return db_get_tenant_db_user(user_id, tenant_id)
    
    set_clauses.append("update_time = NOW()")
    
    with get_connection() as conn:
        conn.execute(text(f"""
            UPDATE bio_ai_tenant_db_user 
            SET {', '.join(set_clauses)}
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), params)
    
    return db_get_tenant_db_user(user_id, tenant_id)


def db_delete_tenant_db_user(user_id: int, tenant_id: int) -> bool:
    """删除租户数据库用户（软删除）"""
    with get_connection() as conn:
        result = conn.execute(text("""
            UPDATE bio_ai_tenant_db_user 
            SET deleted = 1, update_time = NOW()
            WHERE id = :id AND tenant_id = :tenant_id AND deleted = 0
        """), {"id": user_id, "tenant_id": tenant_id})
        return result.rowcount > 0
