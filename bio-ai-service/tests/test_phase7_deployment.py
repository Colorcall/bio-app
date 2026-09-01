"""
Phase 7 Deployment Tests

Tests for:
- Startup self-check module
- Enhanced health endpoints
- Dependency health checker
"""

import pytest
from unittest.mock import MagicMock, patch, AsyncMock
from datetime import datetime

from app.core.health_checker import (
    HealthChecker,
    DependencyHealth,
    DependencyStatus,
    get_health_checker,
)
from app.core.startup import (
    get_startup_info,
    _format_status_icon,
)


class TestHealthChecker:
    """Health checker tests"""
    
    def test_health_checker_initialization(self):
        """Test health checker initializes with default timeout"""
        checker = HealthChecker()
        assert checker.timeout == 5.0
    
    def test_health_checker_custom_timeout(self):
        """Test health checker with custom timeout"""
        checker = HealthChecker(timeout=10.0)
        assert checker.timeout == 10.0
    
    def test_dependency_health_to_dict(self):
        """Test DependencyHealth serialization"""
        health = DependencyHealth(
            name="redis",
            status=DependencyStatus.OK,
            latency_ms=1.5,
            message="Connected",
            details={"host": "localhost"}
        )
        
        d = health.to_dict()
        
        assert d["name"] == "redis"
        assert d["status"] == "ok"
        assert d["latency_ms"] == 1.5
        assert d["message"] == "Connected"
        assert d["details"]["host"] == "localhost"
    
    def test_dependency_status_enum(self):
        """Test dependency status values"""
        assert DependencyStatus.OK.value == "ok"
        assert DependencyStatus.DEGRADED.value == "degraded"
        assert DependencyStatus.DOWN.value == "down"
        assert DependencyStatus.UNKNOWN.value == "unknown"
    
    def test_mask_url(self):
        """Test URL masking for sensitive info"""
        checker = HealthChecker()
        
        # URL with credentials
        masked = checker._mask_url("redis://user:password@localhost:6379/0")
        assert "password" not in masked
        assert "localhost:6379/0" in masked
        
        # URL without credentials
        masked = checker._mask_url("redis://localhost:6379/0")
        assert masked == "redis://localhost:6379/0"
    
    def test_extract_db_name(self):
        """Test database name extraction from URL"""
        checker = HealthChecker()
        
        db_name = checker._extract_db_name(
            "mysql+pymysql://root:123456@localhost:3306/ruoyi-vue-pro?charset=utf8mb4"
        )
        assert db_name == "ruoyi-vue-pro"
        
        db_name = checker._extract_db_name("mysql://localhost/testdb")
        assert db_name == "testdb"
    
    def test_get_health_checker_singleton(self):
        """Test singleton pattern"""
        checker1 = get_health_checker()
        checker2 = get_health_checker()
        assert checker1 is checker2


class TestStartupModule:
    """Startup module tests"""
    
    def test_get_startup_info(self):
        """Test startup info retrieval"""
        info = get_startup_info()
        
        assert "service" in info
        assert info["service"] == "bio-ai-service"
        assert "version" in info
        assert "startup_time" in info
        assert "python_version" in info
    
    def test_format_status_icon(self):
        """Test status icon formatting"""
        assert _format_status_icon(DependencyStatus.OK) == "✓"
        assert _format_status_icon(DependencyStatus.DEGRADED) == "⚠"
        assert _format_status_icon(DependencyStatus.DOWN) == "✗"
        assert _format_status_icon(DependencyStatus.UNKNOWN) == "?"


class TestHealthEndpoints:
    """Health endpoint tests"""
    
    @pytest.fixture
    def client(self):
        """Create test client"""
        from fastapi.testclient import TestClient
        from app.main import app
        return TestClient(app)
    
    def test_liveness_probe(self, client):
        """Test liveness probe returns ok"""
        response = client.get("/ai-api/v1/health/live")
        
        assert response.status_code == 200
        data = response.json()
        assert data["code"] == 0
        assert data["data"]["status"] == "ok"
    
    def test_health_check(self, client):
        """Test health check endpoint"""
        response = client.get("/ai-api/v1/health")
        
        assert response.status_code == 200
        data = response.json()
        assert data["code"] == 0
        assert "status" in data["data"]
        assert "timestamp" in data["data"]


class TestDockerComposeConfig:
    """Docker compose configuration tests"""
    
    def test_compose_file_exists(self):
        """Test docker-compose.yml exists"""
        import os
        compose_path = os.path.join(
            os.path.dirname(__file__),
            "..",
            "docker-compose.yml"
        )
        assert os.path.exists(compose_path)
    
    def test_compose_file_valid_yaml(self):
        """Test docker-compose.yml is valid YAML"""
        import os
        import yaml
        
        compose_path = os.path.join(
            os.path.dirname(__file__),
            "..",
            "docker-compose.yml"
        )
        
        with open(compose_path, "r") as f:
            config = yaml.safe_load(f)
        
        assert "services" in config
        assert "bio-ai" in config["services"]
        assert "qdrant" in config["services"]
    
    def test_compose_has_health_checks(self):
        """Test docker-compose services have health checks"""
        import os
        import yaml
        
        compose_path = os.path.join(
            os.path.dirname(__file__),
            "..",
            "docker-compose.yml"
        )
        
        with open(compose_path, "r") as f:
            config = yaml.safe_load(f)
        
        # bio-ai should have healthcheck
        assert "healthcheck" in config["services"]["bio-ai"]
        
        # qdrant healthcheck is optional (may not have curl/wget in image)
        # The bio-ai startup self-check validates qdrant connectivity instead
    
    def test_compose_has_profiles(self):
        """Test docker-compose has dev/prod profiles"""
        import os
        import yaml
        
        compose_path = os.path.join(
            os.path.dirname(__file__),
            "..",
            "docker-compose.yml"
        )
        
        with open(compose_path, "r") as f:
            config = yaml.safe_load(f)
        
        # Check for dev profile services
        redis_dev = config["services"].get("redis-dev", {})
        assert "profiles" in redis_dev
        assert "dev" in redis_dev["profiles"]
        
        # Check for prod profile services
        bio_ai_prod = config["services"].get("bio-ai-prod", {})
        assert "profiles" in bio_ai_prod
        assert "prod" in bio_ai_prod["profiles"]


class TestDeploymentDocs:
    """Deployment documentation tests"""
    
    def test_deployment_md_exists(self):
        """Test DEPLOYMENT.md exists"""
        import os
        doc_path = os.path.join(
            os.path.dirname(__file__),
            "..",
            "docs",
            "DEPLOYMENT.md"
        )
        assert os.path.exists(doc_path)
    
    def test_deployment_md_has_phase7_section(self):
        """Test DEPLOYMENT.md includes Phase 7 content"""
        import os
        doc_path = os.path.join(
            os.path.dirname(__file__),
            "..",
            "docs",
            "DEPLOYMENT.md"
        )
        
        with open(doc_path, "r") as f:
            content = f.read()
        
        assert "Phase 7" in content
        assert "Docker Compose Profiles" in content
        assert "Startup Self-Check" in content
        assert "SSE" in content
        assert "多租户" in content or "Multi-tenant" in content.lower()


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
