"""
对话模块测试

测试RAG链、LLM、对话服务等功能
"""

import pytest
import asyncio
from unittest.mock import MagicMock, patch, AsyncMock
import sys
import json


# 在导入app之前Mock redis和qdrant
mock_redis_client = MagicMock()
mock_redis_client.get.return_value = None
mock_redis_client.ping.return_value = True

mock_redis_module = MagicMock()
mock_redis_module.from_url.return_value = mock_redis_client
sys.modules['redis'] = mock_redis_module


@pytest.fixture(autouse=True)
def reset_mock_redis():
    """每个测试前重置Mock"""
    mock_redis_client.get.return_value = None
    mock_redis_client.ping.return_value = True
    yield


@pytest.fixture
def valid_token_data():
    """有效的Token数据"""
    from datetime import datetime, timedelta
    return {
        "userId": 1,
        "tenantId": 1,
        "userType": 1,
        "expiresTime": (datetime.now() + timedelta(hours=1)).strftime("%Y-%m-%dT%H:%M:%S"),
    }


@pytest.fixture
def client():
    """创建测试客户端"""
    from fastapi.testclient import TestClient
    from app.main import app
    return TestClient(app)


@pytest.fixture
def auth_headers(valid_token_data):
    """认证请求头"""
    mock_redis_client.get.return_value = json.dumps(valid_token_data)
    return {"Authorization": "Bearer test-token"}


class TestMockLLM:
    """模拟LLM测试"""
    
    @pytest.mark.asyncio
    async def test_generate(self):
        """测试生成响应"""
        from app.rag.llm import MockLLM
        
        llm = MockLLM()
        messages = [{"role": "user", "content": "什么是生物多样性？"}]
        
        response = await llm.generate(messages)
        
        assert response.content
        assert response.model == "mock-model"
        assert response.usage
    
    @pytest.mark.asyncio
    async def test_generate_stream(self):
        """测试流式生成"""
        from app.rag.llm import MockLLM
        
        llm = MockLLM()
        messages = [{"role": "user", "content": "什么是生物多样性？"}]
        
        chunks = []
        async for chunk in llm.generate_stream(messages):
            chunks.append(chunk)
        
        assert len(chunks) > 0
        full_text = "".join(chunks)
        assert "生物多样性" in full_text or "模拟" in full_text


class TestLLMManager:
    """LLM管理器测试"""
    
    def test_init(self):
        """测试初始化"""
        from app.rag.llm import LLMManager
        
        manager = LLMManager()
        
        # 应该至少有mock LLM
        assert "mock" in manager._llms
        assert len(manager._priority) >= 1
    
    def test_get_llm(self):
        """测试获取LLM"""
        from app.rag.llm import LLMManager, MockLLM
        
        manager = LLMManager()
        llm = manager.get_llm("mock")
        
        assert isinstance(llm, MockLLM)
    
    @pytest.mark.asyncio
    async def test_generate_with_fallback(self):
        """测试带降级的生成"""
        from app.rag.llm import LLMManager
        
        manager = LLMManager()
        messages = [{"role": "user", "content": "测试消息"}]
        
        response = await manager.generate_with_fallback(messages)
        
        assert response.content


class TestRAGRetriever:
    """RAG检索器测试"""
    
    def test_format_context(self):
        """测试格式化上下文"""
        from app.rag.retriever import RAGRetriever, RetrievedContext
        
        retriever = RAGRetriever()
        
        contexts = [
            RetrievedContext(
                content="内容1",
                source="文件1.pdf",
                score=0.9,
                metadata={}
            ),
            RetrievedContext(
                content="内容2",
                source="文件2.pdf",
                score=0.8,
                metadata={}
            )
        ]
        
        formatted = retriever.format_context(contexts)
        
        assert "内容1" in formatted
        assert "内容2" in formatted
        assert "文件1.pdf" in formatted
    
    def test_get_sources(self):
        """测试获取来源"""
        from app.rag.retriever import RAGRetriever, RetrievedContext
        
        retriever = RAGRetriever()
        
        contexts = [
            RetrievedContext(
                content="一段很长的内容" * 50,
                source="test.pdf",
                score=0.9,
                metadata={"document_id": "doc1"}
            )
        ]
        
        sources = retriever.get_sources(contexts)
        
        assert len(sources) == 1
        assert sources[0]["filename"] == "test.pdf"
        assert sources[0]["score"] == 0.9
        # 内容预览应该被截断
        assert len(sources[0]["content_preview"]) <= 203  # 200 + "..."


