# BI Analysis Persistence & Report Integration Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Persist BI analysis results to the database and rework the report system so users assemble reports from saved analysis results. The rigid AI one-click report generation is removed entirely — reports are now built from real, inspectable BI outputs.

**Architecture:** (1) New `bio_ai_analysis_result` table + repository + save endpoint to persist BI outputs from `/data-chat/analyze`. (2) Rewrite `generate.vue` to a pure "select analysis results → assemble report" flow (no more AI one-click). (3) Report editor gets an "import analysis" picker. (4) Clean up the dead `AnalysisService` generation pipeline, unused endpoints, and stub pages.

**Tech Stack:** FastAPI, SQLAlchemy ORM, MySQL, Vue 3, Element Plus, TypeScript

---

## File Structure Map

### Backend — New Files
| File | Responsibility |
|------|----------------|
| `bio-ai-service/app/models/db/analysis_result.py` | ORM model for `bio_ai_analysis_result` table |
| `bio-ai-service/app/repositories/analysis_result_repo.py` | CRUD repository for analysis results |
| `bio-ai-service/migrations/add_bio_ai_analysis_result.sql` | SQL migration |
| `bio-ai-service/tests/unit/repositories/test_analysis_result_repo.py` | Unit tests for repository |
| `bio-ai-service/tests/unit/api/test_analysis_result_api.py` | API endpoint tests |
| `bio-ai-service/tests/integration/test_analysis_result_flow.py` | Integration test |

### Backend — Modified Files
| File | Change |
|------|--------|
| `bio-ai-service/app/models/db/__init__.py` | Import `BioAiAnalysisResult` |
| `bio-ai-service/app/models/bi_output.py` | Add `result_id` field to `BIOutput` |
| `bio-ai-service/app/api/v1/data_chat.py` | Add `POST /data-chat/save` endpoint |
| `bio-ai-service/app/api/v1/analysis.py` | Add list/get/delete analysis results + `POST /reports/generate-from-analysis`; **remove** old report generation endpoints |
| `bio-ai-service/app/services/analysis_service.py` | Remove generation pipeline (`ANALYSIS_PROMPTS`, `create_analysis`, `execute_analysis`, `_run_analysis`, `_get_ai_analysis`, `_generate_html`, `_generate_charts`, `_generate_summary`, `_parse_ai_response`, `_prepare_data_summary`); add `_generate_html_from_analysis_results` |

### Backend — Cleaned-Up Files (no changes needed, just awareness)
| File | Note |
|------|------|
| `bio-ai-service/app/models/db/report.py` | Keep as-is — still used for storing assembled reports |
| `bio-ai-service/app/repositories/report_repo.py` | Keep as-is — CRUD still needed |

### Frontend — Modified Files
| File | Change |
|------|--------|
| `yudao-ui/.../src/api/bio-ai/types.ts` | Add `SavedAnalysisResult`, `SaveAnalysisResultRequest` types |
| `yudao-ui/.../src/api/bio-ai/data-chat.ts` | Add `saveAnalysisResult`, `listAnalysisResults`, `getAnalysisResult`, `deleteAnalysisResult` |
| `yudao-ui/.../src/api/bio-ai/report.ts` | Add `generateReportFromAnalysis`; **remove** dead functions (`downloadReportPdf`, `getReportStatus`, `getReportTemplateList`, `getReportTemplate`, `generateReportFromTemplate`); remove `generateReport` |
| `yudao-ui/.../src/views/bio-ai/data-chat/analyze.vue` | Add "save result" button to BI output |
| `yudao-ui/.../src/views/bio-ai/report/generate.vue` | **Rewrite** — pure "assemble from saved analysis results" (no AI one-click mode) |
| `yudao-ui/.../src/views/bio-ai/report/editor.vue` | Add "import analysis result" to quick-insert menu |
| `yudao-ui/.../src/views/bio-ai/report/index.vue` | Remove links to `templates` page |

### Frontend — Removed Files
| File | Reason |
|------|--------|
| `yudao-ui/.../src/views/bio-ai/report/templates.vue` | Calls non-existent backend endpoints, dead page |

---

## Task 1: Database Model — `bio_ai_analysis_result`

**Files:**
- Create: `bio-ai-service/app/models/db/analysis_result.py`
- Modify: `bio-ai-service/app/models/db/__init__.py`
- Test: `bio-ai-service/tests/unit/repositories/test_analysis_result_repo.py`

### Step 1: Write the failing test

```python
# bio-ai-service/tests/unit/repositories/test_analysis_result_repo.py
"""Tests for AnalysisResultRepository."""

import pytest
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

from app.models.db.base import Base
from app.models.db.analysis_result import BioAiAnalysisResult
from app.repositories.analysis_result_repo import AnalysisResultRepository


@pytest.fixture
def repo():
    engine = create_engine("sqlite:///:memory:")
    Base.metadata.create_all(engine)
    factory = sessionmaker(bind=engine, expire_on_commit=False)
    return AnalysisResultRepository(session_factory=factory)


def test_create_and_get(repo):
    result = repo.create(
        result_id="test-uuid-001",
        tenant_id=1,
        user_id=100,
        datasource_id="ds-001",
        question="物种数量趋势",
        title="物种趋势分析 2026-03",
        sql_text="SELECT ...",
        data_json={"columns": ["month", "count"], "rows": [{"month": "2026-01", "count": 42}]},
        viz_json={"chartType": "line", "title": "物种趋势"},
        insights=["物种数量呈上升趋势", "3月达到峰值"],
        followups=["哪些物种增长最快？"],
        row_count=12,
    )
    assert result["id"] == "test-uuid-001"
    assert result["question"] == "物种数量趋势"
    assert result["title"] == "物种趋势分析 2026-03"
    assert result["insights"] == ["物种数量呈上升趋势", "3月达到峰值"]

    fetched = repo.get("test-uuid-001", tenant_id=1)
    assert fetched is not None
    assert fetched["title"] == result["title"]


def test_get_not_found(repo):
    assert repo.get("nonexistent", tenant_id=1) is None


def test_list_by_user(repo):
    repo.create(result_id="r1", tenant_id=1, user_id=100, question="Q1")
    repo.create(result_id="r2", tenant_id=1, user_id=100, question="Q2")
    repo.create(result_id="r3", tenant_id=1, user_id=200, question="Q3")

    results = repo.list_by_user(tenant_id=1, user_id=100)
    assert len(results) == 2
    assert all(r["user_id"] == 100 for r in results)


def test_list_by_datasource(repo):
    repo.create(result_id="r1", tenant_id=1, datasource_id="ds-A", question="Q1")
    repo.create(result_id="r2", tenant_id=1, datasource_id="ds-A", question="Q2")
    repo.create(result_id="r3", tenant_id=1, datasource_id="ds-B", question="Q3")

    results = repo.list_by_datasource(tenant_id=1, datasource_id="ds-A")
    assert len(results) == 2


def test_soft_delete(repo):
    repo.create(result_id="r1", tenant_id=1, question="Q1")
    assert repo.delete("r1", tenant_id=1) is True
    assert repo.get("r1", tenant_id=1) is None
    assert repo.delete("r1", tenant_id=1) is False  # already deleted
```

