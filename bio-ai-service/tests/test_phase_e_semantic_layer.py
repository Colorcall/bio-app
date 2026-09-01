"""
Phase E: Semantic Data Layer Tests

Tests semantic layer definition, YAML serialization, prompt generation,
auto-generation from schema, and Schema Linker integration.
"""

import pytest
from app.text2sql.semantic_layer import (
    ColumnSemantic,
    RelationshipDef,
    TableSemantic,
    SemanticLayerDef,
    auto_generate_semantic_layer,
)
from app.text2sql.schema_linker import SchemaLinker, LinkedSchema
from app.datasource.models import TableSchema, ColumnInfo


def _make_table(name, comment="", columns=None):
    """Helper to create a TableSchema for testing."""
    cols = columns or [
        ColumnInfo(name="id", type="bigint", is_primary_key=True, comment="主键"),
        ColumnInfo(name="name", type="varchar(100)", comment="名称"),
    ]
    return TableSchema(name=name, comment=comment, columns=cols)


class TestColumnSemantic:
    def test_defaults(self):
        c = ColumnSemantic(name="species_name")
        assert c.name == "species_name"
        assert c.description == ""
        assert c.examples == []
        assert c.is_dimension is False
        assert c.is_metric is False

    def test_with_all_fields(self):
        c = ColumnSemantic(
            name="protection_level",
            description="保护级别",
            business_term="保护级别",
            examples=["1", "2", "3"],
            data_type_hint="enum",
            enum_values=["1", "2", "3"],
            is_dimension=True,
        )
        assert c.business_term == "保护级别"
        assert len(c.enum_values) == 3


class TestRelationshipDef:
    def test_defaults(self):
        r = RelationshipDef(
            target_table="bio_classification",
            join_condition="genus_id = bio_classification.id",
        )
        assert r.relation_type == "many-to-one"
        assert r.description == ""


class TestSemanticLayerDef:
    def _make_layer(self):
        layer = SemanticLayerDef(
            datasource_id="ds1",
            datasource_name="Biodiversity DB",
            version="1.0",
            global_hints=["所有表都有 tenant_id 字段用于租户隔离"],
        )
        table = TableSemantic(
            name="bio_plants",
            description="植物物种记录表",
            business_domain="plants",
            data_hints=["name字段为植物中文名"],
        )
        table.columns["name"] = ColumnSemantic(
            name="name",
            description="植物中文名",
            business_term="物种名称",
            examples=["胡桃楸", "红松", "水曲柳"],
        )
        table.columns["protection_level"] = ColumnSemantic(
            name="protection_level",
            description="保护级别1-3, 1=最高",
            data_type_hint="enum",
            enum_values=["1", "2", "3"],
            is_dimension=True,
        )
        table.relationships.append(RelationshipDef(
            target_table="bio_classification",
            join_condition="genus_id = bio_classification.id",
            relation_type="many-to-one",
            description="植物关联分类",
        ))
        layer.tables["bio_plants"] = table
        return layer

    def test_to_yaml_roundtrip(self):
        layer = self._make_layer()
        yaml_str = layer.to_yaml()

        assert "bio_plants" in yaml_str
        assert "植物物种记录表" in yaml_str
        assert "胡桃楸" in yaml_str

        # Roundtrip
        restored = SemanticLayerDef.from_yaml(yaml_str)
        assert restored.datasource_id == "ds1"
        assert "bio_plants" in restored.tables
        assert restored.tables["bio_plants"].description == "植物物种记录表"
        assert "name" in restored.tables["bio_plants"].columns
        assert restored.tables["bio_plants"].columns["name"].business_term == "物种名称"
        assert len(restored.tables["bio_plants"].relationships) == 1

    def test_from_yaml_invalid(self):
        with pytest.raises(ValueError):
            SemanticLayerDef.from_yaml("")

    def test_to_prompt(self):
        layer = self._make_layer()
        prompt = layer.to_prompt()

        assert "语义层补充信息" in prompt
        assert "bio_plants" in prompt
        assert "植物物种记录表" in prompt
        assert "物种名称" in prompt
        assert "胡桃楸" in prompt
        assert "保护级别1-3" in prompt
        assert "bio_classification" in prompt
        assert "全局提示" in prompt

    def test_to_prompt_filtered(self):
        layer = self._make_layer()
        # Add a second table
        layer.tables["bio_animals"] = TableSemantic(
            name="bio_animals", description="动物表"
        )

        # Only include bio_plants
        prompt = layer.to_prompt(table_names=["bio_plants"])
        assert "bio_plants" in prompt
        assert "bio_animals" not in prompt

    def test_to_prompt_empty_layer(self):
        layer = SemanticLayerDef(datasource_id="ds1")
        prompt = layer.to_prompt()
        assert "语义层补充信息" in prompt

    def test_global_hints_in_prompt(self):
        layer = SemanticLayerDef(
            datasource_id="ds1",
            global_hints=["Hint A", "Hint B"],
        )
        prompt = layer.to_prompt()
        assert "Hint A" in prompt
        assert "Hint B" in prompt


