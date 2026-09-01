"""
租户数据库用户服务

管理租户专属的MySQL数据库用户，实现数据源级别的租户隔离
"""

import secrets
import string
from typing import Optional, List, Dict, Any
from dataclasses import dataclass
from enum import Enum

from sqlalchemy import create_engine, text
from sqlalchemy.exc import SQLAlchemyError

from app.core.logging import get_logger
from app.core.config import settings
from app.api.v1.db_service import (
    db_ensure_tenant_db_user_table,
    db_create_tenant_db_user,
    db_get_tenant_db_user,
    db_get_tenant_db_user_by_username,
    db_list_tenant_db_users,
    db_update_tenant_db_user,
    db_delete_tenant_db_user
)

logger = get_logger(__name__)


class TenantDBUserPrivilege(str, Enum):
    """数据库权限级别"""
    READ_ONLY = "SELECT"
    READ_WRITE = "SELECT,INSERT,UPDATE,DELETE"
    FULL = "SELECT,INSERT,UPDATE,DELETE,CREATE,DROP,ALTER,INDEX"


@dataclass
class TenantDBUserInfo:
    """租户数据库用户信息"""
    id: int
    tenant_id: int
    db_username: str
    db_password: str
    db_host: str
    privileges: str
    status: str
    created_by: Optional[int] = None
    created_at: Optional[Any] = None
    updated_at: Optional[Any] = None


@dataclass
class CreateTenantDBUserRequest:
    """创建租户数据库用户请求"""
    tenant_id: int
    db_username: Optional[str] = None  # 为空时自动生成
    db_password: Optional[str] = None  # 为空时自动生成
    db_host: str = "%"
    privileges: str = TenantDBUserPrivilege.READ_WRITE.value
    target_databases: Optional[List[str]] = None  # 授权的数据库列表
    created_by: Optional[int] = None


@dataclass
class CreateTenantDBUserResponse:
    """创建租户数据库用户响应"""
    success: bool
    message: str
    user_info: Optional[TenantDBUserInfo] = None
    mysql_user_created: bool = False