### Step 2: Run test to verify it fails

```bash
cd bio-ai-service && python -m pytest tests/unit/repositories/test_analysis_result_repo.py -v
```

Expected: FAIL — `ModuleNotFoundError` for `analysis_result` or `AnalysisResultRepository`

### Step 3: Create ORM model

```python
# bio-ai-service/app/models/db/analysis_result.py
"""ORM model for bio_ai_analysis_result table."""

from sqlalchemy import Column, BigInteger, String, Integer, Text, DateTime, SmallInteger

from app.models.db.base import Base, TenantMixin


class BioAiAnalysisResult(Base, TenantMixin):
    """Persisted BI analysis result from /data-chat/analyze."""

    __tablename__ = "bio_ai_analysis_result"

    id = Column(String(36), primary_key=True)
    user_id = Column(BigInteger, nullable=True)
    datasource_id = Column(String(64), nullable=True)

    # Query context
    question = Column(Text, nullable=False)
    title = Column(String(256), nullable=True)
    sql_text = Column(Text, nullable=True)

    # Result data (JSON blobs)
    data_json = Column(Text, nullable=True)
    viz_json = Column(Text, nullable=True)
    semantic_json = Column(Text, nullable=True)
    sql_plan_json = Column(Text, nullable=True)

    # Derived outputs
    insights_json = Column(Text, nullable=True)
    followups_json = Column(Text, nullable=True)
    report_draft = Column(Text, nullable=True)
    skill_name = Column(String(128), nullable=True)

    # Metadata
    row_count = Column(Integer, nullable=True)
    latency_ms = Column(Integer, nullable=True)
    model_name = Column(String(64), nullable=True)

    # Status
    status = Column(String(16), nullable=False, default="completed")
    create_time = Column(DateTime, nullable=True)
```

### Step 4: Register model in `__init__.py`

In `bio-ai-service/app/models/db/__init__.py`, add:

```python
from app.models.db.analysis_result import BioAiAnalysisResult
```

### Step 5: Create repository

```python
# bio-ai-service/app/repositories/analysis_result_repo.py
"""Repository for bio_ai_analysis_result operations."""

from typing import List, Optional, Dict, Any
from datetime import datetime

from app.models.db.analysis_result import BioAiAnalysisResult
from app.repositories.base_repo import BaseRepository


class AnalysisResultRepository(BaseRepository):

    def create(
        self,
        result_id: str,
        tenant_id: int,
        user_id: int = None,
        datasource_id: str = None,
        question: str = "",
        title: str = None,
        sql_text: str = None,
        data_json: Any = None,
        viz_json: Any = None,
        semantic_json: Any = None,
        sql_plan_json: Any = None,
        insights: List[str] = None,
        followups: List[str] = None,
        report_draft: str = None,
        skill_name: str = None,
        row_count: int = None,
        latency_ms: int = None,
        model_name: str = None,
        status: str = "completed",
    ) -> Dict[str, Any]:
        session = self.get_session()
        try:
            obj = BioAiAnalysisResult(
                id=result_id,
                tenant_id=tenant_id,
                user_id=user_id,
                datasource_id=datasource_id,
                question=question,
                title=title,
                sql_text=sql_text,
                data_json=self._safe_json_dumps(data_json),
                viz_json=self._safe_json_dumps(viz_json),
                semantic_json=self._safe_json_dumps(semantic_json),
                sql_plan_json=self._safe_json_dumps(sql_plan_json),
                insights_json=self._safe_json_dumps(insights),
                followups_json=self._safe_json_dumps(followups),
                report_draft=report_draft,
                skill_name=skill_name,
                row_count=row_count,
                latency_ms=latency_ms,
                model_name=model_name,
                status=status,
                create_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            return self._to_dict(obj)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get(self, result_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiAnalysisResult)
                .filter(
                    BioAiAnalysisResult.id == result_id,
                    BioAiAnalysisResult.tenant_id == tenant_id,
                    BioAiAnalysisResult.deleted == 0,
                )
                .first()
            )
            return self._to_dict(row) if row else None
        finally:
            session.close()

    def list_by_user(
        self, tenant_id: int, user_id: int = None, limit: int = 50
    ) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            q = session.query(BioAiAnalysisResult).filter(
                BioAiAnalysisResult.tenant_id == tenant_id,
                BioAiAnalysisResult.deleted == 0,
            )
            if user_id:
                q = q.filter(BioAiAnalysisResult.user_id == user_id)
            rows = q.order_by(BioAiAnalysisResult.create_time.desc()).limit(limit).all()
            return [self._to_dict(r) for r in rows]
        finally:
            session.close()

    def list_by_datasource(
        self, tenant_id: int, datasource_id: str, limit: int = 50
    ) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            rows = (
                session.query(BioAiAnalysisResult)
                .filter(
                    BioAiAnalysisResult.tenant_id == tenant_id,
                    BioAiAnalysisResult.datasource_id == datasource_id,
                    BioAiAnalysisResult.deleted == 0,
                )
                .order_by(BioAiAnalysisResult.create_time.desc())
                .limit(limit)
                .all()
            )
            return [self._to_dict(r) for r in rows]
        finally:
            session.close()

    def delete(self, result_id: str, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiAnalysisResult)
                .filter(
                    BioAiAnalysisResult.id == result_id,
                    BioAiAnalysisResult.tenant_id == tenant_id,
                    BioAiAnalysisResult.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            row.deleted = 1
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def _to_dict(self, row: BioAiAnalysisResult) -> Dict[str, Any]:
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "user_id": row.user_id,
            "datasource_id": row.datasource_id,
            "question": row.question,
            "title": row.title,
            "sql_text": row.sql_text,
            "data": self._safe_json_loads(row.data_json),
            "viz": self._safe_json_loads(row.viz_json),
            "semantic": self._safe_json_loads(row.semantic_json),
            "sql_plan": self._safe_json_loads(row.sql_plan_json),
            "insights": self._safe_json_loads(row.insights_json) or [],
            "followups": self._safe_json_loads(row.followups_json) or [],
            "report_draft": row.report_draft,
            "skill_name": row.skill_name,
            "row_count": row.row_count,
            "latency_ms": row.latency_ms,
            "model_name": row.model_name,
            "status": row.status,
            "created_at": row.create_time,
        }
```

### Step 6: Run tests to verify they pass

```bash
cd bio-ai-service && python -m pytest tests/unit/repositories/test_analysis_result_repo.py -v
```

Expected: 5 PASS

### Step 7: Commit

