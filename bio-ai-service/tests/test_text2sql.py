"""
Text-to-SQL模块测试

测试SQL生成、校验、执行等功能
"""

import pytest
from unittest.mock import AsyncMock, MagicMock, patch

from app.text2sql.sql_validator import SQLValidator, SQLValidationError
from app.text2sql.sql_generator import SQLGenerator
from app.text2sql.sql_executor import SQLExecutor, SQLExecutionResult
from app.text2sql.result_interpreter import ResultInterpreter
from app.datasource.models import (
    DatasourceType,
    DatasourceCreateRequest,
    DatasourceInfo,
    TableSchema,
    ColumnInfo
)


class TestSQLValidator:
    """SQL校验器测试"""
    
    def setup_method(self):
        self.validator = SQLValidator(max_result_rows=1000)
    
    def test_valid_select(self):
        """测试有效的SELECT语句"""
        sql = "SELECT * FROM users WHERE id = 1"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is True
        assert error is None
    
    def test_valid_select_with_join(self):
        """测试带JOIN的SELECT语句"""
        sql = """
        SELECT u.name, o.order_id 
        FROM users u 
        JOIN orders o ON u.id = o.user_id 
        WHERE u.status = 'active'
        """
        is_valid, error = self.validator.validate(sql)
        assert is_valid is True
    
    def test_valid_select_with_cte(self):
        """测试带CTE的SELECT语句"""
        sql = """
        WITH active_users AS (
            SELECT * FROM users WHERE status = 'active'
        )
        SELECT * FROM active_users
        """
        is_valid, error = self.validator.validate(sql)
        assert is_valid is True
    
    def test_reject_insert(self):
        """测试拒绝INSERT语句"""
        sql = "INSERT INTO users (name) VALUES ('test')"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is False
        assert "SELECT" in error or "禁止" in error or "DML" in error
    
    def test_reject_update(self):
        """测试拒绝UPDATE语句"""
        sql = "UPDATE users SET name = 'test' WHERE id = 1"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is False
        assert "SELECT" in error or "禁止" in error or "DML" in error
    
    def test_reject_delete(self):
        """测试拒绝DELETE语句"""
        sql = "DELETE FROM users WHERE id = 1"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is False
        assert "SELECT" in error or "禁止" in error or "DML" in error
    
    def test_reject_drop(self):
        """测试拒绝DROP语句"""
        sql = "DROP TABLE users"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is False
        assert "SELECT" in error or "禁止" in error or "DDL" in error
    
    def test_reject_truncate(self):
        """测试拒绝TRUNCATE语句"""
        sql = "TRUNCATE TABLE users"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is False
    
    def test_reject_sql_injection(self):
        """测试拒绝SQL注入"""
        sql = "SELECT * FROM users WHERE name = '' OR '1'='1'"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is False
        assert "注入" in error
    
    def test_reject_multiple_statements(self):
        """测试拒绝多语句"""
        sql = "SELECT * FROM users; DROP TABLE users"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is False

    def test_reject_multiple_select_statements(self):
        """测试拒绝多条SELECT语句"""
        sql = "SELECT 1; SELECT 2"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is False

    def test_reject_for_update(self):
        """测试拒绝 FOR UPDATE 锁定读"""
        sql = "SELECT * FROM users FOR UPDATE"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is False
    
    def test_sanitize_adds_limit(self):
        """测试清理后添加LIMIT"""
        sql = "SELECT * FROM users"
        sanitized = self.validator.sanitize(sql)
        assert "LIMIT" in sanitized.upper()
    
    def test_sanitize_preserves_existing_limit(self):
        """测试保留已有的LIMIT"""
        sql = "SELECT * FROM users LIMIT 10"
        sanitized = self.validator.sanitize(sql)
        assert sanitized.upper().count("LIMIT") == 1
    
    def test_validate_and_sanitize(self):
        """测试校验并清理"""
        sql = "SELECT * FROM users"
        result = self.validator.validate_and_sanitize(sql)
        assert "LIMIT" in result.upper()
    
    def test_validate_and_sanitize_raises_on_invalid(self):
        """测试校验失败时抛出异常"""
        sql = "DELETE FROM users"
        with pytest.raises(SQLValidationError):
            self.validator.validate_and_sanitize(sql)
    
    # B3: Tests for suspicious function rejection
    def test_reject_sleep_function(self):
        """B3: 测试拒绝SLEEP函数"""
        sql = "SELECT SLEEP(5) FROM users"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is False
        assert "可疑函数" in error or "SLEEP" in error
    
    def test_reject_benchmark_function(self):
        """B3: 测试拒绝BENCHMARK函数"""
        sql = "SELECT BENCHMARK(1000000, MD5('test')) FROM users"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is False
        assert "可疑函数" in error or "BENCHMARK" in error
    
    def test_reject_load_file_function(self):
        """B3: 测试拒绝LOAD_FILE函数"""
        sql = "SELECT LOAD_FILE('/etc/passwd') FROM users"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is False
        assert "可疑函数" in error or "LOAD_FILE" in error
    
    def test_allow_normal_functions(self):
        """B3: 测试允许正常函数"""
        sql = "SELECT COUNT(*), SUM(amount), AVG(price) FROM orders"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is True
    
    def test_allow_date_functions(self):
        """B3: 测试允许日期函数"""
        sql = "SELECT NOW(), DATE_FORMAT(created_at, '%Y-%m-%d') FROM users"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is True
    
    def test_allow_string_functions(self):
        """B3: 测试允许字符串函数"""
        sql = "SELECT CONCAT(first_name, ' ', last_name), UPPER(name) FROM users"
        is_valid, error = self.validator.validate(sql)
        assert is_valid is True


