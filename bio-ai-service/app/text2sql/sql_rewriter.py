"""
SQL Rewriter for Row-level Permission Injection
Uses sqlglot for AST-based SQL transformation to inject dept_id filters.

Reference: DB-GPT schema linking patterns
"""

import logging
from typing import List, Optional, Set

import sqlglot
from sqlglot import exp
from sqlglot.errors import ParseError

logger = logging.getLogger(__name__)


class SQLRewriter:
    """
    SQL Rewriter for injecting row-level permission filters.
    
    Uses sqlglot AST transformation to inject `dept_id IN (...)` conditions
    for all tables in the SQL query.
    """
    
    def __init__(
        self,
        dialect: str = "mysql",
        dept_column: str = "dept_id",
        exempt_tables: Optional[Set[str]] = None
    ):
        """
        Initialize SQL Rewriter.
        
        Args:
            dialect: SQL dialect (mysql, postgres, etc.)
            dept_column: Column name for department filtering
            exempt_tables: Set of table names to skip permission injection
        """
        self.dialect = dialect
        self.dept_column = dept_column
        self.exempt_tables = exempt_tables or set()
    
    def inject_dept_filter(
        self,
        sql: str,
        dept_ids: List[int],
        is_admin: bool = False
    ) -> str:
        """
        Inject dept_id filter into SQL query.
        
        B1 Enhancement: Now handles UNIONs, CTEs, and subqueries by injecting
        into each SELECT with only the tables that SELECT references.
        
        Args:
            sql: Original SQL query
            dept_ids: List of department IDs user can access
            is_admin: If True, skip dept_id injection
            
        Returns:
            Modified SQL with dept_id filter injected
            
        Raises:
            ValueError: If SQL parsing fails
        """
        if is_admin:
            logger.debug("Admin user, skipping dept_id injection")
            return sql
        
        if not dept_ids:
            raise ValueError("dept_ids cannot be empty for non-admin users")
        
        try:
            ast = sqlglot.parse_one(sql, dialect=self.dialect)
        except ParseError as e:
            logger.error(f"Failed to parse SQL: {e}")
            raise ValueError(f"Invalid SQL syntax: {e}")
        
        # B1: Inject into each SELECT with its own tables
        modified_ast = self._inject_dept_filter_all_selects(ast, dept_ids)
        
        result = modified_ast.sql(dialect=self.dialect)
        logger.info(f"Injected dept_id filter into SQL")
        return result
    
    def _inject_dept_filter_all_selects(
        self,
        ast: exp.Expression,
        dept_ids: List[int],
        schema_info: dict = None,
    ) -> exp.Expression:
        """
        B1: Inject dept filter into all SELECT statements, each with its own tables.
        """
        selects = list(ast.find_all(exp.Select))
        
        for select in selects:
            # Collect tables only from this SELECT (not nested ones)
            tables = self._collect_tables_from_select(select)
            
            conditions = []
            for table_name, alias in tables:
                if table_name.lower() in self.exempt_tables:
                    continue
                
                # If schema_info provided, check if table has dept_column
                if schema_info:
                    table_lower = (table_name or "").lower()
                    columns = [c.lower() for c in schema_info.get(table_lower, [])]
                    if self.dept_column.lower() not in columns:
                        continue
                
                table_ref = alias or table_name
                conditions.append(self._build_dept_condition(table_ref, dept_ids))
            
            if conditions:
                combined = conditions[0]
                for cond in conditions[1:]:
                    combined = exp.And(this=combined, expression=cond)
                self._inject_into_select(select, combined)
        
        return ast
    
    def _collect_tables_from_select(self, select: exp.Select) -> List[tuple]:
        """
        B1: Collect tables only from a specific SELECT's FROM/JOIN clauses (not nested subqueries).
        """
        tables = []
        
        # Iterate through all Table nodes that are direct descendants of this SELECT
        for table in select.find_all(exp.Table):
            # Find the closest SELECT ancestor of this table
            closest_select = table.find_ancestor(exp.Select)
            
            # Only include if this table's closest SELECT is our target SELECT
            if closest_select == select:
                tables.append((table.name, table.alias if table.alias else None))
        
        return tables

    def inject_dept_filter_safe(
        self,
        sql: str,
        dept_ids: List[int],
        schema_info: dict,
        is_admin: bool = False,
    ) -> str:
        """Inject dept filter only for tables that have dept_column.

        B1 Enhancement: Now handles UNIONs, CTEs, and subqueries.
        This avoids breaking JOIN queries where some dimension tables do not have dept_id.
        """
        if is_admin:
            logger.debug("Admin user, skipping dept_id injection")
            return sql

        if not dept_ids:
            raise ValueError("dept_ids cannot be empty for non-admin users")

        try:
            ast = sqlglot.parse_one(sql, dialect=self.dialect)
        except ParseError as e:
            logger.error(f"Failed to parse SQL: {e}")
            raise ValueError(f"Invalid SQL syntax: {e}")

        # B1: Use the enhanced method that handles all SELECTs
        modified_ast = self._inject_dept_filter_all_selects(ast, dept_ids, schema_info)
        return modified_ast.sql(dialect=self.dialect)
    
    def _collect_tables(self, ast: exp.Expression) -> List[tuple]:
        """
        Collect all table references from the AST.
        
        Returns:
            List of (table_name, alias) tuples
        """
        tables = []
        
        for table in ast.find_all(exp.Table):
            table_name = table.name
            alias = table.alias if table.alias else None
            tables.append((table_name, alias))
        
        return tables
    
    def _build_dept_condition(self, table_ref: str, dept_ids: List[int]) -> exp.In:
        """
        Build dept_id IN (...) condition for a table.
        
        Args:
            table_ref: Table name or alias to prefix the column
            dept_ids: List of department IDs
            
        Returns:
            sqlglot In expression
        """
        column = exp.Column(
            this=exp.Identifier(this=self.dept_column, quoted=False),
            table=exp.Identifier(this=table_ref, quoted=False)
        )
        
        values = [exp.Literal.number(d) for d in dept_ids]
        
        return exp.In(this=column, expressions=values)
    
    def _inject_where_condition(
        self,
        ast: exp.Expression,
        condition: exp.Expression
    ) -> exp.Expression:
        """
        Inject condition into the WHERE clause of the query.
        
        B1 Enhancement: Now handles UNIONs, CTEs, and subqueries by injecting
        into all SELECT statements in the AST.
        
        Args:
            ast: Original AST
            condition: Condition to inject
            
        Returns:
            Modified AST
        """
        # B1: Find ALL SELECT statements (handles UNION, subqueries)
        selects = list(ast.find_all(exp.Select))
        
        if not selects:
            logger.warning("No SELECT found, returning original")
            return ast
        
        # Inject into each SELECT
        for select in selects:
            # Skip subqueries that are part of IN/EXISTS clauses (they may not have same tables)
            # We inject into main selects and UNION branches
            self._inject_into_select(select, condition)
        
        return ast
    
    def _inject_into_select(
        self,
        select: exp.Select,
        condition: exp.Expression
    ) -> None:
        """
        Inject condition into a single SELECT statement's WHERE clause.
        
        Args:
            select: SELECT expression
            condition: Condition to inject (will be cloned)
        """
        # Clone condition to avoid sharing references between SELECT statements
        cloned_condition = condition.copy()
        
        # Get existing WHERE clause
        where = select.args.get("where")
        
        if where:
            # Combine with existing WHERE using AND
            new_condition = exp.And(this=where.this, expression=cloned_condition)
            where.set("this", new_condition)
        else:
            # Create new WHERE clause
            new_where = exp.Where(this=cloned_condition)
            select.set("where", new_where)
    
    def inject_tenant_filter(
        self,
        sql: str,
        tenant_id: int,
        tenant_column: str = "tenant_id"
    ) -> str:
        """
        Inject tenant_id filter into SQL query.
        
        Args:
            sql: Original SQL query
            tenant_id: Tenant ID to filter by
            tenant_column: Column name for tenant filtering
            
        Returns:
            Modified SQL with tenant_id filter injected
        """
        try:
            ast = sqlglot.parse_one(sql, dialect=self.dialect)
        except ParseError as e:
            logger.error(f"Failed to parse SQL: {e}")
            raise ValueError(f"Invalid SQL syntax: {e}")
        
        tables = self._collect_tables(ast)
        
        conditions = []
        for table_name, alias in tables:
            if table_name.lower() in self.exempt_tables:
                continue
            
            table_ref = alias or table_name
            column = exp.Column(
                this=exp.Identifier(this=tenant_column, quoted=False),
                table=exp.Identifier(this=table_ref, quoted=False)
            )
            condition = exp.EQ(this=column, expression=exp.Literal.number(tenant_id))
            conditions.append(condition)
        
        if not conditions:
            return sql
        
        combined = conditions[0]
        for cond in conditions[1:]:
            combined = exp.And(this=combined, expression=cond)
        
        modified_ast = self._inject_where_condition(ast, combined)
        return modified_ast.sql(dialect=self.dialect)

    def inject_tenant_filter_safe(
        self,
        sql: str,
        tenant_id: int,
        schema_info: dict,
        tenant_column: str = "tenant_id",
    ) -> str:
        """Inject tenant filter only for tables that have tenant_column.

        B1 Enhancement: Now handles UNIONs, CTEs, and subqueries.
        This avoids breaking queries against tables that don't have tenant_id.
        """
        try:
            ast = sqlglot.parse_one(sql, dialect=self.dialect)
        except ParseError as e:
            raise ValueError(f"Invalid SQL syntax: {e}")

        # B1: Use the enhanced method that handles all SELECTs
        modified_ast = self._inject_tenant_filter_all_selects(
            ast, tenant_id, schema_info, tenant_column
        )
        return modified_ast.sql(dialect=self.dialect)
    
    def _inject_tenant_filter_all_selects(
        self,
        ast: exp.Expression,
        tenant_id: int,
        schema_info: dict,
        tenant_column: str = "tenant_id",
    ) -> exp.Expression:
        """
        B1: Inject tenant filter into all SELECT statements, each with its own tables.
        """
        selects = list(ast.find_all(exp.Select))
        
        for select in selects:
            tables = self._collect_tables_from_select(select)
            
            conditions = []
            for table_name, alias in tables:
                if table_name.lower() in self.exempt_tables:
                    continue
                
                table_lower = (table_name or "").lower()
                columns = [c.lower() for c in schema_info.get(table_lower, [])]
                if tenant_column.lower() not in columns:
                    continue
                
                table_ref = alias or table_name
                column = exp.Column(
                    this=exp.Identifier(this=tenant_column, quoted=False),
                    table=exp.Identifier(this=table_ref, quoted=False)
                )
                condition = exp.EQ(this=column, expression=exp.Literal.number(tenant_id))
                conditions.append(condition)
            
            if conditions:
                combined = conditions[0]
                for cond in conditions[1:]:
                    combined = exp.And(this=combined, expression=cond)
                self._inject_into_select(select, combined)
        
        return ast
    
    def enforce_limit(self, sql: str, max_rows: int = 10000) -> str:
        """
        Ensure SQL has a LIMIT clause, add or reduce if needed.
        
        Args:
            sql: Original SQL query
            max_rows: Maximum allowed rows
            
        Returns:
            SQL with enforced LIMIT
        """
        try:
            ast = sqlglot.parse_one(sql, dialect=self.dialect)
        except ParseError as e:
            raise ValueError(f"Invalid SQL syntax: {e}")
        
        select = ast.find(exp.Select)
        if not select:
            return sql
        
        limit = select.find(exp.Limit)
        
        if limit:
            # Check if existing limit is too high
            try:
                existing_limit = int(limit.expression.this)
                if existing_limit > max_rows:
                    limit.set("expression", exp.Literal.number(max_rows))
            except (ValueError, AttributeError):
                pass
        else:
            # Add LIMIT clause
            select.set("limit", exp.Limit(expression=exp.Literal.number(max_rows)))
        
        return ast.sql(dialect=self.dialect)
    
    def validate_tables_have_dept_column(
        self,
        sql: str,
        schema_info: dict
    ) -> tuple:
        """
        Validate that all tables in SQL have dept_id column.
        
        Args:
            sql: SQL query
            schema_info: Dict of {table_name: [column_names]}
            
        Returns:
            Tuple of (is_valid, missing_tables)
        """
        try:
            ast = sqlglot.parse_one(sql, dialect=self.dialect)
        except ParseError:
            return False, []
        
        tables = self._collect_tables(ast)
        missing = []
        
        for table_name, _ in tables:
            if table_name.lower() in self.exempt_tables:
                continue
            
            table_lower = table_name.lower()
            if table_lower not in schema_info:
                # Table not in schema, can't validate
                continue
            
            columns = [c.lower() for c in schema_info[table_lower]]
            if self.dept_column.lower() not in columns:
                missing.append(table_name)
        
        return len(missing) == 0, missing
