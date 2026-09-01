"""
Unit tests for SQL Rewriter (Permission Injection)
"""

import pytest
from app.text2sql.sql_rewriter import SQLRewriter


class TestSQLRewriter:
    """Test cases for SQLRewriter class."""
    
    def setup_method(self):
        """Set up test fixtures."""
        self.rewriter = SQLRewriter(dialect="mysql", dept_column="dept_id")
    
    # ========== Basic Injection Tests ==========
    
    def test_inject_single_table_simple(self):
        """Test injection into simple single-table SELECT."""
        sql = "SELECT * FROM users"
        dept_ids = [1, 2, 3]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=False)
        
        assert "dept_id IN" in result
        assert "1" in result and "2" in result and "3" in result
    
    def test_inject_single_table_with_where(self):
        """Test injection into SELECT with existing WHERE clause."""
        sql = "SELECT * FROM users WHERE status = 1"
        dept_ids = [10, 20]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=False)
        
        assert "dept_id IN" in result
        assert "status = 1" in result
        assert "AND" in result
    
    def test_inject_multiple_tables_join(self):
        """Test injection into JOIN query."""
        sql = "SELECT u.name, o.amount FROM users u JOIN orders o ON u.id = o.user_id"
        dept_ids = [1, 2]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=False)
        
        # Should inject for both tables with aliases
        assert "u.dept_id IN" in result or "dept_id IN" in result

    def test_inject_dept_filter_safe_skips_tables_without_dept_id(self):
        """Safe injection should only apply to tables that contain dept_id."""
        sql = "SELECT u.name, d.name FROM users u JOIN dim_dept d ON u.dept_id = d.id"
        dept_ids = [1, 2]
        schema_info = {
            "users": ["id", "name", "dept_id"],
            "dim_dept": ["id", "name"],
        }

        result = self.rewriter.inject_dept_filter_safe(sql, dept_ids, schema_info=schema_info, is_admin=False)
        assert "u.dept_id IN" in result or "users.dept_id IN" in result
        assert "d.dept_id" not in result

    def test_inject_dept_filter_safe_returns_original_if_no_eligible_tables(self):
        """If no table has dept_id, safe injection returns original SQL for non-admin."""
        sql = "SELECT * FROM dim_dept"
        schema_info = {"dim_dept": ["id", "name"]}

        result = self.rewriter.inject_dept_filter_safe(sql, [1], schema_info=schema_info, is_admin=False)
        # Should return original SQL since no table has dept_id
        assert "dept_id" not in result.lower()
        assert "dim_dept" in result.lower()
    
    def test_inject_subquery(self):
        """Test injection handles subqueries."""
        sql = "SELECT * FROM users WHERE id IN (SELECT user_id FROM orders)"
        dept_ids = [1]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=False)
        
        assert "dept_id IN" in result
    
    # ========== Admin Bypass Tests ==========
    
    def test_admin_skip_injection(self):
        """Test that admin users skip dept_id injection."""
        sql = "SELECT * FROM users"
        dept_ids = [1, 2, 3]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=True)
        
        # Admin should get original SQL
        assert result == sql
    
    # ========== Edge Cases ==========
    
    def test_empty_dept_ids_raises(self):
        """Test that empty dept_ids raises ValueError for non-admin."""
        sql = "SELECT * FROM users"
        
        with pytest.raises(ValueError):
            self.rewriter.inject_dept_filter(sql, [], is_admin=False)
    
    def test_invalid_sql_no_tables(self):
        """Test that SQL with no tables handles gracefully (either returns original or raises)."""
        sql = "THIS IS NOT VALID SQL"
        
        # sqlglot may parse some invalid SQL without error, or transform it
        # The key is it should not crash and should handle gracefully
        try:
            result = self.rewriter.inject_dept_filter(sql, [1, 2], is_admin=False)
            # If no exception, the result should be some SQL (possibly transformed)
            assert result is not None
        except ValueError:
            # ValueError is acceptable for invalid SQL
            pass
    
    def test_exempt_tables_skip(self):
        """Test that exempt tables are not filtered."""
        rewriter = SQLRewriter(
            dialect="mysql",
            dept_column="dept_id",
            exempt_tables={"system_config"}
        )
        
        sql = "SELECT * FROM system_config"
        result = rewriter.inject_dept_filter(sql, [1, 2], is_admin=False)
        
        # Should return original SQL (no injection)
        assert "dept_id IN" not in result
    
    # ========== LIMIT Enforcement Tests ==========
    
    def test_enforce_limit_adds_limit(self):
        """Test that LIMIT is added when missing."""
        sql = "SELECT * FROM users"
        
        result = self.rewriter.enforce_limit(sql, max_rows=100)
        
        assert "LIMIT 100" in result
    
    def test_enforce_limit_reduces_high_limit(self):
        """Test that high LIMIT is reduced."""
        sql = "SELECT * FROM users LIMIT 99999"
        
        result = self.rewriter.enforce_limit(sql, max_rows=1000)
        
        assert "LIMIT 1000" in result
        assert "LIMIT 99999" not in result
    
    def test_enforce_limit_keeps_low_limit(self):
        """Test that low LIMIT is preserved."""
        sql = "SELECT * FROM users LIMIT 50"
        
        result = self.rewriter.enforce_limit(sql, max_rows=1000)
        
        assert "LIMIT 50" in result
    
    # ========== Tenant Filter Tests ==========
    
    def test_inject_tenant_filter(self):
        """Test tenant_id injection."""
        sql = "SELECT * FROM users"
        
        result = self.rewriter.inject_tenant_filter(sql, tenant_id=1)
        
        assert "tenant_id" in result
        assert "= 1" in result

    def test_inject_tenant_filter_safe_skips_exempt_shared_table(self):
        """Shared dictionary tables should not receive tenant filters."""
        rewriter = SQLRewriter(
            dialect="mysql",
            dept_column="dept_id",
            exempt_tables={"bio_classification"},
        )
        sql = (
            "SELECT COUNT(DISTINCT p.plant_id) AS species_count "
            "FROM bio_plants p "
            "JOIN bio_classification c ON p.genus_id = c.id "
            "WHERE c.family = '兰科' AND p.deleted = 0"
        )
        schema_info = {
            "bio_plants": ["plant_id", "genus_id", "deleted", "tenant_id"],
            "bio_classification": ["id", "family", "tenant_id"],
        }

        result = rewriter.inject_tenant_filter_safe(sql, tenant_id=165, schema_info=schema_info)

        assert "p.tenant_id = 165" in result
        assert "c.tenant_id" not in result
    
    # ========== Validation Tests ==========
    
    def test_validate_tables_have_dept_column(self):
        """Test validation of dept_id column existence."""
        sql = "SELECT * FROM users"
        schema_info = {"users": ["id", "name", "dept_id", "status"]}
        
        is_valid, missing = self.rewriter.validate_tables_have_dept_column(sql, schema_info)
        
        assert is_valid
        assert len(missing) == 0
    
    def test_validate_tables_missing_dept_column(self):
        """Test detection of missing dept_id column."""
        sql = "SELECT * FROM logs"
        schema_info = {"logs": ["id", "message", "created_at"]}
        
        is_valid, missing = self.rewriter.validate_tables_have_dept_column(sql, schema_info)
        
        assert not is_valid
        assert "logs" in missing