class TenantDBUserService:
    """
    租户数据库用户服务
    
    功能:
    1. 为租户创建专属的MySQL数据库用户
    2. 管理用户权限
    3. 在创建数据源时验证使用租户专属用户
    """
    
    def __init__(self):
        self._admin_engine = None
        self._initialized = False
    
    def _get_admin_engine(self):
        """获取管理员权限的数据库引擎"""
        if self._admin_engine is None:
            self._admin_engine = create_engine(
                settings.bio_ai_db_url,
                pool_pre_ping=True,
                pool_size=2,
                max_overflow=5,
                connect_args={"connect_timeout": 10}
            )
        return self._admin_engine
    
    def _ensure_table(self):
        """确保表存在"""
        if not self._initialized:
            db_ensure_tenant_db_user_table()
            self._initialized = True
    
    @staticmethod
    def generate_username(tenant_id: int) -> str:
        """生成租户专属的数据库用户名"""
        suffix = ''.join(secrets.choice(string.ascii_lowercase + string.digits) for _ in range(6))
        return f"tenant_{tenant_id}_{suffix}"
    
    @staticmethod
    def generate_password(length: int = 24) -> str:
        """生成安全的随机密码"""
        alphabet = string.ascii_letters + string.digits + "!@#$%^&*"
        password = ''.join(secrets.choice(alphabet) for _ in range(length))
        return password
    
    async def create_mysql_user(
        self,
        db_username: str,
        db_password: str,
        db_host: str = "%",
        privileges: str = TenantDBUserPrivilege.READ_WRITE.value,
        target_databases: Optional[List[str]] = None
    ) -> bool:
        """
        在MySQL中创建实际的数据库用户
        
        Args:
            db_username: 数据库用户名
            db_password: 数据库密码
            db_host: 允许连接的主机
            privileges: 权限列表
            target_databases: 授权的数据库列表，为空时只创建用户不授权
            
        Returns:
            是否创建成功
        """
        engine = self._get_admin_engine()
        
        try:
            with engine.connect() as conn:
                # 检查用户是否已存在
                result = conn.execute(text(
                    "SELECT 1 FROM mysql.user WHERE user = :username AND host = :host"
                ), {"username": db_username, "host": db_host})
                
                if result.fetchone():
                    logger.warning(f"MySQL user {db_username}@{db_host} already exists")
                    return True
                
                # 创建用户
                # 使用参数化方式防止SQL注入
                create_user_sql = f"CREATE USER '{db_username}'@'{db_host}' IDENTIFIED BY :password"
                conn.execute(text(create_user_sql), {"password": db_password})
                
                # 授权数据库
                if target_databases:
                    for db_name in target_databases:
                        grant_sql = f"GRANT {privileges} ON `{db_name}`.* TO '{db_username}'@'{db_host}'"
                        conn.execute(text(grant_sql))
                
                # 刷新权限
                conn.execute(text("FLUSH PRIVILEGES"))
                conn.commit()
                
                logger.info(f"Created MySQL user: {db_username}@{db_host}")
                return True
                
        except SQLAlchemyError as e:
            logger.error(f"Failed to create MySQL user {db_username}: {e}")
            return False
    
    async def grant_database_access(
        self,
        db_username: str,
        db_host: str,
        database_name: str,
        privileges: str = TenantDBUserPrivilege.READ_WRITE.value
    ) -> bool:
        """
        授予用户对特定数据库的访问权限
        
        Args:
            db_username: 数据库用户名
            db_host: 允许连接的主机
            database_name: 要授权的数据库名
            privileges: 权限列表
            
        Returns:
            是否授权成功
        """
        engine = self._get_admin_engine()
        
        try:
            with engine.connect() as conn:
                grant_sql = f"GRANT {privileges} ON `{database_name}`.* TO '{db_username}'@'{db_host}'"
                conn.execute(text(grant_sql))
                conn.execute(text("FLUSH PRIVILEGES"))
                conn.commit()
                
                logger.info(f"Granted {privileges} on {database_name} to {db_username}@{db_host}")
                return True
                
        except SQLAlchemyError as e:
            logger.error(f"Failed to grant database access: {e}")
            return False
    
    async def revoke_database_access(
        self,
        db_username: str,
        db_host: str,
        database_name: str
    ) -> bool:
        """撤销用户对特定数据库的访问权限"""
        engine = self._get_admin_engine()
        
        try:
            with engine.connect() as conn:
                revoke_sql = f"REVOKE ALL PRIVILEGES ON `{database_name}`.* FROM '{db_username}'@'{db_host}'"
                conn.execute(text(revoke_sql))
                conn.execute(text("FLUSH PRIVILEGES"))
                conn.commit()
                
                logger.info(f"Revoked access on {database_name} from {db_username}@{db_host}")
                return True
                
        except SQLAlchemyError as e:
            logger.error(f"Failed to revoke database access: {e}")
            return False
    
    async def drop_mysql_user(self, db_username: str, db_host: str = "%") -> bool:
        """删除MySQL用户"""
        engine = self._get_admin_engine()
        
        try:
            with engine.connect() as conn:
                drop_sql = f"DROP USER IF EXISTS '{db_username}'@'{db_host}'"
                conn.execute(text(drop_sql))
                conn.execute(text("FLUSH PRIVILEGES"))
                conn.commit()
                
                logger.info(f"Dropped MySQL user: {db_username}@{db_host}")
                return True
                
        except SQLAlchemyError as e:
            logger.error(f"Failed to drop MySQL user {db_username}: {e}")
            return False
    
    async def create_tenant_db_user(
        self,
        request: CreateTenantDBUserRequest
    ) -> CreateTenantDBUserResponse:
        """
        创建租户数据库用户（同时创建MySQL用户和记录）
        
        流程:
        1. 生成用户名和密码（如未提供）
        2. 在MySQL中创建实际用户
        3. 保存用户信息到bio_ai_tenant_db_user表
        """
        self._ensure_table()
        
        # 生成用户名和密码
        db_username = request.db_username or self.generate_username(request.tenant_id)
        db_password = request.db_password or self.generate_password()
        
        # 检查用户名是否已存在
        existing = db_get_tenant_db_user_by_username(request.tenant_id, db_username)
        if existing:
            return CreateTenantDBUserResponse(
                success=False,
                message=f"数据库用户 {db_username} 已存在",
                mysql_user_created=False
            )
        
        # 在MySQL中创建用户
        mysql_created = await self.create_mysql_user(
            db_username=db_username,
            db_password=db_password,
            db_host=request.db_host,
            privileges=request.privileges,
            target_databases=request.target_databases
        )
        
        if not mysql_created:
            return CreateTenantDBUserResponse(
                success=False,
                message="在MySQL中创建用户失败",
                mysql_user_created=False
            )
        
        # 保存到数据库
        try:
            user_record = db_create_tenant_db_user(
                tenant_id=request.tenant_id,
                db_username=db_username,
                db_password=db_password,
                db_host=request.db_host,
                privileges=request.privileges,
                created_by=request.created_by
            )
            
            user_info = TenantDBUserInfo(
                id=user_record["id"],
                tenant_id=user_record["tenant_id"],
                db_username=user_record["db_username"],
                db_password=user_record["db_password"],
                db_host=user_record["db_host"],
                privileges=user_record["privileges"],
                status=user_record["status"],
                created_by=user_record.get("created_by"),
                created_at=user_record.get("created_at"),
                updated_at=user_record.get("updated_at")
            )
            
            return CreateTenantDBUserResponse(
                success=True,
                message=f"成功创建租户数据库用户: {db_username}",
                user_info=user_info,
                mysql_user_created=True
            )
            
        except Exception as e:
            logger.error(f"Failed to save tenant db user record: {e}")
            # 回滚：删除已创建的MySQL用户
            await self.drop_mysql_user(db_username, request.db_host)
            return CreateTenantDBUserResponse(
                success=False,
                message=f"保存用户记录失败: {str(e)}",
                mysql_user_created=False
            )
    
    async def get_tenant_db_user(self, user_id: int, tenant_id: int) -> Optional[TenantDBUserInfo]:
        """获取租户数据库用户信息"""
        self._ensure_table()
        record = db_get_tenant_db_user(user_id, tenant_id)
        if not record:
            return None
        
        return TenantDBUserInfo(
            id=record["id"],
            tenant_id=record["tenant_id"],
            db_username=record["db_username"],
            db_password=record["db_password"],
            db_host=record["db_host"],
            privileges=record["privileges"],
            status=record["status"],
            created_by=record.get("created_by"),
            created_at=record.get("created_at"),
            updated_at=record.get("updated_at")
        )
    
    async def get_tenant_db_user_by_username(
        self, 
        tenant_id: int, 
        db_username: str
    ) -> Optional[TenantDBUserInfo]:
        """通过用户名获取租户数据库用户"""
        self._ensure_table()
        record = db_get_tenant_db_user_by_username(tenant_id, db_username)
        if not record:
            return None
        
        return TenantDBUserInfo(
            id=record["id"],
            tenant_id=record["tenant_id"],
            db_username=record["db_username"],
            db_password=record["db_password"],
            db_host=record["db_host"],
            privileges=record["privileges"],
            status=record["status"],
            created_by=record.get("created_by"),
            created_at=record.get("created_at"),
            updated_at=record.get("updated_at")
        )
    
    async def list_tenant_db_users(self, tenant_id: int) -> List[Dict[str, Any]]:
        """获取租户的所有数据库用户"""
        self._ensure_table()
        return db_list_tenant_db_users(tenant_id)
    
    async def validate_datasource_user(
        self,
        tenant_id: int,
        db_username: str
    ) -> tuple[bool, str]:
        """
        验证数据源使用的用户是否属于该租户
        
        Returns:
            (是否有效, 错误信息)
        """
        self._ensure_table()
        
        # 检查用户是否属于该租户
        user = await self.get_tenant_db_user_by_username(tenant_id, db_username)
        
        if not user:
            return False, f"用户 {db_username} 不属于租户 {tenant_id}，请先创建租户数据库用户"
        
        if user.status != "active":
            return False, f"用户 {db_username} 状态为 {user.status}，无法使用"
        
        return True, ""
    
    async def delete_tenant_db_user(
        self,
        user_id: int,
        tenant_id: int,
        drop_mysql_user: bool = True
    ) -> bool:
        """
        删除租户数据库用户
        
        Args:
            user_id: 用户记录ID
            tenant_id: 租户ID
            drop_mysql_user: 是否同时删除MySQL用户
        """
        self._ensure_table()
        
        # 获取用户信息
        user = await self.get_tenant_db_user(user_id, tenant_id)
        if not user:
            return False
        
        # 删除MySQL用户
        if drop_mysql_user:
            await self.drop_mysql_user(user.db_username, user.db_host)
        
        # 软删除记录
        return db_delete_tenant_db_user(user_id, tenant_id)


# 全局服务实例
_tenant_db_user_service: Optional[TenantDBUserService] = None


def get_tenant_db_user_service() -> TenantDBUserService:
    """获取租户数据库用户服务实例"""
    global _tenant_db_user_service
    if _tenant_db_user_service is None:
        _tenant_db_user_service = TenantDBUserService()
    return _tenant_db_user_service