```bash
git add bio-ai-service/app/models/db/analysis_result.py \
        bio-ai-service/app/models/db/__init__.py \
        bio-ai-service/app/repositories/analysis_result_repo.py \
        bio-ai-service/tests/unit/repositories/test_analysis_result_repo.py
git commit -m "feat(analysis): add bio_ai_analysis_result model and repository"
```

---

## Task 2: Backend API — Save & List Analysis Results

**Files:**
- Create: `bio-ai-service/tests/unit/api/test_analysis_result_api.py`
- Modify: `bio-ai-service/app/models/bi_output.py` (add `result_id` field)
- Modify: `bio-ai-service/app/api/v1/data_chat.py` (add save endpoint)
- Modify: `bio-ai-service/app/api/v1/analysis.py` (add list/get/delete analysis result endpoints)

### Step 1: Write the failing test

```python
# bio-ai-service/tests/unit/api/test_analysis_result_api.py
"""Tests for analysis result API endpoints."""

import pytest


def test_save_analysis_result_endpoint_exists():
    """Verify the save endpoint is registered."""
    from app.api.v1.data_chat import router
    routes = [r.path for r in router.routes]
    assert "/save" in routes or any("/save" in r for r in routes)


def test_list_analysis_results_endpoint_exists():
    """Verify the list endpoint is registered."""
    from app.api.v1.analysis import router
    routes = [r.path for r in router.routes]
    assert "/analysis-results" in routes or any("analysis-result" in r for r in routes)
```

### Step 2: Run test to verify it fails

```bash
cd bio-ai-service && python -m pytest tests/unit/api/test_analysis_result_api.py -v
```

Expected: Routes not found — test fails

### Step 3: Add `result_id` field to BIOutput model

In `bio-ai-service/app/models/bi_output.py`, add to `BIOutput`:

```python
result_id: Optional[str] = Field(default=None, alias="resultId", description="Persisted result ID (if saved)")
```

### Step 4: Add save endpoint to data_chat.py

In `bio-ai-service/app/api/v1/data_chat.py`, add after the existing `/analyze` endpoint:

```python
@router.post("/save", response_model=CommonResult[dict])
async def save_analysis_result(
    request: dict,
    user: UserInfo = Depends(get_current_user),
):
    """
    保存BI分析结果到数据库

    接受完整的BIOutput数据，持久化到bio_ai_analysis_result表，
    后续可在报告中引用。
    """
    import uuid
    from app.repositories.analysis_result_repo import AnalysisResultRepository

    repo = AnalysisResultRepository()

    result_id = str(uuid.uuid4())
    title = request.get("title") or request.get("question", "未命名分析")

    saved = repo.create(
        result_id=result_id,
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        datasource_id=request.get("datasource_id"),
        question=request.get("question", ""),
        title=title,
        sql_text=request.get("sql_plan", {}).get("safeSql") if request.get("sql_plan") else None,
        data_json=request.get("data"),
        viz_json=request.get("viz"),
        semantic_json=request.get("semantic"),
        sql_plan_json=request.get("sql_plan"),
        insights=request.get("insights"),
        followups=request.get("followups"),
        report_draft=request.get("report_draft"),
        skill_name=request.get("skill_name"),
        row_count=request.get("data", {}).get("row_count") if request.get("data") else None,
        latency_ms=request.get("meta", {}).get("latency_ms") if request.get("meta") else None,
        model_name=request.get("meta", {}).get("model") if request.get("meta") else None,
    )

    return CommonResult.success(data={"id": saved["id"]}, msg="分析结果保存成功")
```

### Step 5: Add list/get/delete endpoints to analysis.py

In `bio-ai-service/app/api/v1/analysis.py`, add:

```python
from app.repositories.analysis_result_repo import AnalysisResultRepository


@router.get("/analysis-results", response_model=CommonResult[list])
async def list_analysis_results(
    datasource_id: Optional[str] = None,
    limit: int = Query(default=50, le=200),
    user: UserInfo = Depends(get_current_user),
):
    """获取当前用户保存的BI分析结果列表，用于报告组装"""
    repo = AnalysisResultRepository()
    if datasource_id:
        results = repo.list_by_datasource(user.tenant_id, datasource_id, limit=limit)
    else:
        results = repo.list_by_user(user.tenant_id, user.user_id, limit=limit)
    return CommonResult.success(data=results)


@router.get("/analysis-results/{result_id}", response_model=CommonResult[dict])
async def get_analysis_result(
    result_id: str,
    user: UserInfo = Depends(get_current_user),
):
    """获取单个保存的BI分析结果详情"""
    repo = AnalysisResultRepository()
    result = repo.get(result_id, tenant_id=user.tenant_id)
    if not result:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="分析结果不存在")
    return CommonResult.success(data=result)


@router.delete("/analysis-results/{result_id}", response_model=CommonResult[bool])
async def delete_analysis_result(
    result_id: str,
    user: UserInfo = Depends(get_current_user),
):
    """删除保存的BI分析结果"""
    repo = AnalysisResultRepository()
    success = repo.delete(result_id, tenant_id=user.tenant_id)
    if success:
        return CommonResult.success(data=True, msg="删除成功")
    return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="分析结果不存在")
```

### Step 6: Run tests to verify they pass

```bash
cd bio-ai-service && python -m pytest tests/unit/api/test_analysis_result_api.py -v
```

Expected: PASS

### Step 7: Commit

```bash
git add bio-ai-service/app/models/bi_output.py \
        bio-ai-service/app/api/v1/data_chat.py \
        bio-ai-service/app/api/v1/analysis.py \
        bio-ai-service/tests/unit/api/test_analysis_result_api.py
git commit -m "feat(api): add save/list/get/delete analysis result endpoints"
```

---

## Task 3: Frontend — TypeScript Types & API Functions

**Files:**
- Modify: `yudao-ui/yudao-ui-admin-vue3/src/api/bio-ai/types.ts`
- Modify: `yudao-ui/yudao-ui-admin-vue3/src/api/bio-ai/data-chat.ts`
- Modify: `yudao-ui/yudao-ui-admin-vue3/src/api/bio-ai/report.ts`

### Step 1: Add types to `types.ts`

Append to `types.ts`:

```typescript
/** Saved BI analysis result (from bio_ai_analysis_result table) */
export interface SavedAnalysisResult {
  id: string
  tenant_id: number
  user_id: number | null
  datasource_id: string | null
  question: string
  title: string | null
  sql_text: string | null
  data: BIDataResult | null
  viz: BIVizSpec | null
  semantic: BISemanticAnalysis | null
  sql_plan: BISQLPlan | null
  insights: string[]
  followups: string[]
  report_draft: string | null
  skill_name: string | null
  row_count: number | null
  latency_ms: number | null
  model_name: string | null
  status: string
  created_at: string
}

/** Request to save an analysis result */
export interface SaveAnalysisResultRequest {
  title?: string
  question: string
  datasource_id?: string | number
  data?: BIDataResult
  viz?: BIVizSpec
  semantic?: BISemanticAnalysis
  sql_plan?: BISQLPlan
  insights?: string[]
  followups?: string[]
  report_draft?: string
  skill_name?: string
  meta?: Record<string, any>
}
```

