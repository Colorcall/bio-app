"""
租户数据库用户服务测试
"""

import pytest
from unittest.mock import AsyncMock, MagicMock, patch

from app.services.tenant_db_user_service import (
    TenantDBUserService,
    CreateTenantDBUserRequest,
    TenantDBUserPrivilege,
    get_tenant_db_user_service
)


class TestTenantDBUserService:
    """租户数据库用户服务测试"""
    
    def test_generate_username(self):
        """测试用户名生成"""
        service = TenantDBUserService()
        
        username = service.generate_username(tenant_id=1)
        assert username.startswith("tenant_1_")
        assert len(username) == len("tenant_1_") + 6
        
        username2 = service.generate_username(tenant_id=123)
        assert username2.startswith("tenant_123_")
    
    def test_generate_password(self):
        """测试密码生成"""
        service = TenantDBUserService()
        
        password = service.generate_password(length=24)
        assert len(password) == 24
        
        password2 = service.generate_password(length=16)
        assert len(password2) == 16
        
        # 确保生成的密码不同
        password3 = service.generate_password(length=24)
        assert password != password3
    
    def test_privilege_enum(self):
        """测试权限枚举"""
        assert TenantDBUserPrivilege.READ_ONLY.value == "SELECT"
        assert TenantDBUserPrivilege.READ_WRITE.value == "SELECT,INSERT,UPDATE,DELETE"
        assert "CREATE" in TenantDBUserPrivilege.FULL.value
    
    @pytest.mark.asyncio
    async def test_validate_datasource_user_not_found(self):
        """测试验证不存在的用户"""
        service = TenantDBUserService()
        
        with patch('app.services.tenant_db_user_service.db_ensure_tenant_db_user_table'):
            with patch('app.services.tenant_db_user_service.db_get_tenant_db_user_by_username', return_value=None):
                is_valid, message = await service.validate_datasource_user(
                    tenant_id=1,
                    db_username="nonexistent_user"
                )
                
                assert is_valid is False
                assert "不属于租户" in message
    
    @pytest.mark.asyncio
    async def test_validate_datasource_user_disabled(self):
        """测试验证已禁用的用户"""
        service = TenantDBUserService()
        
        mock_user = {
            "id": 1,
            "tenant_id": 1,
            "db_username": "tenant_1_abc123",
            "db_password": "password",
            "db_host": "%",
            "privileges": "SELECT,INSERT,UPDATE,DELETE",
            "status": "disabled",
            "created_by": None,
            "created_at": None,
            "updated_at": None
        }
        
        with patch('app.services.tenant_db_user_service.db_ensure_tenant_db_user_table'):
            with patch('app.services.tenant_db_user_service.db_get_tenant_db_user_by_username', return_value=mock_user):
                is_valid, message = await service.validate_datasource_user(
                    tenant_id=1,
                    db_username="tenant_1_abc123"
                )
                
                assert is_valid is False
                assert "disabled" in message
    
    @pytest.mark.asyncio
    async def test_validate_datasource_user_success(self):
        """测试验证有效用户"""
        service = TenantDBUserService()
        
        mock_user = {
            "id": 1,
            "tenant_id": 1,
            "db_username": "tenant_1_abc123",
            "db_password": "password",
            "db_host": "%",
            "privileges": "SELECT,INSERT,UPDATE,DELETE",
            "status": "active",
            "created_by": None,
            "created_at": None,
            "updated_at": None
        }
        
        with patch('app.services.tenant_db_user_service.db_ensure_tenant_db_user_table'):
            with patch('app.services.tenant_db_user_service.db_get_tenant_db_user_by_username', return_value=mock_user):
                is_valid, message = await service.validate_datasource_user(
                    tenant_id=1,
                    db_username="tenant_1_abc123"
                )
                
                assert is_valid is True
                assert message == ""
    
    def test_get_tenant_db_user_service_singleton(self):
        """测试服务单例"""
        service1 = get_tenant_db_user_service()
        service2 = get_tenant_db_user_service()
        assert service1 is service2


class TestCreateTenantDBUserRequest:
    """创建请求测试"""
    
    def test_request_defaults(self):
        """测试请求默认值"""
        request = CreateTenantDBUserRequest(tenant_id=1)
        
        assert request.tenant_id == 1
        assert request.db_username is None
        assert request.db_password is None
        assert request.db_host == "%"
        assert request.privileges == TenantDBUserPrivilege.READ_WRITE.value
        assert request.target_databases is None
        assert request.created_by is None
    
    def test_request_with_values(self):
        """测试带值的请求"""
        request = CreateTenantDBUserRequest(
            tenant_id=2,
            db_username="custom_user",
            db_password="custom_pass",
            db_host="localhost",
            privileges=TenantDBUserPrivilege.READ_ONLY.value,
            target_databases=["db1", "db2"],
            created_by=100
        )
        
        assert request.tenant_id == 2
        assert request.db_username == "custom_user"
        assert request.db_password == "custom_pass"
        assert request.db_host == "localhost"
        assert request.privileges == "SELECT"
        assert request.target_databases == ["db1", "db2"]
        assert request.created_by == 100