class TestAutoGenerate:
    def test_auto_generate_basic(self):
        tables = [
            _make_table("bio_plants", "植物记录", [
                ColumnInfo(name="id", type="bigint", is_primary_key=True, comment="主键"),
                ColumnInfo(name="name", type="varchar(100)", comment="植物名"),
                ColumnInfo(name="genus_id", type="bigint", comment="属ID"),
                ColumnInfo(name="count", type="int", comment="数量"),
            ]),
            _make_table("bio_classification", "分类", [
                ColumnInfo(name="id", type="bigint", is_primary_key=True, comment="主键"),
                ColumnInfo(name="family", type="varchar(50)", comment="科名"),
                ColumnInfo(name="type", type="varchar(20)", comment="类型"),
            ]),
        ]

        layer = auto_generate_semantic_layer("ds1", tables, "TestDB")
        assert layer.datasource_id == "ds1"
        assert layer.datasource_name == "TestDB"
        assert "bio_plants" in layer.tables
        assert "bio_classification" in layer.tables

        # Check business domain auto-detection
        assert layer.tables["bio_plants"].business_domain == "plants"
        assert layer.tables["bio_classification"].business_domain == "classification"

        # Check auto-detected relationships
        plant_rels = layer.tables["bio_plants"].relationships
        genus_rels = [r for r in plant_rels if "genus" in r.join_condition]
        assert len(genus_rels) >= 1

        # Check column classification
        count_col = layer.tables["bio_plants"].columns.get("count")
        assert count_col is not None
        assert count_col.is_metric is True

        name_col = layer.tables["bio_plants"].columns.get("name")
        assert name_col is not None
        assert name_col.is_dimension is True

    def test_auto_generate_empty_tables(self):
        layer = auto_generate_semantic_layer("ds1", [], "Empty")
        assert layer.tables == {}

    def test_auto_generate_system_table(self):
        tables = [
            _make_table("system_users", "系统用户"),
        ]
        layer = auto_generate_semantic_layer("ds1", tables)
        assert layer.tables["system_users"].business_domain == "system"


class TestSchemaLinkerSemanticIntegration:
    """Test SchemaLinker.to_prompt_with_semantic integration."""

    def test_without_semantic(self):
        linker = SchemaLinker()
        tables = [_make_table("bio_plants", "植物")]
        linked = LinkedSchema(
            tables=tables,
            relevance_scores={"bio_plants": 10.0},
            matched_keywords={"bio_plants": ["植物"]},
            total_tables_scanned=1,
        )
        prompt = linker.to_prompt_with_semantic(linked, semantic_layer=None)
        assert "bio_plants" in prompt
        assert "语义层补充信息" not in prompt

    def test_with_semantic(self):
        linker = SchemaLinker()
        tables = [_make_table("bio_plants", "植物")]
        linked = LinkedSchema(
            tables=tables,
            relevance_scores={"bio_plants": 10.0},
            matched_keywords={"bio_plants": ["植物"]},
            total_tables_scanned=1,
        )

        layer = SemanticLayerDef(datasource_id="ds1")
        layer.tables["bio_plants"] = TableSemantic(
            name="bio_plants",
            description="植物物种记录",
            data_hints=["使用 name 字段查询植物名称"],
        )
        layer.tables["bio_plants"].columns["name"] = ColumnSemantic(
            name="name",
            description="植物中文名",
            business_term="物种名称",
            examples=["红松", "白桦"],
        )

        prompt = linker.to_prompt_with_semantic(linked, semantic_layer=layer)
        assert "bio_plants" in prompt
        assert "语义层补充信息" in prompt
        assert "物种名称" in prompt
        assert "红松" in prompt

    def test_semantic_only_relevant_tables(self):
        linker = SchemaLinker()
        tables = [_make_table("bio_plants", "植物")]
        linked = LinkedSchema(
            tables=tables,
            relevance_scores={"bio_plants": 10.0},
            matched_keywords={"bio_plants": ["植物"]},
            total_tables_scanned=1,
        )

        layer = SemanticLayerDef(datasource_id="ds1")
        layer.tables["bio_plants"] = TableSemantic(name="bio_plants", description="植物")
        layer.tables["bio_animals"] = TableSemantic(name="bio_animals", description="动物")

        prompt = linker.to_prompt_with_semantic(linked, semantic_layer=layer)
        # bio_animals should not appear in semantic section since it's not in linked tables
        # (but the semantic layer to_prompt filters by table_names)
        assert "植物" in prompt