class TestChatService:
    """对话服务测试"""
    
    def test_create_conversation(self):
        """测试创建会话"""
        from app.services.chat_service import ChatService
        
        service = ChatService()
        conv = service.create_conversation(
            title="测试会话",
            tenant_id=1,
            user_id=1
        )
        
        assert conv.id
        assert conv.title == "测试会话"
    
    def test_list_conversations(self):
        """测试列出会话"""
        from app.services.chat_service import ChatService
        
        service = ChatService()
        
        # 创建几个会话
        service.create_conversation(tenant_id=1, user_id=1)
        service.create_conversation(tenant_id=1, user_id=1)
        
        conversations = service.list_conversations(tenant_id=1, user_id=1)
        
        assert len(conversations) >= 2
    
    def test_get_conversation(self):
        """测试获取会话"""
        from app.services.chat_service import ChatService
        
        service = ChatService()
        created = service.create_conversation(tenant_id=1, user_id=1)
        
        retrieved = service.get_conversation(created.id, tenant_id=1)
        
        assert retrieved
        assert retrieved.id == created.id
    
    def test_delete_conversation(self):
        """测试删除会话"""
        from app.services.chat_service import ChatService
        
        service = ChatService()
        created = service.create_conversation(tenant_id=1, user_id=1)
        
        success = service.delete_conversation(created.id, tenant_id=1)
        assert success
        
        # 应该不存在了
        retrieved = service.get_conversation(created.id, tenant_id=1)
        assert retrieved is None


class TestChatAPI:
    """对话API测试"""
    
    def test_chat_without_auth(self, client):
        """测试无认证对话"""
        response = client.post(
            "/ai-api/v1/chat",
            json={"message": "测试消息", "stream": False}
        )
        assert response.status_code == 401
    
    def test_list_conversations(self, client, auth_headers):
        """测试列出会话"""
        response = client.get(
            "/ai-api/v1/conversations",
            headers=auth_headers
        )
        
        assert response.status_code == 200
        data = response.json()
        assert data["code"] == 0
        assert isinstance(data["data"], list)
    
    def test_create_conversation(self, client, auth_headers):
        """测试创建会话"""
        response = client.post(
            "/ai-api/v1/conversations?title=测试会话",
            headers=auth_headers
        )
        
        assert response.status_code == 200
        data = response.json()
        assert data["code"] == 0
        assert data["data"]["title"] == "测试会话"
    
    @pytest.mark.asyncio
    async def test_chat_non_stream(self, client, auth_headers):
        """测试非流式对话"""
        response = client.post(
            "/ai-api/v1/chat",
            json={
                "message": "什么是生物多样性？",
                "stream": False,
                "use_rag": False
            },
            headers=auth_headers
        )
        
        assert response.status_code == 200
        data = response.json()
        assert data["code"] == 0
        assert data["data"]["message"]["content"]


class TestStreamChunk:
    """流式响应块测试"""
    
    def test_delta_chunk(self):
        """测试delta类型块"""
        from app.models.chat import StreamChunk
        
        chunk = StreamChunk(type="delta", content="Hello")
        data = chunk.model_dump(exclude_none=True)
        
        assert data["type"] == "delta"
        assert data["content"] == "Hello"
    
    def test_source_chunk(self):
        """测试source类型块"""
        from app.models.chat import StreamChunk
        
        chunk = StreamChunk(
            type="source",
            source={"filename": "test.pdf", "score": 0.9}
        )
        data = chunk.model_dump(exclude_none=True)
        
        assert data["type"] == "source"
        assert data["source"]["filename"] == "test.pdf"


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