### Step 2: Add API functions to `data-chat.ts`

Append to `data-chat.ts`:

```typescript
/** Save a BI analysis result for later use in reports */
export function saveAnalysisResult(data: SaveAnalysisResultRequest): Promise<CommonResult<{ id: string }>> {
  return bioAiRequest.post({ url: '/data-chat/save', data })
}

/** List saved BI analysis results */
export function listAnalysisResults(params?: {
  datasourceId?: string
  limit?: number
}): Promise<CommonResult<SavedAnalysisResult[]>> {
  return bioAiRequest.get({ url: '/analysis/analysis-results', params })
}

/** Get a single saved analysis result */
export function getAnalysisResult(id: string): Promise<CommonResult<SavedAnalysisResult>> {
  return bioAiRequest.get({ url: `/analysis/analysis-results/${id}` })
}

/** Delete a saved analysis result */
export function deleteAnalysisResult(id: string): Promise<CommonResult<boolean>> {
  return bioAiRequest.delete({ url: `/analysis/analysis-results/${id}` })
}
```

### Step 3: Clean up `report.ts`

Remove these dead functions from `report.ts`:
- `downloadReportPdf` — no backend endpoint
- `getReportStatus` — no backend endpoint
- `getReportTemplateList` — no backend endpoint
- `getReportTemplate` — no backend endpoint
- `generateReportFromTemplate` — no backend endpoint
- `generateReport` — removing the old one-click flow

Add the new function:

```typescript
/** Generate report from saved analysis results */
export function generateReportFromAnalysis(data: {
  title: string
  format?: string
  includeCharts?: boolean
  analysisResultIds: string[]
  additionalNotes?: string
}): Promise<CommonResult<{ id: string }>> {
  return request.post({ url: '/bio-ai/analysis/reports/generate-from-analysis', data })
}
```

Keep: `getReportList`, `getReport`, `getReportHtml`, `deleteReport`.

### Step 4: Commit

```bash
git add yudao-ui/yudao-ui-admin-vue3/src/api/bio-ai/types.ts \
        yudao-ui/yudao-ui-admin-vue3/src/api/bio-ai/data-chat.ts \
        yudao-ui/yudao-ui-admin-vue3/src/api/bio-ai/report.ts
git commit -m "feat(ui): add analysis result types/APIs; clean up dead report API functions"
```

---

## Task 4: Frontend — Save Button on BI Analysis Output

**Files:**
- Modify: `yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/data-chat/analyze.vue`

### Step 1: Add save button to the analysis result display

In `analyze.vue`, find the section where the BI analysis result is displayed (the result card/panel after a successful analysis). Add a save button next to existing actions:

```vue
<el-button
  type="success"
  size="small"
  :loading="saving"
  @click="saveCurrentResult"
>
  <el-icon><Star /></el-icon>
  保存分析结果
</el-button>
```

### Step 2: Add the save logic to `<script setup>`

```typescript
import { saveAnalysisResult } from '@/api/bio-ai/data-chat'
import { Star } from '@element-plus/icons-vue'

const saving = ref(false)

const saveCurrentResult = async () => {
  if (!biOutput.value) return

  saving.value = true
  try {
    const res = await saveAnalysisResult({
      question: biOutput.value.query,
      title: biOutput.value.query.slice(0, 100),
      datasource_id: currentDatasourceId.value,
      data: biOutput.value.data,
      viz: biOutput.value.viz,
      semantic: biOutput.value.semantic,
      sql_plan: biOutput.value.sql_plan,
      insights: biOutput.value.insights,
      followups: biOutput.value.followups,
      report_draft: biOutput.value.report_draft,
      skill_name: biOutput.value.skill_name,
      meta: biOutput.value.meta,
    })
    if (res.code === 0) {
      ElMessage.success('分析结果已保存，可在报告中引用')
    }
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}
```

### Step 3: Commit

```bash
git add yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/data-chat/analyze.vue
git commit -m "feat(ui): add save button to BI analysis output in data-chat"
```

---

## Task 5: Rewrite `generate.vue` — Assemble Report From Analysis

**Files:**
- Rewrite: `yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/report/generate.vue`

The old generate.vue has 7 hardcoded analysis types and calls `ReportApi.generateReport()` (the one-click flow). We rewrite it entirely to: select saved analysis results → arrange order → generate report.

### Step 1: Rewrite the template