class TestSQLGenerator:
    """SQL生成器测试"""
    
    @pytest.fixture
    def mock_llm_manager(self):
        with patch('app.text2sql.sql_generator.get_llm_manager') as mock:
            llm_manager = MagicMock()
            mock.return_value = llm_manager
            yield llm_manager
    
    @pytest.mark.asyncio
    async def test_generate_simple_query(self, mock_llm_manager):
        """测试生成简单查询"""
        mock_response = MagicMock()
        mock_response.content = "SELECT * FROM users WHERE status = 'active'"
        mock_llm_manager.generate_with_fallback = AsyncMock(return_value=mock_response)
        
        generator = SQLGenerator()
        sql = await generator.generate(
            question="查询所有活跃用户",
            schema_prompt="表: users, 字段: id, name, status",
            dialect="mysql"
        )
        
        assert "SELECT" in sql.upper()
        assert "users" in sql.lower()
    
    @pytest.mark.asyncio
    async def test_extract_sql_from_markdown(self, mock_llm_manager):
        """测试从Markdown中提取SQL"""
        mock_response = MagicMock()
        mock_response.content = """```sql
SELECT * FROM users
```"""
        mock_llm_manager.generate_with_fallback = AsyncMock(return_value=mock_response)
        
        generator = SQLGenerator()
        sql = await generator.generate(
            question="查询用户",
            schema_prompt="表: users",
            dialect="mysql"
        )
        
        assert "```" not in sql
        assert "SELECT" in sql.upper()


class TestSQLExecutor:
    """SQL执行器测试"""
    
    @pytest.fixture
    def mock_engine(self):
        engine = MagicMock()
        return engine
    
    def test_result_to_markdown(self, mock_engine):
        """测试结果转Markdown"""
        executor = SQLExecutor(mock_engine)
        
        result = SQLExecutionResult(
            success=True,
            sql="SELECT id, name FROM users",
            columns=["id", "name"],
            rows=[
                {"id": 1, "name": "Alice"},
                {"id": 2, "name": "Bob"}
            ],
            row_count=2,
            execution_time_ms=10.5
        )
        
        markdown = executor.result_to_markdown(result)
        
        assert "id" in markdown
        assert "name" in markdown
        assert "Alice" in markdown
        assert "Bob" in markdown
    
    def test_result_to_csv(self, mock_engine):
        """测试结果转CSV"""
        executor = SQLExecutor(mock_engine)
        
        result = SQLExecutionResult(
            success=True,
            sql="SELECT id, name FROM users",
            columns=["id", "name"],
            rows=[
                {"id": 1, "name": "Alice"},
                {"id": 2, "name": "Bob"}
            ],
            row_count=2,
            execution_time_ms=10.5
        )
        
        csv = executor.result_to_csv(result)
        
        assert "id,name" in csv
        assert "1,Alice" in csv
        assert "2,Bob" in csv
    
    def test_error_result_to_markdown(self, mock_engine):
        """测试错误结果转Markdown"""
        executor = SQLExecutor(mock_engine)
        
        result = SQLExecutionResult(
            success=False,
            sql="SELECT * FROM invalid_table",
            error="Table 'invalid_table' doesn't exist"
        )
        
        markdown = executor.result_to_markdown(result)
        
        assert "错误" in markdown or "error" in markdown.lower()