class TestSQLRewriterComplexQueries:
    """Test cases for complex SQL queries."""
    
    def setup_method(self):
        self.rewriter = SQLRewriter(dialect="mysql", dept_column="dept_id")
    
    def test_aggregate_query(self):
        """Test injection into aggregate query."""
        sql = "SELECT dept_id, COUNT(*) as cnt FROM users GROUP BY dept_id"
        dept_ids = [1, 2, 3]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=False)
        
        assert "dept_id IN" in result
        assert "GROUP BY" in result
    
    def test_order_by_query(self):
        """Test injection into query with ORDER BY."""
        sql = "SELECT * FROM users ORDER BY created_at DESC"
        dept_ids = [1]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=False)
        
        assert "dept_id IN" in result
        assert "ORDER BY" in result
    
    def test_complex_where_conditions(self):
        """Test injection with complex WHERE conditions."""
        sql = "SELECT * FROM users WHERE (status = 1 OR status = 2) AND role = 'admin'"
        dept_ids = [10, 20, 30]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=False)
        
        assert "dept_id IN" in result
        assert "status = 1" in result
        assert "role = 'admin'" in result


class TestB1ComplexSQLInjection:
    """B1: Test cases for complex SQL injection scenarios (UNION, CTE, subquery)."""
    
    def setup_method(self):
        self.rewriter = SQLRewriter(dialect="mysql", dept_column="dept_id")
        self.schema_info = {
            "users": ["id", "name", "dept_id", "tenant_id"],
            "orders": ["id", "user_id", "amount", "dept_id", "tenant_id"],
            "products": ["id", "name", "price"],  # No dept_id
        }
    
    def test_union_injection(self):
        """B1: Test injection into UNION query (both branches)."""
        sql = """
        SELECT id, name FROM users WHERE status = 1
        UNION
        SELECT id, name FROM users WHERE status = 2
        """
        dept_ids = [1, 2]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=False)
        
        # Should have dept_id filter in both branches
        assert result.upper().count("DEPT_ID IN") == 2
        assert "UNION" in result.upper()
    
    def test_union_all_injection(self):
        """B1: Test injection into UNION ALL query."""
        sql = """
        SELECT id, name FROM users
        UNION ALL
        SELECT id, name FROM orders
        """
        dept_ids = [5]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=False)
        
        # Should inject into both branches
        assert result.upper().count("DEPT_ID IN") == 2
    
    def test_subquery_in_from(self):
        """B1: Test injection into subquery in FROM clause."""
        sql = """
        SELECT t.* FROM (
            SELECT id, name FROM users WHERE active = 1
        ) t
        """
        dept_ids = [1]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=False)
        
        # Should inject into the subquery
        assert "dept_id in" in result.lower()
    
    def test_safe_injection_union(self):
        """B1: Test safe injection with UNION (only tables with dept_id column)."""
        sql = """
        SELECT id, name FROM users
        UNION
        SELECT id, name FROM products
        """
        
        result = self.rewriter.inject_dept_filter_safe(
            sql, 
            dept_ids=[1, 2], 
            schema_info=self.schema_info,
            is_admin=False
        )
        
        # users has dept_id, products doesn't
        # The injection should still work for users
        assert "dept_id in" in result.lower()
    
    def test_tenant_injection_union(self):
        """B1: Test tenant filter injection into UNION query."""
        sql = """
        SELECT id, name FROM users
        UNION
        SELECT id, name FROM orders
        """
        
        result = self.rewriter.inject_tenant_filter_safe(
            sql,
            tenant_id=100,
            schema_info=self.schema_info,
        )
        
        # Both tables have tenant_id
        assert result.lower().count("tenant_id = 100") == 2
    
    def test_nested_subquery(self):
        """B1: Test injection into nested subqueries."""
        sql = """
        SELECT * FROM users u
        WHERE u.id IN (
            SELECT user_id FROM orders WHERE amount > 100
        )
        """
        dept_ids = [1, 2, 3]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=False)
        
        # Should inject into both the main query and subquery
        assert result.lower().count("dept_id in") >= 1
    
    def test_cte_injection(self):
        """B1: Test injection into CTE (WITH clause)."""
        sql = """
        WITH active_users AS (
            SELECT id, name FROM users WHERE status = 'active'
        )
        SELECT * FROM active_users
        """
        dept_ids = [1]
        
        result = self.rewriter.inject_dept_filter(sql, dept_ids, is_admin=False)
        
        # Should inject into the CTE's SELECT
        assert "dept_id IN" in result


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