```vue
<template>
  <div class="report-generate">
    <el-page-header @back="$router.push('/bio-ai/report/list')">
      <template #content>
        <div class="page-title">
          <span>组装报告</span>
          <el-tag type="success" size="small">从分析结果生成</el-tag>
        </div>
      </template>
    </el-page-header>

    <div class="generate-content">
      <el-card class="form-card">
        <template #header>
          <div class="card-header">
            <el-icon><Edit /></el-icon>
            <span>报告配置</span>
          </div>
        </template>

        <el-form :model="formData" :rules="rules" ref="formRef" label-width="100px">
          <el-form-item label="报告标题" prop="title">
            <el-input v-model="formData.title" placeholder="请输入报告标题" maxlength="100" show-word-limit />
          </el-form-item>

          <el-form-item label="输出格式">
            <el-radio-group v-model="formData.format">
              <el-radio-button value="html">
                <el-icon><Monitor /></el-icon> HTML
              </el-radio-button>
              <el-radio-button value="markdown">
                <el-icon><Memo /></el-icon> Markdown
              </el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="包含图表">
            <el-switch v-model="formData.includeCharts" />
          </el-form-item>

          <el-form-item label="分析结果" prop="analysisResultIds">
            <div class="analysis-picker">
              <el-button @click="showPicker = true" type="primary" plain>
                <el-icon><Plus /></el-icon> 选择分析结果
              </el-button>
              <div class="selected-results" v-if="selectedResults.length">
                <draggable
                  v-model="selectedResults"
                  item-key="id"
                  handle=".drag-handle"
                  animation="200"
                >
                  <template #item="{ element, index }">
                    <div class="result-card">
                      <el-icon class="drag-handle"><Rank /></el-icon>
                      <div class="result-info">
                        <span class="result-title">{{ element.title || element.question }}</span>
                        <el-tag size="small" type="info">{{ element.created_at?.slice(0, 10) }}</el-tag>
                        <el-tag size="small" v-if="element.insights?.length">{{ element.insights.length }} 条洞察</el-tag>
                        <el-tag size="small" type="warning" v-if="element.viz">图表</el-tag>
                      </div>
                      <el-button size="small" type="danger" text @click="selectedResults.splice(index, 1)">
                        <el-icon><Delete /></el-icon>
                      </el-button>
                    </div>
                  </template>
                </draggable>
              </div>
              <div class="empty-hint" v-else>
                请至少选择一项分析结果来组装报告
              </div>
            </div>
          </el-form-item>

          <el-form-item label="补充说明">
            <el-input
              v-model="formData.additionalNotes"
              type="textarea"
              :rows="2"
              placeholder="可选：添加额外的说明..."
            />
          </el-form-item>

          <el-form-item>
            <el-button type="primary" @click="generateReport" :loading="generating" size="large"
              :disabled="!selectedResults.length">
              <el-icon><Document /></el-icon>
              生成报告
            </el-button>
            <el-button @click="$router.push('/bio-ai/report/list')" size="large">取消</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <el-card class="preview-card">
        <template #header>
          <div class="card-header">
            <el-icon><View /></el-icon>
            <span>报告预览</span>
          </div>
        </template>

        <div class="preview-content">
          <div class="preview-title">{{ formData.title || '未命名报告' }}</div>
          <el-divider />
          <div class="preview-info">
            <div class="info-item">
              <span class="label">分析来源:</span>
              <el-tag size="small">{{ selectedResults.length }} 项分析结果</el-tag>
            </div>
            <div class="info-item">
              <span class="label">输出格式:</span>
              <el-tag size="small" type="info">{{ formData.format?.toUpperCase() }}</el-tag>
            </div>
          </div>
          <el-divider />
          <div class="preview-sections">
            <div class="section-item" v-for="(r, i) in selectedResults" :key="r.id">
              <span class="section-num">{{ i + 1 }}</span>
              <span>{{ r.title || r.question }}</span>
              <div class="section-tags">
                <el-tag size="small" type="info" v-if="r.insights?.length">洞察</el-tag>
                <el-tag size="small" type="warning" v-if="r.viz">图表</el-tag>
                <el-tag size="small" type="success" v-if="r.report_draft">报告</el-tag>
              </div>
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <!-- Analysis picker dialog -->
    <el-dialog v-model="showPicker" title="选择分析结果" width="750px">
      <el-table
        :data="availableResults"
        v-loading="loadingResults"
        @selection-change="onPickerChange"
        row-key="id"
      >
        <el-table-column type="selection" width="40" />
        <el-table-column prop="title" label="标题" show-overflow-tooltip />
        <el-table-column prop="question" label="原始问题" show-overflow-tooltip />
        <el-table-column label="数据源" width="120">
          <template #default="{ row }">{{ row.datasource_id || '-' }}</template>
        </el-table-column>
        <el-table-column prop="created_at" label="创建时间" width="110">
          <template #default="{ row }">{{ row.created_at?.slice(0, 10) }}</template>
        </el-table-column>
        <el-table-column label="洞察" width="60">
          <template #default="{ row }">{{ row.insights?.length || 0 }}</template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="showPicker = false">取消</el-button>
        <el-button type="primary" @click="confirmPicker">确认添加</el-button>
      </template>
    </el-dialog>
  </div>
</template>
```

### Step 2: Rewrite the script

```typescript
<script setup lang="ts">
import { ref, reactive, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Edit, Monitor, Memo, Plus, Delete, Rank, Document, View } from '@element-plus/icons-vue'
import draggable from 'vuedraggable'
import { listAnalysisResults } from '@/api/bio-ai/data-chat'
import type { SavedAnalysisResult } from '@/api/bio-ai/types'
import { ReportApi } from '@/api/bio-ai'

defineOptions({ name: 'BioAiReportGenerate' })

const router = useRouter()
const generating = ref(false)
const formRef = ref<FormInstance>()

const formData = reactive({
  title: '',
  format: 'html' as string,
  includeCharts: true,
  additionalNotes: ''
})

const rules: FormRules = {
  title: [{ required: true, message: '请输入报告标题', trigger: 'blur' }],
}

const selectedResults = ref<SavedAnalysisResult[]>([])
const showPicker = ref(false)
const loadingResults = ref(false)
const availableResults = ref<SavedAnalysisResult[]>([])
const pickerSelection = ref<SavedAnalysisResult[]>([])

watch(showPicker, async (val) => {
  if (val) {
    loadingResults.value = true
    try {
      const res = await listAnalysisResults({ limit: 200 })
      if (res.code === 0) availableResults.value = res.data || []
    } finally {
      loadingResults.value = false
    }
  }
})

const onPickerChange = (sel: SavedAnalysisResult[]) => {
  pickerSelection.value = sel
}

const confirmPicker = () => {
  for (const item of pickerSelection.value) {
    if (!selectedResults.value.find(r => r.id === item.id)) {
      selectedResults.value.push(item)
    }
  }
  showPicker.value = false
  pickerSelection.value = []
}

const generateReport = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  if (!selectedResults.value.length) {
    ElMessage.warning('请至少选择一项分析结果')
    return
  }

  generating.value = true
  try {
    const res = await ReportApi.generateReportFromAnalysis({
      title: formData.title,
      format: formData.format,
      includeCharts: formData.includeCharts,
      analysisResultIds: selectedResults.value.map(r => r.id),
      additionalNotes: formData.additionalNotes || undefined,
    })
    if (res.code === 0) {
      ElMessage.success('报告已从分析结果生成')
      router.push('/bio-ai/report/list')
    }
  } catch (error) {
    ElMessage.error('生成报告失败')
  } finally {
    generating.value = false
  }
}
</script>
```

### Step 3: Rewrite the styles

```scss
<style lang="scss" scoped>
.report-generate {
  padding: 16px;

  .page-title {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .generate-content {
    display: grid;
    grid-template-columns: 1fr 360px;
    gap: 16px;
    margin-top: 16px;
  }

  .card-header {
    display: flex;
    align-items: center;
    gap: 8px;
    font-weight: 500;
  }

  .analysis-picker {
    width: 100%;

    .selected-results {
      margin-top: 12px;

      .result-card {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 8px 12px;
        background: var(--el-fill-color-light);
        border: 1px solid var(--el-border-color-lighter);
        border-radius: 4px;
        margin-bottom: 6px;

        .drag-handle {
          cursor: grab;
          color: var(--el-text-color-secondary);
        }

        .result-info {
          flex: 1;
          display: flex;
          align-items: center;
          gap: 8px;
          min-width: 0;

          .result-title {
            font-weight: 500;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
          }
        }
      }
    }

    .empty-hint {
      margin-top: 12px;
      padding: 16px;
      text-align: center;
      color: var(--el-text-color-secondary);
      background: var(--el-fill-color-light);
      border-radius: 4px;
    }
  }

  .preview-card {
    .preview-content {
      .preview-title {
        font-size: 18px;
        font-weight: 600;
        text-align: center;
      }

      .preview-info .info-item {
        display: flex;
        align-items: center;
        gap: 8px;
        margin-bottom: 8px;

        .label {
          color: var(--el-text-color-secondary);
          font-size: 13px;
        }
      }

      .preview-sections .section-item {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 8px 12px;
        background: var(--el-fill-color-light);
        border: 1px solid var(--el-border-color-lighter);
        border-radius: 4px;
        margin-bottom: 6px;
        font-size: 13px;

        .section-num {
          width: 20px;
          height: 20px;
          border-radius: 50%;
          background: var(--el-color-primary);
          color: #fff;
          display: flex;
          align-items: center;
          justify-content: center;
          font-size: 12px;
          flex-shrink: 0;
        }

        .section-tags {
          margin-left: auto;
          display: flex;
          gap: 4px;
        }
      }
    }
  }
}

@media (max-width: 900px) {
  .report-generate .generate-content {
    grid-template-columns: 1fr;
  }
}
</style>
```

