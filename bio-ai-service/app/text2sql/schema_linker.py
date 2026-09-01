"""
Schema Linker for Text2SQL

Implements schema linking to filter relevant tables/columns before SQL generation.
Inspired by DB-GPT's schema linking approach.

Key features:
1. Keyword matching with Chinese synonym support
2. Table/column name and comment matching
3. Business domain synonym table
4. Top-K filtering to reduce token usage
"""

import json
import re
import jieba
from typing import List, Dict, Set, Tuple, Optional, Any
from dataclasses import dataclass, field

from app.core.logging import get_logger
from app.datasource.models import TableSchema, ColumnInfo

logger = get_logger(__name__)


@dataclass
class LinkedSchema:
    """Result of schema linking."""
    tables: List[TableSchema]
    relevance_scores: Dict[str, float]
    matched_keywords: Dict[str, List[str]]
    total_tables_scanned: int
    linking_method: str = "keyword"


@dataclass
class SchemaLinkerConfig:
    """Configuration for schema linker."""
    top_k: int = 10
    candidate_k: int = 20
    min_score: float = 0.1
    enable_synonyms: bool = True
    enable_jieba: bool = True
    enable_llm_refine: bool = False
    boost_table_name: float = 10.0
    boost_table_comment: float = 5.0
    boost_column_name: float = 3.0
    boost_column_comment: float = 2.0
    boost_synonym: float = 8.0
    # A2: Enhanced scoring - penalize system tables, boost tables with data
    boost_has_data: float = 5.0  # Boost for tables with row_count > 0
    penalize_system_table: float = -20.0  # Penalty for system tables
    penalize_empty_table: float = -3.0  # Small penalty for empty tables
    system_table_prefixes: tuple = ("system_", "sys_", "qrtz_", "infra_", "QRTZ_")


class BiodiversitySynonyms:
    """
    Business domain synonym table for biodiversity system.
    Maps Chinese terms to database table/column names.
    """
    
    # Table name synonyms (Chinese -> English table names)
    TABLE_SYNONYMS: Dict[str, List[str]] = {
        # Species related
        "物种": ["bio_species", "species", "bio_plants", "bio_animals"],
        "植物": ["bio_plants", "plant"],
        "动物": ["bio_animals", "animal"],
        "微生物": ["bio_microorganisms", "microorganism"],
        
        # Classification related
        "分类": ["bio_classification", "classification"],
        "科": ["bio_classification", "family"],
        "属": ["bio_classification", "genus"],
        "种": ["bio_species", "species"],
        "门": ["bio_classification", "phylum"],
        "纲": ["bio_classification", "class"],
        "目": ["bio_classification", "order"],
        
        # Location related
        "地点": ["bio_locations", "location", "site"],
        "样地": ["bio_sample_sites", "sample_site"],
        "保护区": ["bio_reserves", "reserve", "protected_area"],
        "栖息地": ["bio_habitats", "habitat"],
        
        # Observation related
        "观测": ["bio_observations", "observation"],
        "调查": ["bio_surveys", "survey"],
        "记录": ["bio_records", "record"],
        "采样": ["bio_samples", "sample"],
        
        # Conservation related
        "保护级别": ["bio_conservation_status", "conservation", "protection_level"],
        "濒危": ["bio_conservation_status", "endangered"],
        "红名单": ["bio_redlist", "redlist"],
        
        # Time related
        "年份": ["year", "create_time", "observation_date"],
        "月份": ["month", "create_time"],
        "日期": ["date", "create_time", "observation_date"],
        "时间": ["time", "create_time", "update_time"],
        
        # Statistics related
        "数量": ["count", "quantity", "amount", "num"],
        "统计": ["statistics", "count", "summary"],
        "分布": ["distribution", "location"],
        "趋势": ["trend", "year", "create_time"],
    }
    
    # Column name synonyms (Chinese -> English column names)
    COLUMN_SYNONYMS: Dict[str, List[str]] = {
        # Common columns
        "名称": ["name", "title", "species_name", "common_name"],
        "编号": ["id", "code", "number"],
        "描述": ["description", "desc", "remark", "comment"],
        "状态": ["status", "state"],
        "类型": ["type", "category", "kind"],
        
        # Species specific
        "学名": ["scientific_name", "latin_name"],
        "俗名": ["common_name", "local_name", "vernacular_name"],
        "别名": ["alias", "other_name"],
        
        # Location specific
        "经度": ["longitude", "lng", "lon"],
        "纬度": ["latitude", "lat"],
        "海拔": ["altitude", "elevation"],
        "坐标": ["coordinates", "longitude", "latitude"],
        
        # Classification specific
        "科名": ["family", "family_name"],
        "属名": ["genus", "genus_name"],
        "种名": ["species", "species_name"],
        
        # Department/permission related
        "部门": ["dept_id", "department", "dept"],
        "租户": ["tenant_id", "tenant"],
        "用户": ["user_id", "user", "creator"],
        "创建人": ["creator", "created_by", "user_id"],
    }
    
    @classmethod
    def get_table_matches(cls, keyword: str) -> List[str]:
        """Get matching table names for a keyword."""
        keyword = keyword.lower()
        matches = []
        for syn, tables in cls.TABLE_SYNONYMS.items():
            if keyword in syn or syn in keyword:
                matches.extend(tables)
        return list(set(matches))
    
    @classmethod
    def get_column_matches(cls, keyword: str) -> List[str]:
        """Get matching column names for a keyword."""
        keyword = keyword.lower()
        matches = []
        for syn, columns in cls.COLUMN_SYNONYMS.items():
            if keyword in syn or syn in keyword:
                matches.extend(columns)
        return list(set(matches))


