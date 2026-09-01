"""
Unit tests for Schema Linker

Tests the schema linking functionality for Text2SQL.
"""

import pytest
from app.text2sql.schema_linker import (
    SchemaLinker,
    SchemaLinkerConfig,
    BiodiversitySynonyms,
    LinkedSchema,
    get_schema_linker
)
from app.datasource.models import TableSchema, ColumnInfo


# Test fixtures
@pytest.fixture
def sample_tables():
    """Create sample tables for testing."""
    return [
        TableSchema(
            name="bio_species",
            comment="物种基础信息表",
            columns=[
                ColumnInfo(name="id", type="BIGINT", is_primary_key=True),
                ColumnInfo(name="species_name", type="VARCHAR(255)", comment="物种名称"),
                ColumnInfo(name="scientific_name", type="VARCHAR(255)", comment="学名"),
                ColumnInfo(name="family_id", type="BIGINT", comment="科ID"),
                ColumnInfo(name="dept_id", type="BIGINT", comment="部门ID"),
                ColumnInfo(name="tenant_id", type="BIGINT", comment="租户ID"),
            ],
            primary_keys=["id"],
            foreign_keys={"family_id": "bio_classification.id"}
        ),
        TableSchema(
            name="bio_classification",
            comment="分类信息表",
            columns=[
                ColumnInfo(name="id", type="BIGINT", is_primary_key=True),
                ColumnInfo(name="family", type="VARCHAR(100)", comment="科名"),
                ColumnInfo(name="genus", type="VARCHAR(100)", comment="属名"),
                ColumnInfo(name="order_name", type="VARCHAR(100)", comment="目名"),
                ColumnInfo(name="dept_id", type="BIGINT"),
            ],
            primary_keys=["id"],
            foreign_keys={}
        ),
        TableSchema(
            name="bio_plants",
            comment="植物信息表",
            columns=[
                ColumnInfo(name="id", type="BIGINT", is_primary_key=True),
                ColumnInfo(name="plant_name", type="VARCHAR(255)", comment="植物名称"),
                ColumnInfo(name="species_id", type="BIGINT"),
                ColumnInfo(name="location_id", type="BIGINT"),
                ColumnInfo(name="observation_date", type="DATE"),
            ],
            primary_keys=["id"],
            foreign_keys={"species_id": "bio_species.id"}
        ),
        TableSchema(
            name="bio_animals",
            comment="动物信息表",
            columns=[
                ColumnInfo(name="id", type="BIGINT", is_primary_key=True),
                ColumnInfo(name="animal_name", type="VARCHAR(255)", comment="动物名称"),
                ColumnInfo(name="species_id", type="BIGINT"),
                ColumnInfo(name="habitat", type="VARCHAR(255)", comment="栖息地"),
            ],
            primary_keys=["id"],
            foreign_keys={"species_id": "bio_species.id"}
        ),
        TableSchema(
            name="bio_locations",
            comment="地点信息表",
            columns=[
                ColumnInfo(name="id", type="BIGINT", is_primary_key=True),
                ColumnInfo(name="name", type="VARCHAR(255)", comment="地点名称"),
                ColumnInfo(name="longitude", type="DECIMAL(10,6)", comment="经度"),
                ColumnInfo(name="latitude", type="DECIMAL(10,6)", comment="纬度"),
                ColumnInfo(name="altitude", type="INT", comment="海拔"),
            ],
            primary_keys=["id"],
            foreign_keys={}
        ),
        TableSchema(
            name="system_config",
            comment="系统配置表",
            columns=[
                ColumnInfo(name="id", type="BIGINT", is_primary_key=True),
                ColumnInfo(name="config_key", type="VARCHAR(255)"),
                ColumnInfo(name="config_value", type="TEXT"),
            ],
            primary_keys=["id"],
            foreign_keys={}
        ),
    ]


@pytest.fixture
def schema_linker():
    """Create schema linker instance."""
    config = SchemaLinkerConfig(
        top_k=5,
        min_score=0.1,
        enable_synonyms=True,
        enable_jieba=True
    )
    return SchemaLinker(config)