class TestResultInterpreter:
    """结果解释器测试"""
    
    @pytest.fixture
    def mock_llm_manager(self):
        with patch('app.text2sql.result_interpreter.get_llm_manager') as mock:
            llm_manager = MagicMock()
            mock.return_value = llm_manager
            yield llm_manager
    
    @pytest.mark.asyncio
    async def test_interpret_result(self, mock_llm_manager):
        """测试解读结果"""
        mock_response = MagicMock()
        mock_response.content = "查询结果显示共有10个活跃用户，其中5个是VIP用户。"
        mock_llm_manager.generate_with_fallback = AsyncMock(return_value=mock_response)
        
        interpreter = ResultInterpreter()
        
        result = SQLExecutionResult(
            success=True,
            sql="SELECT * FROM users WHERE status = 'active'",
            columns=["id", "name", "vip"],
            rows=[{"id": 1, "name": "Alice", "vip": True}],
            row_count=10,
            execution_time_ms=15.0
        )
        
        interpretation = await interpreter.interpret(
            question="查询活跃用户",
            sql=result.sql,
            result=result
        )
        
        assert "用户" in interpretation
    
    @pytest.mark.asyncio
    async def test_interpret_empty_result(self, mock_llm_manager):
        """测试解读空结果"""
        interpreter = ResultInterpreter()
        
        result = SQLExecutionResult(
            success=True,
            sql="SELECT * FROM users WHERE id = -1",
            columns=["id", "name"],
            rows=[],
            row_count=0,
            execution_time_ms=5.0
        )
        
        interpretation = await interpreter.interpret(
            question="查询不存在的用户",
            sql=result.sql,
            result=result
        )
        
        assert "空" in interpretation


class TestDatasourceModels:
    """数据源模型测试"""
    
    def test_datasource_create_request(self):
        """测试创建请求模型"""
        request = DatasourceCreateRequest(
            name="测试数据库",
            type=DatasourceType.MYSQL,
            host="localhost",
            port=3306,
            database="test",
            username="root",
            password="123456",
            description="测试用"
        )
        
        assert request.name == "测试数据库"
        assert request.type == DatasourceType.MYSQL
        assert request.port == 3306
    
    def test_table_schema(self):
        """测试表结构模型"""
        schema = TableSchema(
            name="users",
            comment="用户表",
            columns=[
                ColumnInfo(name="id", type="INT", is_primary_key=True),
                ColumnInfo(name="name", type="VARCHAR(100)"),
                ColumnInfo(name="email", type="VARCHAR(200)", nullable=True)
            ],
            primary_keys=["id"]
        )
        
        assert schema.name == "users"
        assert len(schema.columns) == 3
        assert schema.columns[0].is_primary_key is True