class SchemaLinker:
    """
    Schema Linker for filtering relevant tables before SQL generation.
    
    Reduces token usage by only including relevant tables in the prompt.
    """
    
    def __init__(self, config: Optional[SchemaLinkerConfig] = None):
        self.config = config or SchemaLinkerConfig()
        self.synonyms = BiodiversitySynonyms()
        
        # Initialize jieba if enabled
        if self.config.enable_jieba:
            try:
                jieba.initialize()
            except Exception as e:
                logger.warning(f"Failed to initialize jieba: {e}")
    
    def extract_keywords(self, question: str) -> Set[str]:
        """
        Extract keywords from the question.
        Uses jieba for Chinese word segmentation.
        """
        keywords = set()
        
        # Clean question
        question = question.strip().lower()
        
        # Use jieba for Chinese segmentation
        if self.config.enable_jieba:
            try:
                words = jieba.cut(question, cut_all=False)
                for word in words:
                    word = word.strip()
                    if len(word) >= 2:  # Filter short words
                        keywords.add(word)
            except Exception as e:
                logger.warning(f"Jieba segmentation failed: {e}")
        
        # Also extract English words and numbers
        english_words = re.findall(r'[a-zA-Z_]+', question)
        keywords.update(w.lower() for w in english_words if len(w) >= 2)
        
        # Extract numbers (for year, count queries)
        numbers = re.findall(r'\d+', question)
        keywords.update(numbers)
        
        return keywords
    
    def calculate_table_score(
        self,
        table: TableSchema,
        keywords: Set[str]
    ) -> Tuple[float, List[str]]:
        """
        Calculate relevance score for a table.
        Returns (score, matched_keywords).
        """
        score = 0.0
        matched = []
        table_name_lower = table.name.lower()
        
        for keyword in keywords:
            keyword_lower = keyword.lower()
            
            # Table name exact match
            if keyword_lower == table_name_lower:
                score += self.config.boost_table_name * 2
                matched.append(f"table:{keyword}")
            # Table name partial match
            elif keyword_lower in table_name_lower or table_name_lower in keyword_lower:
                score += self.config.boost_table_name
                matched.append(f"table:{keyword}")
            
            # Table comment match
            if table.comment:
                comment_lower = table.comment.lower()
                if keyword_lower in comment_lower:
                    score += self.config.boost_table_comment
                    matched.append(f"comment:{keyword}")
            
            # Column name match
            for col in table.columns:
                col_name_lower = col.name.lower()
                if keyword_lower == col_name_lower:
                    score += self.config.boost_column_name * 2
                    matched.append(f"col:{col.name}")
                elif keyword_lower in col_name_lower or col_name_lower in keyword_lower:
                    score += self.config.boost_column_name
                    matched.append(f"col:{col.name}")
                
                # Column comment match
                if col.comment and keyword_lower in col.comment.lower():
                    score += self.config.boost_column_comment
                    matched.append(f"col_comment:{col.name}")
            
            # Synonym matching
            if self.config.enable_synonyms:
                # Table synonym match
                table_matches = self.synonyms.get_table_matches(keyword)
                if table_name_lower in [t.lower() for t in table_matches]:
                    score += self.config.boost_synonym
                    matched.append(f"syn_table:{keyword}")
                
                # Column synonym match
                col_matches = self.synonyms.get_column_matches(keyword)
                for col in table.columns:
                    if col.name.lower() in [c.lower() for c in col_matches]:
                        score += self.config.boost_synonym * 0.5
                        matched.append(f"syn_col:{keyword}->{col.name}")
        
        # A2: Apply system table penalty
        if any(table_name_lower.startswith(prefix.lower()) for prefix in self.config.system_table_prefixes):
            score += self.config.penalize_system_table
            matched.append("PENALTY:system_table")
        
        # A2: Apply boost/penalty based on row_count
        if hasattr(table, 'row_count') and table.row_count is not None:
            if table.row_count > 0:
                score += self.config.boost_has_data
                matched.append("BOOST:has_data")
            else:
                score += self.config.penalize_empty_table
                matched.append("PENALTY:empty_table")
        
        return score, list(set(matched))
    
    def link(
        self,
        question: str,
        tables: List[TableSchema],
        top_k: Optional[int] = None
    ) -> LinkedSchema:
        """
        Link question to relevant schema tables.
        
        Args:
            question: Natural language question
            tables: All available tables
            top_k: Override default top_k
            
        Returns:
            LinkedSchema with filtered tables and scores
        """
        top_k = top_k or self.config.top_k
        
        # Extract keywords
        keywords = self.extract_keywords(question)
        logger.info(f"Extracted keywords: {keywords}")
        
        # Calculate scores for each table
        scored_tables: List[Tuple[TableSchema, float, List[str]]] = []
        
        for table in tables:
            score, matched = self.calculate_table_score(table, keywords)
            if score >= self.config.min_score:
                scored_tables.append((table, score, matched))
        
        # Sort by score descending
        scored_tables.sort(key=lambda x: x[1], reverse=True)
        
        # Take top_k
        top_tables = scored_tables[:top_k]
        
        # Build result
        result_tables = [t[0] for t in top_tables]
        scores = {t[0].name: t[1] for t in top_tables}
        matched_keywords = {t[0].name: t[2] for t in top_tables}
        
        logger.info(f"Schema linking: {len(tables)} tables -> {len(result_tables)} relevant tables")
        for t, s, m in top_tables[:5]:
            logger.debug(f"  - {t.name}: score={s:.2f}, matches={m[:3]}")
        
        return LinkedSchema(
            tables=result_tables,
            relevance_scores=scores,
            matched_keywords=matched_keywords,
            total_tables_scanned=len(tables),
            linking_method="keyword+synonym"
        )
    
    def link_with_fallback(
        self,
        question: str,
        tables: List[TableSchema],
        top_k: Optional[int] = None,
        fallback_to_all: bool = True,
        max_fallback_tables: int = 20
    ) -> LinkedSchema:
        """
        Link with fallback to all tables if no matches found.
        
        Args:
            question: Natural language question
            tables: All available tables
            top_k: Override default top_k
            fallback_to_all: If True, return all tables when no matches
            max_fallback_tables: Maximum tables to return in fallback
            
        Returns:
            LinkedSchema
        """
        top_k = top_k or self.config.top_k

        # Phase 5B: candidate Top-K + optional LLM refinement
        if self.config.enable_llm_refine:
            logger.warning(
                "SchemaLinker.enable_llm_refine is enabled, but link_with_fallback() is sync. "
                "Falling back to candidate-only mode. Use await alink_with_fallback() in async contexts."
            )
            return self.link_with_llm_refine(
                question=question,
                tables=tables,
                top_k=top_k,
                candidate_k=self.config.candidate_k,
                fallback_to_all=fallback_to_all,
                max_fallback_tables=max_fallback_tables,
            )

        result = self.link(question, tables, top_k)
        
        if not result.tables and fallback_to_all:
            logger.warning(f"No schema matches found, falling back to first {max_fallback_tables} tables")
            # Return first N tables as fallback
            fallback_tables = tables[:max_fallback_tables]
            return LinkedSchema(
                tables=fallback_tables,
                relevance_scores={t.name: 0.0 for t in fallback_tables},
                matched_keywords={t.name: [] for t in fallback_tables},
                total_tables_scanned=len(tables),
                linking_method="fallback"
            )
        
        return result

    def link_with_llm_refine(
        self,
        question: str,
        tables: List[TableSchema],
        top_k: int,
        candidate_k: int = 20,
        fallback_to_all: bool = True,
        max_fallback_tables: int = 20,
    ) -> LinkedSchema:
        """Phase 5B (sync): candidate-only schema linking.

        Note: LLM refine requires async I/O. In sync mode we only do Stage 1
        candidate selection and return top_k results.
        """
        # Stage 1
        candidate_k = max(candidate_k, top_k)
        candidate = self.link(question, tables, top_k=candidate_k)

        # Ensure candidate set size for refinement/robustness
        self._ensure_candidate_size(candidate, tables, candidate_k)

        if not candidate.tables:
            if fallback_to_all:
                logger.warning(
                    f"No schema matches found, falling back to first {max_fallback_tables} tables"
                )
                fallback_tables = tables[:max_fallback_tables]
                return LinkedSchema(
                    tables=fallback_tables,
                    relevance_scores={t.name: 0.0 for t in fallback_tables},
                    matched_keywords={t.name: [] for t in fallback_tables},
                    total_tables_scanned=len(tables),
                    linking_method="fallback",
                )
            return candidate

        selected_tables = candidate.tables[:top_k]
        selected_table_names = {t.name for t in selected_tables}
        return LinkedSchema(
            tables=selected_tables,
            relevance_scores={k: v for k, v in candidate.relevance_scores.items() if k in selected_table_names},
            matched_keywords={k: v for k, v in candidate.matched_keywords.items() if k in selected_table_names},
            total_tables_scanned=len(tables),
            linking_method="candidate_only_sync",
        )

    def _ensure_candidate_size(self, candidate: LinkedSchema, all_tables: List[TableSchema], candidate_k: int) -> None:
        """Fill candidate tables up to candidate_k using remaining tables with score 0.

        This is mainly for Phase 5B LLM refine: keyword matching may only yield a
        handful of tables, but we still want a bounded candidate set for LLM to refine.
        """
        if candidate_k <= 0:
            return
        if len(candidate.tables) >= candidate_k:
            return
        existing = {t.name.lower() for t in candidate.tables}
        for t in all_tables:
            if len(candidate.tables) >= candidate_k:
                break
            if t.name.lower() in existing:
                continue
            candidate.tables.append(t)
            candidate.relevance_scores.setdefault(t.name, 0.0)
            candidate.matched_keywords.setdefault(t.name, [])
            existing.add(t.name.lower())

    async def alink_with_fallback(
        self,
        question: str,
        tables: List[TableSchema],
        top_k: Optional[int] = None,
        fallback_to_all: bool = True,
        max_fallback_tables: int = 20,
    ) -> LinkedSchema:
        """Async version of link_with_fallback, supports LLM refinement."""
        top_k = top_k or self.config.top_k
        if self.config.enable_llm_refine:
            return await self.alink_with_llm_refine(
                question=question,
                tables=tables,
                top_k=top_k,
                candidate_k=self.config.candidate_k,
                fallback_to_all=fallback_to_all,
                max_fallback_tables=max_fallback_tables,
            )
        return self.link_with_fallback(
            question=question,
            tables=tables,
            top_k=top_k,
            fallback_to_all=fallback_to_all,
            max_fallback_tables=max_fallback_tables,
        )

    async def alink_with_llm_refine(
        self,
        question: str,
        tables: List[TableSchema],
        top_k: int,
        candidate_k: int = 20,
        fallback_to_all: bool = True,
        max_fallback_tables: int = 20,
    ) -> LinkedSchema:
        """Phase 5B (async): schema linking with candidate Top-K + LLM refinement."""
        candidate_k = max(candidate_k, top_k)
        candidate = self.link(question, tables, top_k=candidate_k)

        # Ensure candidate set size for refinement/robustness
        self._ensure_candidate_size(candidate, tables, candidate_k)

        if not candidate.tables:
            if fallback_to_all:
                logger.warning(
                    f"No schema matches found, falling back to first {max_fallback_tables} tables"
                )
                fallback_tables = tables[:max_fallback_tables]
                return LinkedSchema(
                    tables=fallback_tables,
                    relevance_scores={t.name: 0.0 for t in fallback_tables},
                    matched_keywords={t.name: [] for t in fallback_tables},
                    total_tables_scanned=len(tables),
                    linking_method="fallback",
                )
            return candidate

        if len(candidate.tables) <= top_k:
            selected_tables = candidate.tables[:top_k]
            selected_table_names = {t.name for t in selected_tables}
            return LinkedSchema(
                tables=selected_tables,
                relevance_scores={k: v for k, v in candidate.relevance_scores.items() if k in selected_table_names},
                matched_keywords={k: v for k, v in candidate.matched_keywords.items() if k in selected_table_names},
                total_tables_scanned=len(tables),
                linking_method="candidate_only",
            )

        try:
            selected_names = await self._allm_refine_table_names(
                question=question,
                candidate_tables=candidate.tables,
                top_k=top_k,
            )
        except Exception as e:
            logger.warning(f"LLM refine failed, fallback to candidate top_k: {e}")
            selected_names = []

        selected_names_set = {n.lower() for n in selected_names}
        selected_tables: List[TableSchema] = []
        for t in candidate.tables:
            if t.name.lower() in selected_names_set:
                selected_tables.append(t)

        if not selected_tables:
            selected_tables = candidate.tables[:top_k]
            method = "llm_refine_fallback"
        else:
            name_to_table = {t.name.lower(): t for t in candidate.tables}
            ordered = []
            for n in selected_names:
                t = name_to_table.get(n.lower())
                if t and t not in ordered:
                    ordered.append(t)
            for t in candidate.tables:
                if len(ordered) >= top_k:
                    break
                if t not in ordered:
                    ordered.append(t)
            selected_tables = ordered[:top_k]
            method = "llm_refine"

        selected_table_names = {t.name for t in selected_tables}
        return LinkedSchema(
            tables=selected_tables,
            relevance_scores={k: v for k, v in candidate.relevance_scores.items() if k in selected_table_names},
            matched_keywords={k: v for k, v in candidate.matched_keywords.items() if k in selected_table_names},
            total_tables_scanned=len(tables),
            linking_method=method,
        )

    async def _allm_refine_table_names(
        self,
        question: str,
        candidate_tables: List[TableSchema],
        top_k: int,
    ) -> List[str]:
        """Async LLM call to refine table candidates."""
        from app.rag.llm import get_llm_manager

        candidate_brief = []
        for t in candidate_tables:
            cols = [c.name for c in t.columns][:20]
            candidate_brief.append(
                {
                    "name": t.name,
                    "comment": t.comment or "",
                    "columns": cols,
                }
            )

        system_prompt = (
            "你是一个 Text-to-SQL 的 schema linking 助手。\n"
            "给定用户问题和候选表列表，请选择最相关的表名（必须从候选表中选择）。\n"
            "规则：\n"
            f"- 最多返回 {top_k} 张表\n"
            "- 只输出 JSON 数组，例如：[\"bio_species\", \"bio_classification\"]\n"
            "- 不要输出任何解释。"
        )

        user_prompt = json.dumps(
            {
                "question": question,
                "top_k": top_k,
                "candidates": candidate_brief,
            },
            ensure_ascii=False,
        )

        llm = get_llm_manager()
        result = await llm.generate_with_fallback(
            messages=[
                {"role": "system", "content": system_prompt},
                {"role": "user", "content": user_prompt},
            ],
            temperature=0.0,
            max_tokens=256,
        )

        content = getattr(result, "content", None) or str(result)
        return self._parse_llm_selected_tables(content, candidate_tables)

    def _parse_llm_selected_tables(self, content: str, candidate_tables: List[TableSchema]) -> List[str]:
        """Parse LLM output and return table names intersected with candidate list."""
        candidate_names = {t.name.lower(): t.name for t in candidate_tables}
        raw = (content or "").strip()
        if not raw:
            return []

        # 1) Try JSON array
        try:
            data = json.loads(raw)
            if isinstance(data, list):
                selected = []
                for item in data:
                    if not isinstance(item, str):
                        continue
                    key = item.strip().lower()
                    if key in candidate_names:
                        selected.append(candidate_names[key])
                return selected
        except Exception:
            pass

        # 2) Fallback: scan tokens by comma/newline/space
        tokens = re.split(r"[\s,，\n\r]+", raw)
        selected = []
        for tok in tokens:
            key = tok.strip().lower()
            if not key:
                continue
            if key in candidate_names and candidate_names[key] not in selected:
                selected.append(candidate_names[key])

        # 3) Fallback: substring match
        if not selected:
            for key, original in candidate_names.items():
                if key in raw.lower():
                    selected.append(original)
        return selected
    
    def link_with_primary_tables(
        self,
        question: str,
        tables: List[TableSchema],
        primary_tables: List[str],
        top_k: Optional[int] = None,
        include_related: bool = True
    ) -> LinkedSchema:
        """
        Link with user-specified primary tables.
        Primary tables are always included; related tables are auto-discovered.
        
        Args:
            question: Natural language question
            tables: All available tables
            primary_tables: User-specified primary table names
            top_k: Max additional tables to include
            include_related: Auto-discover related tables via foreign keys
            
        Returns:
            LinkedSchema with primary tables first, then related tables
        """
        top_k = top_k or self.config.top_k
        primary_tables_lower = [t.lower() for t in primary_tables]
        
        # Build table lookup
        table_map = {t.name.lower(): t for t in tables}
        
        # 1. Always include primary tables
        result_tables = []
        primary_found = []
        for pt in primary_tables:
            pt_lower = pt.lower()
            if pt_lower in table_map:
                result_tables.append(table_map[pt_lower])
                primary_found.append(pt_lower)
                logger.info(f"Primary table found: {pt}")
            else:
                logger.warning(f"Primary table not found: {pt}")
        
        # 2. Find related tables via foreign key references
        related_tables = set()
        if include_related:
            for table in result_tables:
                for col in table.columns:
                    # Check if column looks like a foreign key
                    if col.is_foreign_key and col.foreign_key_ref:
                        ref_table = col.foreign_key_ref.split('.')[0].lower()
                        if ref_table in table_map and ref_table not in primary_found:
                            related_tables.add(ref_table)
                            logger.debug(f"Related table via FK: {ref_table}")
                    # Also check column name patterns like xxx_id
                    elif col.name.lower().endswith('_id'):
                        prefix = col.name[:-3].lower()
                        # Look for tables matching the prefix
                        for tname in table_map:
                            if tname.startswith(prefix) or tname.endswith(prefix):
                                if tname not in primary_found:
                                    related_tables.add(tname)
        
        # 3. Add related tables
        for rt in list(related_tables)[:5]:  # Limit related tables
            if rt in table_map:
                result_tables.append(table_map[rt])
                logger.info(f"Related table added: {rt}")
        
        # 4. Use keyword linking to find additional relevant tables
        keywords = self.extract_keywords(question)
        remaining_slots = top_k - len(result_tables)
        
        if remaining_slots > 0:
            scored_tables = []
            for table in tables:
                if table.name.lower() not in primary_found and table.name.lower() not in related_tables:
                    score, matched = self.calculate_table_score(table, keywords)
                    if score >= self.config.min_score:
                        scored_tables.append((table, score, matched))
            
            scored_tables.sort(key=lambda x: x[1], reverse=True)
            for table, score, _ in scored_tables[:remaining_slots]:
                result_tables.append(table)
        
        # Build scores
        scores = {}
        matched_keywords = {}
        for i, table in enumerate(result_tables):
            if table.name.lower() in primary_found:
                scores[table.name] = 100.0  # Highest score for primary
                matched_keywords[table.name] = ["PRIMARY"]
            elif table.name.lower() in related_tables:
                scores[table.name] = 50.0  # High score for related
                matched_keywords[table.name] = ["RELATED"]
            else:
                score, matched = self.calculate_table_score(table, keywords)
                scores[table.name] = score
                matched_keywords[table.name] = matched
        
        logger.info(f"Primary table linking: {len(primary_tables)} primary + {len(related_tables)} related + {len(result_tables) - len(primary_found) - len(related_tables)} keyword-matched")
        
        return LinkedSchema(
            tables=result_tables,
            relevance_scores=scores,
            matched_keywords=matched_keywords,
            total_tables_scanned=len(tables),
            linking_method="primary_table"
        )
    
    def to_prompt(self, linked: LinkedSchema, include_scores: bool = False) -> str:
        """
        Convert linked schema to prompt format.
        
        Args:
            linked: LinkedSchema result
            include_scores: Whether to include relevance scores
            
        Returns:
            Formatted schema string for LLM prompt
        """
        lines = ["### 相关数据库表结构\n"]
        lines.append("**重要提示**: 只能使用下面列出的表名和字段名，不要假设或创造不存在的列（如xxx_id）。")
        lines.append("表之间的关联请通过实际存在的字段进行JOIN，不要猜测外键列名。\n")
        
        if include_scores:
            lines.append(f"(共扫描 {linked.total_tables_scanned} 张表，筛选出 {len(linked.tables)} 张相关表)\n")
        
        for table in linked.tables:
            score_info = f" [相关度: {linked.relevance_scores.get(table.name, 0):.1f}]" if include_scores else ""
            lines.append(f"**表: {table.name}**{score_info}")
            
            if table.comment:
                lines.append(f"说明: {table.comment}")
            
            # Collect column names for quick reference
            col_names = [col.name for col in table.columns]
            lines.append(f"可用字段列表: {', '.join(col_names)}")
            lines.append("字段详情:")
            for col in table.columns:
                pk_mark = " [主键]" if col.is_primary_key else ""
                fk_mark = f" [外键->{col.foreign_key_ref}]" if col.is_foreign_key else ""
                comment = f" - {col.comment}" if col.comment else ""
                lines.append(f"  - {col.name} ({col.type}){pk_mark}{fk_mark}{comment}")
            
            lines.append("")
        
        # Add join hints based on common patterns
        lines.append("### JOIN提示")
        lines.append("- bio_plants.genus_id → bio_classification.id (植物关联分类)")
        lines.append("- 分类层级字段(family/genus等)是varchar类型的名称，不是ID")
        lines.append("")
        
        # Add plant monitoring hints
        lines.append("### 植物监测数据提示")
        lines.append("- plant_monitor_species_tree/shrub/herb 表中:")
        lines.append("  - **plant_name_cn (中文名) 是主要物种名称字段，必须使用此字段统计物种**")
        lines.append("  - plant_name_lat (拉丁名) 字段可能为空，不要使用此字段统计物种数量")
        lines.append("  - count 字段表示株数/丛数")
        lines.append("- plant_monitor_record 表中:")
        lines.append("  - type=1 表示乔木层, type=2 表示灌木层, type=3 表示草本层")
        lines.append("  - place_code 是样地编号")
        lines.append("- 统计物种丰富度时，使用 COUNT(DISTINCT plant_name_cn)")
        lines.append("")
        
        # Add data filtering hints
        lines.append("### 数据过滤提示")
        lines.append("- bio_classification.type 用于区分分类类型：")
        lines.append("  - type='植物分类' 表示植物相关数据")
        lines.append("  - type='动物分类' 表示动物相关数据")
        lines.append("  - type='大型真菌' 表示真菌相关数据")
        lines.append("- bio_classification.clazz 用于区分动物纲（仅动物分类有效）：")
        lines.append("  - clazz='鸟纲' 表示鸟类")
        lines.append("  - clazz='哺乳纲' 表示哺乳动物")
        lines.append("  - clazz='硬骨鱼纲' 表示鱼类")
        lines.append("  - clazz='爬行纲' 表示爬行动物")
        lines.append("  - clazz='两栖纲' 表示两栖动物")
        lines.append("- **重要**: 当用户查询'植物'相关数据时，必须添加 WHERE type='植物分类' 条件")
        lines.append("- **重要**: 当用户查询'动物'相关数据时，必须添加 WHERE type='动物分类' 条件")
        lines.append("- **重要**: 当用户查询'鸟类'时，使用 WHERE type='动物分类' AND clazz='鸟纲'")
        lines.append("- **重要**: 当用户查询'鱼类'时，使用 WHERE type='动物分类' AND clazz='硬骨鱼纲'")
        lines.append("- bio_classification 表包含 family(科)、genus(属) 字段可直接统计")
        lines.append("- bio_plants 表仅包含植物数据，无需额外过滤type")
        lines.append("")
        
        return "\n".join(lines)
    
    def to_prompt_with_semantic(
        self,
        linked: LinkedSchema,
        semantic_layer: Optional[Any] = None,
        include_scores: bool = False,
    ) -> str:
        """
        Convert linked schema to prompt, with optional semantic layer enrichment.
        
        Phase E: If a semantic layer definition is available for this datasource,
        its column descriptions, business terms, relationships, and data hints
        are appended to the prompt to improve SQL generation accuracy.
        
        Args:
            linked: LinkedSchema result
            semantic_layer: SemanticLayerDef instance (or None)
            include_scores: Whether to include relevance scores
            
        Returns:
            Enriched prompt string
        """
        base_prompt = self.to_prompt(linked, include_scores)
        
        if semantic_layer is None:
            return base_prompt
        
        try:
            table_names = [t.name for t in linked.tables]
            semantic_prompt = semantic_layer.to_prompt(table_names=table_names)
            if semantic_prompt.strip():
                return base_prompt + "\n" + semantic_prompt
        except Exception as e:
            logger.warning(f"Failed to generate semantic layer prompt: {e}")
        
        return base_prompt


# Singleton instance
_schema_linker: Optional[SchemaLinker] = None


def get_schema_linker(config: Optional[SchemaLinkerConfig] = None) -> SchemaLinker:
    """Get or create schema linker singleton."""
    global _schema_linker
    if _schema_linker is None:
        _schema_linker = SchemaLinker(config)
    elif config is not None:
        _schema_linker.config = config
    return _schema_linker
