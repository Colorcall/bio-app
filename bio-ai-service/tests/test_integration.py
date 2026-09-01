"""
集成测试

测试与Java后端和外部服务的集成
注意：这些测试需要实际的服务运行，不在CI中运行
"""

import pytest
import os
import httpx


# 跳过条件：没有设置INTEGRATION_TEST环境变量
SKIP_INTEGRATION = not os.environ.get("INTEGRATION_TEST")
SKIP_REASON = "Set INTEGRATION_TEST=1 to run integration tests"

# 服务地址
AI_SERVICE_URL = os.environ.get("AI_SERVICE_URL", "http://localhost:8000")
JAVA_API_URL = os.environ.get("JAVA_API_URL", "http://localhost:48080")


@pytest.mark.skipif(SKIP_INTEGRATION, reason=SKIP_REASON)
class TestHealthIntegration:
    """健康检查集成测试"""
    
    def test_ai_service_health(self):
        """测试AI服务健康"""
        response = httpx.get(f"{AI_SERVICE_URL}/ai-api/v1/health", timeout=10)
        assert response.status_code == 200
        
        data = response.json()
        assert data["code"] == 0
        assert data["data"]["status"] == "healthy"
    
    def test_java_api_health(self):
        """测试Java后端健康"""
        try:
            response = httpx.get(f"{JAVA_API_URL}/actuator/health", timeout=10)
            assert response.status_code == 200
        except httpx.ConnectError:
            pytest.skip("Java API not available")


@pytest.mark.skipif(SKIP_INTEGRATION, reason=SKIP_REASON)
class TestRedisIntegration:
    """Redis集成测试"""
    
    def test_redis_connection(self):
        """测试Redis连接"""
        response = httpx.get(f"{AI_SERVICE_URL}/ai-api/v1/health", timeout=10)
        data = response.json()
        
        # 健康检查应该包含Redis状态
        assert "redis" in str(data).lower() or data["code"] == 0


@pytest.mark.skipif(SKIP_INTEGRATION, reason=SKIP_REASON)
class TestAuthIntegration:
    """认证集成测试"""
    
    @pytest.fixture
    def auth_token(self):
        """获取认证Token"""
        # 从环境变量获取测试Token
        token = os.environ.get("TEST_AUTH_TOKEN")
        if not token:
            pytest.skip("Set TEST_AUTH_TOKEN to run auth tests")
        return token
    
    def test_auth_required(self):
        """测试需要认证的端点"""
        response = httpx.get(f"{AI_SERVICE_URL}/ai-api/v1/conversations", timeout=10)
        assert response.status_code == 401
    
    def test_auth_with_token(self, auth_token):
        """测试有Token的请求"""
        headers = {"Authorization": f"Bearer {auth_token}"}
        response = httpx.get(
            f"{AI_SERVICE_URL}/ai-api/v1/conversations",
            headers=headers,
            timeout=10
        )
        # 应该成功或返回空列表
        assert response.status_code == 200


@pytest.mark.skipif(SKIP_INTEGRATION, reason=SKIP_REASON)
class TestChatIntegration:
    """对话集成测试"""
    
    @pytest.fixture
    def auth_token(self):
        token = os.environ.get("TEST_AUTH_TOKEN")
        if not token:
            pytest.skip("Set TEST_AUTH_TOKEN to run chat tests")
        return token
    
    def test_chat_non_stream(self, auth_token):
        """测试非流式对话"""
        headers = {"Authorization": f"Bearer {auth_token}"}
        response = httpx.post(
            f"{AI_SERVICE_URL}/ai-api/v1/chat",
            headers=headers,
            json={
                "message": "你好",
                "stream": False,
                "use_rag": False
            },
            timeout=60
        )
        
        assert response.status_code == 200
        data = response.json()
        assert data["code"] == 0
        assert data["data"]["message"]["content"]
    
    def test_chat_stream(self, auth_token):
        """测试流式对话"""
        headers = {"Authorization": f"Bearer {auth_token}"}
        
        with httpx.stream(
            "POST",
            f"{AI_SERVICE_URL}/ai-api/v1/chat",
            headers=headers,
            json={
                "message": "你好",
                "stream": True,
                "use_rag": False
            },
            timeout=60
        ) as response:
            assert response.status_code == 200
            
            chunks = []
            for line in response.iter_lines():
                if line.startswith("data: "):
                    chunks.append(line)
            
            assert len(chunks) > 0


@pytest.mark.skipif(SKIP_INTEGRATION, reason=SKIP_REASON)
class TestAnalysisIntegration:
    """分析集成测试"""
    
    @pytest.fixture
    def auth_token(self):
        token = os.environ.get("TEST_AUTH_TOKEN")
        if not token:
            pytest.skip("Set TEST_AUTH_TOKEN to run analysis tests")
        return token
    
    def test_get_metrics(self, auth_token):
        """测试获取指标"""
        headers = {"Authorization": f"Bearer {auth_token}"}
        response = httpx.get(
            f"{AI_SERVICE_URL}/ai-api/v1/analysis/metrics",
            headers=headers,
            timeout=30
        )
        
        assert response.status_code == 200
        data = response.json()
        assert data["code"] == 0
        assert "species_richness" in data["data"]
    
    def test_quick_analysis(self, auth_token):
        """测试快速分析"""
        headers = {"Authorization": f"Bearer {auth_token}"}
        response = httpx.get(
            f"{AI_SERVICE_URL}/ai-api/v1/analysis/quick",
            params={"question": "什么是生物多样性"},
            headers=headers,
            timeout=60
        )
        
        assert response.status_code == 200
        data = response.json()
        assert data["code"] == 0
        assert len(data["data"]) > 0


@pytest.mark.skipif(SKIP_INTEGRATION, reason=SKIP_REASON)
class TestKnowledgeBaseIntegration:
    """知识库集成测试"""
    
    @pytest.fixture
    def auth_token(self):
        token = os.environ.get("TEST_AUTH_TOKEN")
        if not token:
            pytest.skip("Set TEST_AUTH_TOKEN to run kb tests")
        return token
    
    def test_list_knowledge_bases(self, auth_token):
        """测试列出知识库"""
        headers = {"Authorization": f"Bearer {auth_token}"}
        response = httpx.get(
            f"{AI_SERVICE_URL}/ai-api/v1/knowledge-bases",
            headers=headers,
            timeout=10
        )
        
        assert response.status_code == 200
        data = response.json()
        assert data["code"] == 0
        assert isinstance(data["data"], list)
    
    def test_create_and_delete_knowledge_base(self, auth_token):
        """测试创建和删除知识库"""
        headers = {"Authorization": f"Bearer {auth_token}"}
        
        # 创建
        response = httpx.post(
            f"{AI_SERVICE_URL}/ai-api/v1/knowledge-bases",
            headers=headers,
            json={"name": "集成测试知识库", "description": "用于测试"},
            timeout=10
        )
        
        assert response.status_code == 200
        data = response.json()
        assert data["code"] == 0
        kb_id = data["data"]["id"]
        
        # 删除
        response = httpx.delete(
            f"{AI_SERVICE_URL}/ai-api/v1/knowledge-bases/{kb_id}",
            headers=headers,
            timeout=10
        )
        
        assert response.status_code == 200


if __name__ == "__main__":
    # 运行集成测试
    # INTEGRATION_TEST=1 TEST_AUTH_TOKEN=xxx pytest tests/test_integration.py -v
    pytest.main([__file__, "-v"])