### Step 4: Commit

```bash
git add yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/report/generate.vue
git commit -m "feat(ui): rewrite report generation - pure assemble from saved analysis results"
```

---

## Task 6: Backend — Generate Report From Analysis Results

**Files:**
- Modify: `bio-ai-service/app/api/v1/analysis.py` (add `generate-from-analysis` endpoint; remove old endpoints)
- Modify: `bio-ai-service/app/services/analysis_service.py` (add `_generate_html_from_analysis_results`; remove old pipeline)

### Step 1: Remove old report generation endpoints from analysis.py

Remove these endpoints:
- `POST /reports` (create_report) — lines 366-390
- `POST /reports/{report_id}/execute` (execute_report) — lines 393-400
- `POST /reports/generate` (generate_report) — lines 403-428
- `GET /analysis/species-distribution` (analyze_species_distribution) — lines 498-530
- `GET /analysis/conservation-status` (analyze_conservation_status) — lines 533-559

Keep these endpoints:
- `GET /reports` (list_reports)
- `GET /reports/{report_id}` (get_report)
- `GET /reports/{report_id}/html` (get_report_html)
- `DELETE /reports/{report_id}` (delete_report)
- All non-report endpoints: quick analysis, metrics, trends

### Step 2: Add `generate-from-analysis` endpoint

In `bio-ai-service/app/api/v1/analysis.py`, add:

```python
from pydantic import BaseModel


class ReportFromAnalysisRequest(BaseModel):
    """Request to generate report from saved analysis results."""
    title: str
    format: str = "html"
    include_charts: bool = True
    analysis_result_ids: List[str]
    additional_notes: Optional[str] = None


@router.post("/reports/generate-from-analysis", response_model=CommonResult[dict])
async def generate_report_from_analysis(
    request: ReportFromAnalysisRequest,
    user: TokenPayload = Depends(get_current_user),
):
    """
    从已保存的BI分析结果组装报告

    从bio_ai_analysis_result表中获取多个分析结果，
    按用户指定的顺序组装成一份结构化报告。
    """
    import uuid
    from app.repositories.analysis_result_repo import AnalysisResultRepository
    from app.repositories.report_repo import ReportRepository
    from app.services.analysis_service import AnalysisService

    result_repo = AnalysisResultRepository()
    report_repo = ReportRepository()

    # Fetch all requested analysis results (preserve order)
    analysis_results = []
    for rid in request.analysis_result_ids:
        r = result_repo.get(rid, tenant_id=user.tenant_id)
        if r:
            analysis_results.append(r)

    if not analysis_results:
        return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg="未找到有效的分析结果")

    # Create report record
    report_id = str(uuid.uuid4())
    report_repo.create(
        report_id=report_id,
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        title=request.title,
        analysis_type="from_analysis",
        status="generating",
        output_format=request.format,
        request_data={
            "mode": "from_analysis",
            "analysis_result_ids": request.analysis_result_ids,
            "include_charts": request.include_charts,
        },
    )

    # Assemble report HTML
    try:
        service = AnalysisService()
        html_content = service.generate_html_from_analysis_results(
            title=request.title,
            analysis_results=analysis_results,
            include_charts=request.include_charts,
            additional_notes=request.additional_notes,
        )

        report_repo.update(report_id, user.tenant_id, {
            "status": "completed",
            "html_content": html_content,
            "result": {
                "sections_count": len(analysis_results),
                "source": "from_analysis",
                "analysis_result_ids": request.analysis_result_ids,
            },
            "completed_at": datetime.now(),
        })

        return CommonResult.success(data={"id": report_id}, msg="报告生成成功")
    except Exception as e:
        report_repo.update(report_id, user.tenant_id, {
            "status": "failed",
            "error_message": str(e),
        })
        raise
```

### Step 3: Add `generate_html_from_analysis_results` to AnalysisService

In `bio-ai-service/app/services/analysis_service.py`, add:

```python
def generate_html_from_analysis_results(
    self,
    title: str,
    analysis_results: List[Dict[str, Any]],
    include_charts: bool = True,
    additional_notes: str = None,
) -> str:
    """Generate HTML report by assembling saved BI analysis results."""
    sections_html = []
    kpi_cards = []

    for i, result in enumerate(analysis_results):
        section_title = result.get("title") or result.get("question", f"分析 {i+1}")
        insights = result.get("insights", [])
        viz = result.get("viz", {})
        data = result.get("data", {})
        sql_text = result.get("sql_text", "")
        report_draft = result.get("report_draft", "")

        # KPI summary from small result sets
        if data and data.get("rows") and len(data["rows"]) <= 5:
            for row in data["rows"][:3]:
                for col, val in row.items():
                    if isinstance(val, (int, float)):
                        kpi_cards.append({"label": col, "value": str(val)})

        section_parts = []

        if insights:
            insights_items = "\n".join(f'<li>{ins}</li>' for ins in insights)
            section_parts.append(f'<h3>关键洞察</h3><ul>{insights_items}</ul>')

        if report_draft:
            section_parts.append(f'<div class="report-draft">{report_draft}</div>')

        if data and data.get("columns") and data.get("rows"):
            cols = data["columns"]
            rows_html = ""
            for row in data["rows"][:20]:
                cells = "".join(f'<td>{row.get(c, "")}</td>' for c in cols)
                rows_html += f"<tr>{cells}</tr>"
            header = "".join(f"<th>{c}</th>" for c in cols)
            section_parts.append(
                f'<h3>数据结果</h3><table class="data-table"><thead><tr>{header}</tr></thead>'
                f'<tbody>{rows_html}</tbody></table>'
            )

        if include_charts and viz:
            import json
            viz_json = json.dumps(viz, ensure_ascii=False)
            section_parts.append(
                f'<div class="chart-container" data-viz=\'{viz_json}\'></div>'
            )

        if sql_text:
            section_parts.append(
                f'<details><summary>查看SQL</summary><pre>{sql_text}</pre></details>'
            )

        section_content = "\n".join(section_parts)
        sections_html.append(
            f'<div class="report-section" data-result-id="{result.get("id", "")}">'
            f'<h2>{section_title}</h2>{section_content}</div>'
        )

    # KPI cards
    kpi_html = ""
    if kpi_cards:
        cards = "\n".join(
            f'<div class="kpi-card"><div class="kpi-value">{c["value"]}</div>'
            f'<div class="kpi-label">{c["label"]}</div></div>'
            for c in kpi_cards[:6]
        )
        kpi_html = f'<div class="kpi-grid">{cards}</div>'

    notes_html = ""
    if additional_notes:
        notes_html = f'<div class="callout callout-info"><strong>补充说明：</strong>{additional_notes}</div>'

    timestamp = datetime.now().strftime("%Y-%m-%d %H:%M")
    section_count = len(analysis_results)

    return f"""<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8">
<title>{title}</title>
<style>
  body {{ font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; max-width: 900px; margin: 0 auto; padding: 20px; color: #333; }}
  h1 {{ color: #1a1a2e; border-bottom: 3px solid #4361ee; padding-bottom: 10px; }}
  h2 {{ color: #4361ee; margin-top: 30px; }}
  .meta {{ color: #666; font-size: 14px; margin-bottom: 20px; }}
  .kpi-grid {{ display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 12px; margin: 20px 0; }}
  .kpi-card {{ background: #f8f9fa; border-radius: 8px; padding: 16px; text-align: center; border: 1px solid #e9ecef; }}
  .kpi-value {{ font-size: 28px; font-weight: 700; color: #4361ee; }}
  .kpi-label {{ font-size: 13px; color: #666; margin-top: 4px; }}
  .report-section {{ margin-bottom: 30px; padding: 20px; border: 1px solid #e9ecef; border-radius: 8px; }}
  .data-table {{ width: 100%; border-collapse: collapse; margin: 10px 0; font-size: 13px; }}
  .data-table th, .data-table td {{ padding: 8px 12px; border: 1px solid #dee2e6; text-align: left; }}
  .data-table th {{ background: #f8f9fa; font-weight: 600; }}
  .data-table tr:nth-child(even) {{ background: #f8f9fa; }}
  .callout {{ padding: 12px 16px; border-radius: 6px; margin: 16px 0; }}
  .callout-info {{ background: #e7f1ff; border-left: 4px solid #4361ee; }}
  .chart-container {{ min-height: 200px; margin: 16px 0; padding: 16px; background: #fafafa; border-radius: 8px; text-align: center; }}
  .report-draft {{ line-height: 1.8; }}
  details {{ margin: 10px 0; }}
  summary {{ cursor: pointer; color: #4361ee; font-size: 14px; }}
  pre {{ background: #f4f4f4; padding: 12px; border-radius: 4px; overflow-x: auto; font-size: 12px; }}
</style>
</head>
<body>
<h1>{title}</h1>
<div class="meta">生成时间：{timestamp} | 来源：{section_count} 项BI分析</div>
{kpi_html}
{notes_html}
{"".join(sections_html)}
</body>
</html>"""
```

### Step 4: Remove old generation pipeline from AnalysisService

Remove these from `analysis_service.py`:
- `ANALYSIS_PROMPTS` dict (lines 34-131)
- `_reports` in-memory dict
- `create_analysis()` method
- `execute_analysis()` method
- `_run_analysis()` method
- `_get_ai_analysis()` method
- `_generate_html()` method (the old one)
- `_generate_charts()` method
- `_generate_summary()` method
- `_parse_ai_response()` method
- `_prepare_data_summary()` method

Keep:
- `quick_analysis()` method (still useful)
- `get_analysis_service()` singleton
- The new `generate_html_from_analysis_results()` method

### Step 5: Commit

```bash
git add bio-ai-service/app/api/v1/analysis.py \
        bio-ai-service/app/services/analysis_service.py
git commit -m "feat: replace one-click report generation with assemble-from-analysis flow"
```

---

## Task 7: Frontend — Import Analysis in Report Editor

**Files:**
- Modify: `yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/report/editor.vue`

### Step 1: Add "import analysis" to quick-insert menu

In `editor.vue`, find the quick-insert section and add a new option:

```vue
<div class="quick-insert-item" @click="showAnalysisImport = true">
  <el-icon><DataAnalysis /></el-icon>
  <span>导入分析结果</span>
</div>
```

### Step 2: Add analysis import dialog

```vue
<el-dialog v-model="showAnalysisImport" title="导入BI分析结果" width="700px">
  <el-table
    :data="importableResults"
    v-loading="loadingImportable"
    @row-dblclick="importAnalysisResult"
    highlight-current-row
  >
    <el-table-column prop="title" label="标题" show-overflow-tooltip />
    <el-table-column prop="question" label="原始问题" show-overflow-tooltip />
    <el-table-column prop="created_at" label="创建时间" width="120">
      <template #default="{ row }">{{ row.created_at?.slice(0, 10) }}</template>
    </el-table-column>
    <el-table-column label="操作" width="100">
      <template #default="{ row }">
        <el-button size="small" type="primary" @click="importAnalysisResult(row)">导入</el-button>
      </template>
    </el-table-column>
  </el-table>
</el-dialog>
```

### Step 3: Add import logic

```typescript
import { listAnalysisResults } from '@/api/bio-ai/data-chat'
import type { SavedAnalysisResult } from '@/api/bio-ai/types'
import { DataAnalysis } from '@element-plus/icons-vue'

const showAnalysisImport = ref(false)
const loadingImportable = ref(false)
const importableResults = ref<SavedAnalysisResult[]>([])

watch(showAnalysisImport, async (val) => {
  if (val) {
    loadingImportable.value = true
    try {
      const res = await listAnalysisResults({ limit: 100 })
      if (res.code === 0) importableResults.value = res.data || []
    } finally {
      loadingImportable.value = false
    }
  }
})

const importAnalysisResult = (result: SavedAnalysisResult) => {
  let md = `## ${result.title || result.question}\n\n`

  if (result.insights?.length) {
    md += '### 关键洞察\n\n'
    md += result.insights.map(i => `- ${i}`).join('\n') + '\n\n'
  }

  if (result.report_draft) {
    md += result.report_draft + '\n\n'
  }

  if (result.data?.columns && result.data?.rows) {
    const cols = result.data.columns
    md += '### 数据结果\n\n'
    md += '| ' + cols.join(' | ') + ' |\n'
    md += '| ' + cols.map(() => '---').join(' | ') + ' |\n'
    for (const row of result.data.rows.slice(0, 20)) {
      md += '| ' + cols.map(c => row[c] ?? '').join(' | ') + ' |\n'
    }
    md += '\n'
  }

  if (result.viz) {
    md += `<!-- chart:${JSON.stringify(result.viz)} -->\n\n`
  }

  insertAtCursor(md)
  showAnalysisImport.value = false
  ElMessage.success('分析结果已导入')
}
```

### Step 4: Commit

```bash
git add yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/report/editor.vue
git commit -m "feat(ui): add analysis result import to report editor quick-insert"
```

---

## Task 8: Clean Up Dead Code

**Files:**
- Delete: `yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/report/templates.vue`
- Modify: `yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/report/index.vue` (remove templates link)

### Step 1: Delete templates.vue

```bash
rm yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/report/templates.vue
```

### Step 2: Remove templates references from index.vue

In `index.vue`, find any router-link or el-button that navigates to `/bio-ai/report/templates` and remove it. Also remove the `downloadReportPdf` button if it exists (no backend).

### Step 3: Commit

```bash
git add -A yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/report/
git commit -m "chore: remove dead templates page and clean up report list links"
```

---

## Task 9: SQL Migration & Integration Test

**Files:**
- Create: `bio-ai-service/migrations/add_bio_ai_analysis_result.sql`
- Create: `bio-ai-service/tests/integration/test_analysis_result_flow.py`

### Step 1: Write SQL migration

```sql
-- Migration: Add bio_ai_analysis_result table
-- Date: 2026-03-08

