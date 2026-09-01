"""
认证模块测试

测试OAuth2 Token验证、租户上下文等功能
"""

import pytest
from unittest.mock import MagicMock, patch
from datetime import datetime, timedelta
import json
import sys


# 在导入app之前Mock redis
mock_redis_client = MagicMock()
mock_redis_client.get.return_value = None
mock_redis_client.ping.return_value = True

mock_redis_module = MagicMock()
mock_redis_module.from_url.return_value = mock_redis_client
sys.modules['redis'] = mock_redis_module

from fastapi.testclient import TestClient
from app.main import app
from app.core.auth import _token_validator, get_token_validator


@pytest.fixture(autouse=True)
def reset_mock():
    """每个测试前重置Mock"""
    mock_redis_client.get.return_value = None
    mock_redis_client.ping.return_value = True
    yield


@pytest.fixture
def client():
    """创建测试客户端"""
    return TestClient(app)


@pytest.fixture
def valid_token_data():
    """有效的Token数据"""
    return {
        "id": 1,
        "accessToken": "test-valid-token-123",
        "userId": 1,
        "tenantId": 1,
        "userType": 1,
        "userInfo": {"nickname": "admin"},
        "scopes": ["user.read", "user.write"],
        "expiresTime": (datetime.now() + timedelta(hours=1)).strftime("%Y-%m-%dT%H:%M:%S"),
        "clientId": "default"
    }


@pytest.fixture
def expired_token_data():
    """过期的Token数据"""
    return {
        "id": 2,
        "accessToken": "test-expired-token-456",
        "userId": 1,
        "tenantId": 1,
        "userType": 1,
        "expiresTime": (datetime.now() - timedelta(hours=1)).strftime("%Y-%m-%dT%H:%M:%S"),
    }


class TestHealthEndpoint:
    """健康检查接口测试"""
    
    def test_health_check_success(self, client):
        """测试健康检查成功"""
        response = client.get("/ai-api/v1/health")
        assert response.status_code == 200
        
        data = response.json()
        assert data["code"] == 0
        assert data["data"]["status"] in ["healthy", "degraded"]
        assert data["data"]["service"] == "bio-ai-service"
    
    def test_health_check_redis_connected(self, client):
        """测试Redis连接状态"""
        mock_redis_client.ping.return_value = True
        
        response = client.get("/ai-api/v1/health")
        data = response.json()
        
        assert data["code"] == 0
        assert data["data"]["redis_connected"] == True


class TestAuthEndpoint:
    """认证接口测试"""
    
    def test_auth_without_token(self, client):
        """测试无Token访问"""
        response = client.get("/ai-api/v1/health/auth")
        assert response.status_code == 401
    
    def test_auth_with_invalid_token(self, client):
        """测试无效Token"""
        mock_redis_client.get.return_value = None
        
        response = client.get(
            "/ai-api/v1/health/auth",
            headers={"Authorization": "Bearer invalid-token"}
        )
        assert response.status_code == 401
    
    def test_auth_with_valid_token(self, client, valid_token_data):
        """测试有效Token"""
        mock_redis_client.get.return_value = json.dumps(valid_token_data)
        
        response = client.get(
            "/ai-api/v1/health/auth",
            headers={"Authorization": "Bearer test-valid-token-123"}
        )
        assert response.status_code == 200
        
        data = response.json()
        assert data["code"] == 0
        assert data["data"]["user_id"] == 1
        assert data["data"]["tenant_id"] == 1
    
    def test_auth_with_expired_token(self, client, expired_token_data):
        """测试过期Token"""
        mock_redis_client.get.return_value = json.dumps(expired_token_data)
        
        response = client.get(
            "/ai-api/v1/health/auth",
            headers={"Authorization": "Bearer test-expired-token-456"}
        )
        assert response.status_code == 401


class TestTenantEndpoint:
    """租户接口测试"""
    
    def test_tenant_context(self, client, valid_token_data):
        """测试租户上下文"""
        mock_redis_client.get.return_value = json.dumps(valid_token_data)
        
        response = client.get(
            "/ai-api/v1/health/tenant",
            headers={"Authorization": "Bearer test-valid-token-123"}
        )
        assert response.status_code == 200
        
        data = response.json()
        assert data["code"] == 0
        assert data["data"]["tenant_id"] == 1
    
    def test_tenant_from_header(self, client, valid_token_data):
        """测试从Header获取租户ID"""
        # Token中tenant_id为1，但Header中设置为2
        mock_redis_client.get.return_value = json.dumps(valid_token_data)
        
        response = client.get(
            "/ai-api/v1/health/tenant",
            headers={
                "Authorization": "Bearer test-valid-token-123",
                "tenant-id": "2"
            }
        )
        assert response.status_code == 200
        
        data = response.json()
        # Token优先级高于Header
        assert data["data"]["from_token"]["tenant_id"] == 1


class TestDatetimeParsing:
    """日期时间解析测试"""
    
    def test_parse_iso_format(self, client):
        """测试ISO格式日期解析"""
        token_data = {
            "userId": 1,
            "tenantId": 1,
            "expiresTime": "2099-12-31T23:59:59"
        }
        mock_redis_client.get.return_value = json.dumps(token_data)
        
        response = client.get(
            "/ai-api/v1/health/auth",
            headers={"Authorization": "Bearer test-token"}
        )
        assert response.status_code == 200
    
    def test_parse_array_format(self, client):
        """测试数组格式日期解析"""
        token_data = {
            "userId": 1,
            "tenantId": 1,
            "expiresTime": [2099, 12, 31, 23, 59, 59]
        }
        mock_redis_client.get.return_value = json.dumps(token_data)
        
        response = client.get(
            "/ai-api/v1/health/auth",
            headers={"Authorization": "Bearer test-token"}
        )
        assert response.status_code == 200


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