class TestBiodiversitySynonyms:
    """Test synonym table."""
    
    def test_get_table_matches_species(self):
        """Test table matching for '物种'."""
        matches = BiodiversitySynonyms.get_table_matches("物种")
        assert "bio_species" in matches
        assert "species" in matches
    
    def test_get_table_matches_plant(self):
        """Test table matching for '植物'."""
        matches = BiodiversitySynonyms.get_table_matches("植物")
        assert "bio_plants" in matches
    
    def test_get_table_matches_family(self):
        """Test table matching for '科'."""
        matches = BiodiversitySynonyms.get_table_matches("科")
        assert "bio_classification" in matches
    
    def test_get_column_matches_name(self):
        """Test column matching for '名称'."""
        matches = BiodiversitySynonyms.get_column_matches("名称")
        assert "name" in matches
        assert "species_name" in matches
    
    def test_get_column_matches_location(self):
        """Test column matching for '经度'."""
        matches = BiodiversitySynonyms.get_column_matches("经度")
        assert "longitude" in matches


class TestSchemaLinker:
    """Test schema linker functionality."""
    
    def test_extract_keywords_chinese(self, schema_linker):
        """Test keyword extraction from Chinese question."""
        question = "查询所有物种的数量"
        keywords = schema_linker.extract_keywords(question)
        assert len(keywords) > 0
        assert "物种" in keywords or "查询" in keywords
    
    def test_extract_keywords_mixed(self, schema_linker):
        """Test keyword extraction from mixed language question."""
        question = "统计bio_species表的记录数"
        keywords = schema_linker.extract_keywords(question)
        assert "bio_species" in keywords
    
    def test_link_species_query(self, schema_linker, sample_tables):
        """Test linking for species query."""
        question = "查询所有物种信息"
        result = schema_linker.link(question, sample_tables)
        
        assert isinstance(result, LinkedSchema)
        assert len(result.tables) > 0
        
        # bio_species should be in results
        table_names = [t.name for t in result.tables]
        assert "bio_species" in table_names
    
    def test_link_plant_query(self, schema_linker, sample_tables):
        """Test linking for plant query."""
        question = "统计各科植物的数量"
        result = schema_linker.link(question, sample_tables)
        
        table_names = [t.name for t in result.tables]
        # Should include plant and classification tables
        assert "bio_plants" in table_names or "bio_classification" in table_names
    
    def test_link_location_query(self, schema_linker, sample_tables):
        """Test linking for location query."""
        question = "查询海拔最高的地点"
        result = schema_linker.link(question, sample_tables)
        
        table_names = [t.name for t in result.tables]
        assert "bio_locations" in table_names
    
    def test_link_top_k_limit(self, schema_linker, sample_tables):
        """Test top_k limiting."""
        question = "查询所有数据"
        result = schema_linker.link(question, sample_tables, top_k=3)
        
        assert len(result.tables) <= 3
    
    def test_link_with_fallback(self, schema_linker, sample_tables):
        """Test fallback when no matches."""
        question = "xyzabc不存在的查询"
        result = schema_linker.link_with_fallback(
            question, 
            sample_tables,
            fallback_to_all=True,
            max_fallback_tables=3
        )
        
        # Should return fallback tables
        assert len(result.tables) > 0
        assert result.linking_method == "fallback"
    
    def test_link_no_fallback(self, schema_linker, sample_tables):
        """Test no fallback when disabled."""
        question = "xyzabc不存在的查询"
        result = schema_linker.link_with_fallback(
            question,
            sample_tables,
            fallback_to_all=False
        )
        
        # Should return empty or minimal results
        if result.tables:
            assert result.linking_method != "fallback"
    
    def test_relevance_scores(self, schema_linker, sample_tables):
        """Test relevance scores are calculated."""
        question = "查询bio_species物种表"
        result = schema_linker.link(question, sample_tables)
        
        assert "bio_species" in result.relevance_scores
        assert result.relevance_scores["bio_species"] > 0
    
    def test_matched_keywords(self, schema_linker, sample_tables):
        """Test matched keywords are recorded."""
        question = "查询bio_species物种表"
        result = schema_linker.link(question, sample_tables)
        
        if "bio_species" in result.matched_keywords:
            assert len(result.matched_keywords["bio_species"]) > 0