CREATE TABLE IF NOT EXISTS `bio_ai_analysis_result` (
  `id` VARCHAR(36) NOT NULL COMMENT 'UUID主键',
  `tenant_id` BIGINT NOT NULL COMMENT '租户ID',
  `user_id` BIGINT DEFAULT NULL COMMENT '用户ID',
  `datasource_id` VARCHAR(64) DEFAULT NULL COMMENT '数据源ID',
  `question` TEXT NOT NULL COMMENT '原始问题',
  `title` VARCHAR(256) DEFAULT NULL COMMENT '显示标题',
  `sql_text` TEXT DEFAULT NULL COMMENT '执行的SQL',
  `data_json` TEXT DEFAULT NULL COMMENT '查询结果DataResult',
  `viz_json` TEXT DEFAULT NULL COMMENT '可视化规格VizSpec',
  `semantic_json` TEXT DEFAULT NULL COMMENT '语义分析结果',
  `sql_plan_json` TEXT DEFAULT NULL COMMENT 'SQL计划详情',
  `insights_json` TEXT DEFAULT NULL COMMENT '洞察列表',
  `followups_json` TEXT DEFAULT NULL COMMENT '推荐追问',
  `report_draft` TEXT DEFAULT NULL COMMENT 'Markdown报告草稿',
  `skill_name` VARCHAR(128) DEFAULT NULL COMMENT '使用的技能',
  `row_count` INT DEFAULT NULL COMMENT '结果行数',
  `latency_ms` INT DEFAULT NULL COMMENT '延迟(ms)',
  `model_name` VARCHAR(64) DEFAULT NULL COMMENT 'LLM模型',
  `status` VARCHAR(16) NOT NULL DEFAULT 'completed' COMMENT '状态',
  `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
  `deleted` SMALLINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_user` (`tenant_id`, `user_id`),
  KEY `idx_tenant_datasource` (`tenant_id`, `datasource_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BI分析结果持久化表';
```

### Step 2: Write integration test

```python
# bio-ai-service/tests/integration/test_analysis_result_flow.py
"""Integration test: save BI result -> list -> import into report."""

import pytest
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

from app.models.db.base import Base
from app.repositories.analysis_result_repo import AnalysisResultRepository


@pytest.fixture
def repo():
    engine = create_engine("sqlite:///:memory:")
    Base.metadata.create_all(engine)
    factory = sessionmaker(bind=engine, expire_on_commit=False)
    return AnalysisResultRepository(session_factory=factory)


def test_full_flow(repo):
    """Save a BI result, list it, fetch detail, delete it."""
    saved = repo.create(
        result_id="flow-001",
        tenant_id=1,
        user_id=100,
        datasource_id="ds-001",
        question="每月新增物种数量趋势",
        title="物种增长趋势分析",
        data_json={"columns": ["month", "new_species"], "rows": [{"month": "2026-01", "new_species": 5}]},
        viz_json={"chartType": "line", "title": "新增物种趋势"},
        insights=["2月新增物种最多", "整体呈上升趋势"],
        followups=["哪些区域贡献最多新物种？"],
        row_count=12,
    )
    assert saved["id"] == "flow-001"

    results = repo.list_by_user(tenant_id=1, user_id=100)
    assert len(results) == 1
    assert results[0]["title"] == "物种增长趋势分析"
    assert results[0]["insights"] == ["2月新增物种最多", "整体呈上升趋势"]

    detail = repo.get("flow-001", tenant_id=1)
    assert detail["viz"]["chartType"] == "line"
    assert detail["data"]["columns"] == ["month", "new_species"]

    assert repo.delete("flow-001", tenant_id=1) is True
    assert repo.get("flow-001", tenant_id=1) is None
```

### Step 3: Run integration test

```bash
cd bio-ai-service && python -m pytest tests/integration/test_analysis_result_flow.py -v
```

Expected: PASS

### Step 4: Commit

```bash
git add bio-ai-service/migrations/add_bio_ai_analysis_result.sql \
        bio-ai-service/tests/integration/test_analysis_result_flow.py
git commit -m "feat: add SQL migration and integration test for analysis result persistence"
```

---

## Task 10: End-to-End Verification

### Step 1: Start backend and verify endpoints

```bash
cd bio-ai-service && uvicorn app.main:app --reload --port 8001
```

Verify:
1. `POST /data-chat/analyze` — run a BI analysis (should still work)
2. `POST /data-chat/save` — save the result
3. `GET /analysis/analysis-results` — list saved results
4. `GET /analysis/analysis-results/{id}` — get detail
5. `POST /analysis/reports/generate-from-analysis` — generate report from saved results
6. `POST /analysis/reports/generate` — should return 404 (removed)

### Step 2: Frontend verification

1. Navigate to BI smart analysis page, run an analysis, click "保存分析结果" button
2. Navigate to report generation page — should show the new "assemble from analysis" UI (no AI mode toggle)
3. Select saved analysis results via picker, drag to reorder, generate report
4. Navigate to report editor, use "导入分析结果" from quick-insert
5. Verify report list page has no "templates" link

### Step 3: Final commit (if any fixes needed)

```bash
git add -A && git commit -m "fix: end-to-end fixes for analysis-to-report integration"
```

---

## Self-Review Checklist

- [x] **Spec coverage**: Persistence (Task 1-2), save button (Task 4), report assembly (Task 5-6), editor import (Task 7), cleanup (Task 8)
- [x] **No placeholders**: Every step has actual code, file paths, and test commands
- [x] **Type consistency**: `SavedAnalysisResult` TS interface matches `BioAiAnalysisResult` ORM `_to_dict` keys
- [x] **Dead code removed**: Old `ANALYSIS_PROMPTS`, one-click endpoints, `templates.vue`, dead API functions all removed
- [x] **Repository pattern**: Follows existing `ReportRepository` pattern exactly
- [x] **Frontend patterns**: Uses existing `bioAiRequest`, `CommonResult`, Element Plus patterns

## Execution Handoff

**Plan complete. Two execution options:**

1. **Subagent-Driven (recommended)** — Dispatch a fresh subagent per task, review between tasks, fast iteration

2. **Inline Execution** — Execute tasks in this session batch by batch with checkpoints

**Which approach?**
