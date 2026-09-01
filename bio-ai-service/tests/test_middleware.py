"""
中间件测试

测试限流、日志、指标等中间件功能
"""

import pytest
import time
from unittest.mock import MagicMock, patch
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


@pytest.fixture
def client():
    """创建测试客户端"""
    return TestClient(app)


class TestRequestLogging:
    """请求日志测试"""
    
    def test_trace_id_in_response(self, client):
        """测试响应中包含追踪ID"""
        response = client.get("/ai-api/v1/health")
        assert "X-Trace-ID" in response.headers
        assert len(response.headers["X-Trace-ID"]) == 8
    
    def test_custom_trace_id(self, client):
        """测试自定义追踪ID"""
        custom_trace_id = "test1234"
        response = client.get(
            "/ai-api/v1/health",
            headers={"X-Trace-ID": custom_trace_id}
        )
        assert response.headers["X-Trace-ID"] == custom_trace_id


class TestRateLimiting:
    """限流测试"""
    
    def test_rate_limit_headers(self, client):
        """测试限流响应头"""
        response = client.get("/ai-api/v1/health/auth")
        
        # 即使认证失败也应该有限流头
        assert "X-RateLimit-Limit" in response.headers
        assert "X-RateLimit-Remaining" in response.headers
        assert "X-RateLimit-Reset" in response.headers
    
    def test_health_endpoint_not_rate_limited(self, client):
        """测试健康检查端点不受限流"""
        # 健康检查端点应该跳过限流
        for _ in range(100):
            response = client.get("/ai-api/v1/health")
            assert response.status_code == 200


class TestPrometheusMetrics:
    """Prometheus指标测试"""
    
    def test_metrics_endpoint(self, client):
        """测试指标端点"""
        response = client.get("/ai-api/v1/metrics")
        assert response.status_code == 200
        assert "text/plain" in response.headers["content-type"]
    
    def test_request_metrics_recorded(self, client):
        """测试请求指标被记录"""
        # 先发送一个请求
        client.get("/ai-api/v1/health")
        
        # 检查指标
        response = client.get("/ai-api/v1/metrics")
        content = response.text
        
        assert "bio_ai_requests_total" in content
        assert "bio_ai_request_duration_seconds" in content


class TestSSEStream:
    """SSE流式响应测试"""
    
    def test_stream_test_endpoint(self, client):
        """测试SSE测试端点"""
        with client.stream("GET", "/ai-api/v1/stream/test?count=2&delay=0.1") as response:
            assert response.status_code == 200
            assert "text/event-stream" in response.headers["content-type"]
            
            # 收集事件
            events = []
            for line in response.iter_lines():
                if line.startswith("data:"):
                    events.append(line)
            
            # 应该收到3个事件（2条消息 + 1个完成事件）
            assert len(events) == 3
    
    def test_stream_chat_endpoint(self, client):
        """测试流式聊天端点"""
        from starlette.responses import Response

        with patch(
            "app.api.v1.stream.EventSourceResponse",
            return_value=Response(content="", media_type="text/event-stream"),
        ):
            response = client.get(
                "/ai-api/v1/stream/chat?message=hello",
                headers={"Accept": "text/event-stream"},
            )
            assert response.status_code == 200
            assert "text/event-stream" in response.headers["content-type"]


class TestCircuitBreaker:
    """熔断器测试"""
    
    def test_circuit_breaker_state(self):
        """测试熔断器状态管理"""
        from app.core.http_client import CircuitBreaker, CircuitState
        
        breaker = CircuitBreaker(name="test", failure_threshold=3)
        
        # 初始状态应该是关闭
        assert breaker.state == CircuitState.CLOSED
        assert breaker.can_execute() == True
        
        # 记录失败
        breaker.record_failure()
        breaker.record_failure()
        assert breaker.state == CircuitState.CLOSED
        
        # 第三次失败应该打开熔断器
        breaker.record_failure()
        assert breaker.state == CircuitState.OPEN
        assert breaker.can_execute() == False
    
    def test_circuit_breaker_recovery(self):
        """测试熔断器恢复"""
        from app.core.http_client import CircuitBreaker, CircuitState
        
        breaker = CircuitBreaker(name="test2", failure_threshold=1, recovery_timeout=0.1)
        
        # 触发熔断
        breaker.record_failure()
        assert breaker.state == CircuitState.OPEN
        
        # 等待恢复
        time.sleep(0.2)
        
        # 应该进入半开状态
        assert breaker.can_execute() == True
        assert breaker.state == CircuitState.HALF_OPEN
        
        # 成功后应该关闭
        breaker.record_success()
        assert breaker.state == CircuitState.CLOSED


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