class TestSchemaLinkerPrompt:
    """Test prompt generation."""
    
    def test_to_prompt_basic(self, schema_linker, sample_tables):
        """Test basic prompt generation."""
        question = "查询物种信息"
        result = schema_linker.link(question, sample_tables)
        prompt = schema_linker.to_prompt(result)
        
        assert "### 相关数据库表结构" in prompt
        assert "**表:" in prompt
    
    def test_to_prompt_with_scores(self, schema_linker, sample_tables):
        """Test prompt generation with scores."""
        question = "查询物种信息"
        result = schema_linker.link(question, sample_tables)
        prompt = schema_linker.to_prompt(result, include_scores=True)
        
        assert "相关度:" in prompt
        assert "共扫描" in prompt


class TestSchemaLinkerSingleton:
    """Test singleton pattern."""
    
    def test_get_schema_linker_singleton(self):
        """Test singleton returns same instance."""
        linker1 = get_schema_linker()
        linker2 = get_schema_linker()
        
        assert linker1 is linker2


class TestSchemaLinkerEdgeCases:
    """Test edge cases."""
    
    def test_empty_question(self, schema_linker, sample_tables):
        """Test with empty question."""
        result = schema_linker.link("", sample_tables)
        # Should return empty or minimal results
        assert isinstance(result, LinkedSchema)
    
    def test_empty_tables(self, schema_linker):
        """Test with empty tables list."""
        result = schema_linker.link("查询物种", [])
        assert len(result.tables) == 0
    
    def test_special_characters(self, schema_linker, sample_tables):
        """Test with special characters in question."""
        question = "查询物种！@#$%^&*()"
        result = schema_linker.link(question, sample_tables)
        # Should still work
        assert isinstance(result, LinkedSchema)
    
    def test_very_long_question(self, schema_linker, sample_tables):
        """Test with very long question."""
        question = "查询物种 " * 100
        result = schema_linker.link(question, sample_tables)
        assert isinstance(result, LinkedSchema)


class TestSchemaLinkerLLMRefine:
    """Test Phase 5B LLM refine async path."""

    def test_alink_with_llm_refine_success(self, sample_tables, monkeypatch):
        class DummyResp:
            def __init__(self, content: str):
                self.content = content

        class DummyManager:
            async def generate_with_fallback(self, *args, **kwargs):
                return DummyResp('["bio_locations", "bio_species"]')

        from app.rag import llm as llm_mod

        monkeypatch.setattr(llm_mod, "get_llm_manager", lambda: DummyManager())

        linker = SchemaLinker(
            SchemaLinkerConfig(
                top_k=2,
                candidate_k=5,
                enable_synonyms=True,
                enable_jieba=True,
                enable_llm_refine=True,
            )
        )

        import asyncio

        result = asyncio.run(linker.alink_with_fallback(
            question="查询海拔最高的地点",
            tables=sample_tables,
            top_k=2,
            fallback_to_all=True,
            max_fallback_tables=3,
        ))

        assert result.linking_method in {"llm_refine", "llm_refine_fallback", "candidate_only"}
        assert len(result.tables) == 2
        names = [t.name for t in result.tables]
        assert "bio_locations" in names

    def test_alink_with_llm_refine_invalid_output_fallback(self, sample_tables, monkeypatch):
        class DummyResp:
            def __init__(self, content: str):
                self.content = content

        class DummyManager:
            async def generate_with_fallback(self, *args, **kwargs):
                return DummyResp("not a json")

        from app.rag import llm as llm_mod

        monkeypatch.setattr(llm_mod, "get_llm_manager", lambda: DummyManager())

        linker = SchemaLinker(
            SchemaLinkerConfig(
                top_k=2,
                candidate_k=5,
                enable_synonyms=True,
                enable_jieba=True,
                enable_llm_refine=True,
            )
        )

        import asyncio

        result = asyncio.run(linker.alink_with_fallback(
            question="查询所有物种信息",
            tables=sample_tables,
            top_k=2,
            fallback_to_all=True,
            max_fallback_tables=3,
        ))
        assert len(result.tables) == 2


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