class TestSchemaLinker:
    """Schema Linker测试 (Phase 5)"""
    
    @pytest.fixture
    def sample_tables(self):
        """创建测试用表结构"""
        return [
            TableSchema(
                name="bio_plants",
                comment="植物表",
                columns=[
                    ColumnInfo(name="plant_id", type="INT", is_primary_key=True),
                    ColumnInfo(name="chinese_name", type="VARCHAR(255)", comment="中文名"),
                    ColumnInfo(name="genus_id", type="BIGINT", is_foreign_key=True, foreign_key_ref="bio_classification.id"),
                    ColumnInfo(name="tenant_id", type="BIGINT"),
                ],
                primary_keys=["plant_id"]
            ),
            TableSchema(
                name="bio_animals",
                comment="动物表",
                columns=[
                    ColumnInfo(name="animal_id", type="INT", is_primary_key=True),
                    ColumnInfo(name="chinese_name", type="VARCHAR(255)", comment="中文名"),
                    ColumnInfo(name="genus_id", type="BIGINT", is_foreign_key=True, foreign_key_ref="bio_classification.id"),
                    ColumnInfo(name="tenant_id", type="BIGINT"),
                ],
                primary_keys=["animal_id"]
            ),
            TableSchema(
                name="bio_classification",
                comment="生物分类信息表",
                columns=[
                    ColumnInfo(name="id", type="BIGINT", is_primary_key=True),
                    ColumnInfo(name="name", type="VARCHAR(255)", comment="分类名称"),
                    ColumnInfo(name="family", type="VARCHAR(100)", comment="科"),
                    ColumnInfo(name="genus", type="VARCHAR(100)", comment="属"),
                    ColumnInfo(name="type", type="VARCHAR(100)", comment="分类类型"),
                    ColumnInfo(name="tenant_id", type="BIGINT"),
                ],
                primary_keys=["id"]
            ),
            TableSchema(
                name="system_users",
                comment="系统用户表",
                columns=[
                    ColumnInfo(name="id", type="BIGINT", is_primary_key=True),
                    ColumnInfo(name="username", type="VARCHAR(100)"),
                ],
                primary_keys=["id"]
            ),
        ]
    
    def test_extract_keywords_chinese(self):
        """测试中文关键词提取"""
        from app.text2sql.schema_linker import SchemaLinker, SchemaLinkerConfig
        
        linker = SchemaLinker(SchemaLinkerConfig(enable_jieba=True))
        keywords = linker.extract_keywords("查询所有植物的科属种统计")
        
        assert len(keywords) > 0
        assert any("植物" in k for k in keywords) or "植物" in keywords
    
    def test_extract_keywords_english(self):
        """测试英文关键词提取"""
        from app.text2sql.schema_linker import SchemaLinker, SchemaLinkerConfig
        
        linker = SchemaLinker(SchemaLinkerConfig(enable_jieba=False))
        keywords = linker.extract_keywords("Query bio_plants table for species count")
        
        assert "bio_plants" in keywords or any("bio" in k for k in keywords)
    
    def test_calculate_table_score(self, sample_tables):
        """测试表相关度打分"""
        from app.text2sql.schema_linker import SchemaLinker, SchemaLinkerConfig
        
        linker = SchemaLinker(SchemaLinkerConfig())
        keywords = {"植物", "分类", "科"}
        
        plants_table = sample_tables[0]
        score, matched = linker.calculate_table_score(plants_table, keywords)
        
        assert score > 0
        assert len(matched) > 0
    
    def test_link_finds_relevant_tables(self, sample_tables):
        """测试schema linking找到相关表"""
        from app.text2sql.schema_linker import SchemaLinker, SchemaLinkerConfig
        
        linker = SchemaLinker(SchemaLinkerConfig(top_k=3, min_score=0.1))
        result = linker.link("查询植物的科属统计", sample_tables)
        
        assert len(result.tables) > 0
        table_names = [t.name for t in result.tables]
        # Should find bio_plants or bio_classification
        assert "bio_plants" in table_names or "bio_classification" in table_names
    
    def test_link_with_fallback_returns_tables(self, sample_tables):
        """测试fallback机制返回表"""
        from app.text2sql.schema_linker import SchemaLinker, SchemaLinkerConfig
        
        linker = SchemaLinker(SchemaLinkerConfig(top_k=3, min_score=100.0))  # Very high threshold
        result = linker.link_with_fallback(
            "随机不相关的问题xyz123",
            sample_tables,
            fallback_to_all=True,
            max_fallback_tables=2
        )
        
        # Should fallback and return some tables
        assert len(result.tables) > 0
        assert result.linking_method == "fallback"
    
    def test_link_with_primary_tables(self, sample_tables):
        """测试主表优先链接"""
        from app.text2sql.schema_linker import SchemaLinker, SchemaLinkerConfig
        
        linker = SchemaLinker(SchemaLinkerConfig(top_k=5))
        result = linker.link_with_primary_tables(
            question="统计植物数量",
            tables=sample_tables,
            primary_tables=["bio_plants"],
            include_related=True
        )
        
        assert len(result.tables) > 0
        # Primary table should be first
        assert result.tables[0].name == "bio_plants"
        # Should include related table via FK
        table_names = [t.name for t in result.tables]
        assert "bio_classification" in table_names
    
    def test_to_prompt_format(self, sample_tables):
        """测试prompt格式化输出"""
        from app.text2sql.schema_linker import SchemaLinker, SchemaLinkerConfig, LinkedSchema
        
        linker = SchemaLinker(SchemaLinkerConfig())
        linked = LinkedSchema(
            tables=sample_tables[:2],
            relevance_scores={"bio_plants": 10.0, "bio_animals": 5.0},
            matched_keywords={"bio_plants": ["植物"], "bio_animals": ["动物"]},
            total_tables_scanned=4,
            linking_method="keyword"
        )
        
        prompt = linker.to_prompt(linked, include_scores=True)
        
        assert "bio_plants" in prompt
        assert "bio_animals" in prompt
        assert "相关度" in prompt
        assert "JOIN提示" in prompt
    
    def test_biodiversity_synonyms(self):
        """测试生物多样性同义词表"""
        from app.text2sql.schema_linker import BiodiversitySynonyms
        
        # Test table synonyms
        table_matches = BiodiversitySynonyms.get_table_matches("植物")
        assert "bio_plants" in table_matches
        
        table_matches = BiodiversitySynonyms.get_table_matches("动物")
        assert "bio_animals" in table_matches
        
        table_matches = BiodiversitySynonyms.get_table_matches("分类")
        assert "bio_classification" in table_matches
        
        # Test column synonyms
        col_matches = BiodiversitySynonyms.get_column_matches("科名")
        assert "family" in col_matches


class TestSQLRewriter:
    """SQL Rewriter测试 (Phase 5)"""
    
    def test_inject_dept_filter(self):
        """测试部门过滤注入"""
        from app.text2sql.sql_rewriter import SQLRewriter
        
        rewriter = SQLRewriter(dialect="mysql", dept_column="dept_id")
        sql = "SELECT * FROM users WHERE status = 'active'"
        
        result = rewriter.inject_dept_filter(sql, dept_ids=[1, 2, 3], is_admin=False)
        
        assert "dept_id" in result.lower()
        assert "IN" in result.upper()
    
    def test_inject_dept_filter_admin_skip(self):
        """测试管理员跳过部门过滤"""
        from app.text2sql.sql_rewriter import SQLRewriter
        
        rewriter = SQLRewriter(dialect="mysql")
        sql = "SELECT * FROM users"
        
        result = rewriter.inject_dept_filter(sql, dept_ids=[1], is_admin=True)
        
        # Admin should return original SQL
        assert result.strip() == sql.strip()
    
    def test_inject_dept_filter_safe_no_column(self):
        """测试安全注入：表无dept_id列时返回原SQL"""
        from app.text2sql.sql_rewriter import SQLRewriter
        
        rewriter = SQLRewriter(dialect="mysql", dept_column="dept_id")
        sql = "SELECT * FROM users"
        schema_info = {"users": ["id", "name", "email"]}  # No dept_id column
        
        result = rewriter.inject_dept_filter_safe(
            sql, dept_ids=[1, 2], schema_info=schema_info, is_admin=False
        )
        
        # Should return original SQL since no table has dept_id
        assert "dept_id" not in result.lower()
    
    def test_inject_tenant_filter_safe(self):
        """测试租户过滤安全注入"""
        from app.text2sql.sql_rewriter import SQLRewriter
        
        rewriter = SQLRewriter(dialect="mysql")
        sql = "SELECT * FROM bio_plants bp WHERE bp.displayed = 1"
        schema_info = {"bio_plants": ["plant_id", "chinese_name", "tenant_id"]}
        
        result = rewriter.inject_tenant_filter_safe(
            sql, tenant_id=1, schema_info=schema_info
        )
        
        assert "tenant_id" in result.lower()
        assert "1" in result
    
    def test_inject_tenant_filter_safe_no_column(self):
        """测试租户过滤：表无tenant_id列时返回原SQL"""
        from app.text2sql.sql_rewriter import SQLRewriter
        
        rewriter = SQLRewriter(dialect="mysql")
        sql = "SELECT * FROM system_config"
        schema_info = {"system_config": ["id", "key", "value"]}  # No tenant_id
        
        result = rewriter.inject_tenant_filter_safe(
            sql, tenant_id=1, schema_info=schema_info
        )
        
        # Should return original SQL
        assert result.strip() == sql.strip()
    
    def test_enforce_limit(self):
        """测试LIMIT强制添加"""
        from app.text2sql.sql_rewriter import SQLRewriter
        
        rewriter = SQLRewriter(dialect="mysql")
        sql = "SELECT * FROM users"
        
        result = rewriter.enforce_limit(sql, max_rows=100)
        
        assert "LIMIT" in result.upper()
        assert "100" in result
    
    def test_enforce_limit_reduces_existing(self):
        """测试LIMIT降低已有限制"""
        from app.text2sql.sql_rewriter import SQLRewriter
        
        rewriter = SQLRewriter(dialect="mysql")
        sql = "SELECT * FROM users LIMIT 50000"
        
        result = rewriter.enforce_limit(sql, max_rows=1000)
        
        assert "LIMIT" in result.upper()
        # Should reduce to 1000
        assert "50000" not in result


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
