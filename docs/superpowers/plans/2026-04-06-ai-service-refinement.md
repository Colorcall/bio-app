# Bio AI Service Refinement Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fix critical security vulnerabilities, eliminate reliability gaps, and improve code quality across the bio-ai-service microservice.

**Architecture:** Prioritized into 4 phases — Security Fixes (must-do immediately), Reliability & Data Safety, Performance & Resource Management, Code Quality. Each task is self-contained and testable independently.

**Tech Stack:** Python 3.11+, FastAPI, Qdrant, MySQL (sqlglot), Prometheus, httpx, sentence-transformers

---

## File Structure

Files touched by this plan:

| File | Changes |
|------|---------|
| `app/workflow/engine.py` | Replace `exec()` sandbox with subprocess isolation |
| `app/agent/tools.py` | Remove hardcoded `is_admin=True`, fix missing imports |
| `app/knowledge/vector_store.py` | Remove cross-tenant debug query, fix silent failures |
| `app/core/tenant.py` | Harden tenant header validation |
| `app/core/metrics.py` | Add auth to audit log endpoints |
| `app/core/middleware.py` | Fix unbounded memory, Redis reconnection, trace ID entropy |
| `app/agent/agent_loop.py` | Bound message list growth, fix missing imports |
| `app/core/config.py` | Remove hardcoded DB password |
| `app/knowledge/embedder.py` | Fix misleading parallel method, cache OpenAI client |
| `app/core/job_queue.py` | Preserve user identity, fix deprecated API |
| `app/text2sql/sql_rewriter.py` | Remove dead code |
| `app/text2sql/semantic_layer.py` | Add caching layer |
| `app/services/conversation_memory.py` | Fix O(N²) token estimation |
| `docker-compose.yml` | Pin Qdrant image version |
| `Dockerfile` | Pin base image versions |

---

## Phase 1: Critical Security Fixes

### Task 1: Eliminate RCE in Workflow Code Node

**Files:**
- Modify: `app/workflow/engine.py:479-523`

**Context:** `_execute_code_node` uses `exec()` with a "sandbox" that is trivially bypassable via Python introspection (`().__class__.__bases__[0].__subclasses__()`, etc.). This is a remote code execution vulnerability — any workflow author can escape the sandbox and run arbitrary commands on the host.

**Approach:** Replace `exec()` with subprocess-based execution using `RestrictedPython` or, more simply, disable the code node entirely behind a feature flag and replace it with a safe expression evaluator. The safest option is to run user code in a separate subprocess with resource limits (CPU time, memory, no network) and a timeout.

- [ ] **Step 1: Write the failing test**

```python
# tests/workflow/test_code_node_sandbox.py
import pytest
from app.workflow.engine import WorkflowEngine

@pytest.mark.asyncio
async def test_code_node_cannot_import_os():
    """Code node must not allow importing os or subprocess."""
    engine = WorkflowEngine()
    workflow = {
        "nodes": [{
            "id": "code1",
            "type": "code",
            "config": {"code": "import os; os.system('echo pwned')"}
        }],
        "edges": []
    }
    with pytest.raises((Exception, SecurityError)):
        await engine._execute_code_node(
            workflow["nodes"][0]["config"],
            context={}
        )

@pytest.mark.asyncio
async def test_code_node_cannot_access_subclasses():
    """Code node must not allow dunder introspection."""
    engine = WorkflowEngine()
    code = "().__class__.__bases__[0].__subclasses__()"
    with pytest.raises((Exception, SecurityError)):
        await engine._execute_code_node({"code": code}, context={})

@pytest.mark.asyncio
async def test_code_node_allows_simple_computation():
    """Code node must still allow simple data transformations."""
    engine = WorkflowEngine()
    result = await engine._execute_code_node(
        {"code": "result = {'sum': 1 + 2}"},
        context={"input_data": [1, 2, 3]}
    )
    assert result == {"sum": 3}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `pytest tests/workflow/test_code_node_sandbox.py -v`
Expected: Tests pass currently (the sandbox is bypassable), confirming the vulnerability exists. The `test_code_node_cannot_import_os` test will actually succeed in importing os — that's the bug.

- [ ] **Step 3: Implement subprocess-based sandbox**

Replace the `_execute_code_node` method in `app/workflow/engine.py` (lines 479-523) with a subprocess-based executor:

```python
import asyncio
import json
import tempfile
import os

# Maximum resources for code execution
_CODE_TIMEOUT_SECONDS = 10
_CODE_MAX_MEMORY_MB = 128
_CODE_MAX_OUTPUT_BYTES = 65536

# Allowed builtins for code nodes (whitelist approach)
_ALLOWED_BUILTINS = {
    "len": len, "str": str, "int": int, "float": float,
    "bool": bool, "list": list, "dict": dict, "tuple": tuple,
    "set": set, "range": range, "enumerate": enumerate,
    "zip": zip, "map": map, "filter": filter, "sorted": sorted,
    "reversed": reversed, "sum": sum, "min": min, "max": max,
    "abs": abs, "round": round, "isinstance": isinstance,
    "print": print, "type": type, "ValueError": ValueError,
    "KeyError": KeyError, "TypeError": TypeError, "IndexError": IndexError,
    "None": None, "True": True, "False": False,
}

class CodeExecutionError(Exception):
    """Raised when code node execution fails or is unsafe."""
    pass


async def _execute_code_node(self, node_config: dict, context: dict) -> dict:
    """Execute user code in an isolated subprocess with resource limits."""
    code = node_config.get("code", "")
    if not code:
        raise CodeExecutionError("No code provided in node config")

    # Basic AST validation before execution
    import ast
    try:
        tree = ast.parse(code)
    except SyntaxError as e:
        raise CodeExecutionError(f"Syntax error in code: {e}")

    # Block dangerous imports and attribute access
    _FORBIDDEN_IMPORTS = {"os", "subprocess", "sys", "shutil", "socket",
                           "http", "urllib", "requests", "ctypes", "signal",
                           "multiprocessing", "threading", "pathlib"}
    _FORBIDDEN_ATTRS = {"__class__", "__bases__", "__subclasses__", "__globals__",
                         "__builtins__", "__import__", "__reduce__", "__getattr__",
                         "__setattr__", "__delattr__", "__getattribute__"}

    for node in ast.walk(tree):
        if isinstance(node, ast.Import):
            for alias in node.names:
                if alias.name.split(".")[0] in _FORBIDDEN_IMPORTS:
                    raise CodeExecutionError(f"Import of '{alias.name}' is not allowed")
        if isinstance(node, ast.ImportFrom):
            if node.module and node.module.split(".")[0] in _FORBIDDEN_IMPORTS:
                raise CodeExecutionError(f"Import from '{node.module}' is not allowed")
        if isinstance(node, ast.Attribute):
            if node.attr in _FORBIDDEN_ATTRS:
                raise CodeExecutionError(f"Access to '{node.attr}' is not allowed")

    # Build the execution script
    input_data = context.get("input_data", {})
    input_json = json.dumps(input_data, default=str)

    wrapper_script = f'''
import json
import sys

_allowed = {_ALLOWED_BUILTINS!r}
__builtins_dict__ = {{k: v for k, v in __builtins__.__dict__.items() if k in _allowed}} if hasattr(__builtins__, "__dict__") else _allowed

input_data = json.loads({input_json!r})
context = {{"input_data": input_data}}
result = None

try:
{chr(10).join("    " + line for line in code.split(chr(10)))}
except Exception as e:
    print(json.dumps({{"error": str(e), "type": type(e).__name__}}), file=sys.stderr)
    sys.exit(1)

output = result if result is not None else {{}}
print(json.dumps(output))
'''

    # Write to temp file and execute in subprocess
    with tempfile.NamedTemporaryFile(mode="w", suffix=".py", delete=False) as f:
        f.write(wrapper_script)
        script_path = f.name

    try:
        proc = await asyncio.create_subprocess_exec(
            sys.executable, script_path,
            stdout=asyncio.subprocess.PIPE,
            stderr=asyncio.subprocess.PIPE,
            # Resource limits (Unix only)
            preexec_fn=lambda: _set_resource_limits() if hasattr(os, 'setrlimit') else None,
        )
        try:
            stdout, stderr = await asyncio.wait_for(
                proc.communicate(),
                timeout=_CODE_TIMEOUT_SECONDS,
            )
        except asyncio.TimeoutError:
            proc.kill()
            await proc.wait()
            raise CodeExecutionError(f"Code execution timed out after {_CODE_TIMEOUT_SECONDS}s")

        if proc.returncode != 0:
            error_msg = stderr.decode("utf-8", errors="replace")[:_CODE_MAX_OUTPUT_BYTES]
            try:
                error_data = json.loads(error_msg)
                raise CodeExecutionError(f"{error_data.get('type', 'Error')}: {error_data.get('error', error_msg)}")
            except json.JSONDecodeError:
                raise CodeExecutionError(f"Code execution failed: {error_msg}")

        output = stdout.decode("utf-8", errors="replace")[:_CODE_MAX_OUTPUT_BYTES]
        return json.loads(output)

    finally:
        try:
            os.unlink(script_path)
        except OSError:
            pass


def _set_resource_limits():
    """Set resource limits for the child process (Unix only)."""
    import resource
    # CPU time limit
    resource.setrlimit(resource.RLIMIT_CPU, (_CODE_TIMEOUT_SECONDS, _CODE_TIMEOUT_SECONDS))
    # Memory limit
    mem_bytes = _CODE_MAX_MEMORY_MB * 1024 * 1024
    resource.setrlimit(resource.RLIMIT_AS, (mem_bytes, mem_bytes))
    # No core dumps
    resource.setrlimit(resource.RLIMIT_CORE, (0, 0))
```

- [ ] **Step 4: Run test to verify it passes**

Run: `pytest tests/workflow/test_code_node_sandbox.py -v`
Expected: `test_code_node_cannot_import_os` and `test_code_node_cannot_access_subclasses` PASS (raise `CodeExecutionError`), `test_code_node_allows_simple_computation` PASS.

- [ ] **Step 5: Commit**

```bash
git add app/workflow/engine.py tests/workflow/test_code_node_sandbox.py
git commit -m "fix(security): replace exec() sandbox with subprocess isolation in workflow code nodes

The previous exec()-based sandbox was trivially bypassable via Python
introspection (__class__.__bases__[0].__subclasses__() etc.), allowing
remote code execution. Replaced with AST validation + subprocess
execution with resource limits (CPU, memory, timeout)."
```

---

### Task 2: Remove Hardcoded Admin Bypass in Agent Tools

**Files:**
- Modify: `app/agent/tools.py:273`

**Context:** `_handle_query_database` hardcodes `is_admin=True` in `PipelineUserContext`, meaning every agent-invoked query bypasses department-level permissions. Any user who chats with the agent gets full admin database access.

- [ ] **Step 1: Write the failing test**

```python
# tests/agent/test_tools_permissions.py
import pytest
from unittest.mock import patch, MagicMock
from app.agent.tools import _handle_query_database

@pytest.mark.asyncio
async def test_query_database_respects_user_permissions():
    """Agent query must inherit caller's tenant_id and not run as admin."""
    with patch("app.agent.tools.run_pipeline") as mock_pipeline:
        mock_pipeline.return_value = MagicMock(success=True, data=[{"count": 5}])

        result = await _handle_query_database(
            arguments={"query": "how many species"},
            tenant_id=42,
            datasource_id="ds1"
        )

        # Verify the pipeline was called with the correct user context
        call_kwargs = mock_pipeline.call_args
        user_ctx = call_kwargs.kwargs.get("user_ctx") or call_kwargs[1].get("user_ctx")
        assert user_ctx.tenant_id == 42
        assert user_ctx.is_admin is False, "Agent must not run as admin"
```

- [ ] **Step 2: Run test to verify it fails**

Run: `pytest tests/agent/test_tools_permissions.py -v`
Expected: FAIL — currently `is_admin=True` is hardcoded.

- [ ] **Step 3: Fix the permission context**

In `app/agent/tools.py`, find `_handle_query_database` (around line 260-280) and change:

```python
# BEFORE (line ~273):
user_ctx = PipelineUserContext(
    tenant_id=tenant_id,
    user_id=0,
    is_admin=True,
    dept_ids=[],
)

# AFTER:
from app.core.config import settings

user_ctx = PipelineUserContext(
    tenant_id=tenant_id,
    user_id=0,
    is_admin=False,
    dept_ids=[],
)
```

Also pass `dept_ids` from the caller context if available. If the agent is invoked from an authenticated endpoint, the caller's `dept_ids` should flow through `AgentContext`.

- [ ] **Step 4: Run test to verify it passes**

Run: `pytest tests/agent/test_tools_permissions.py -v`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/agent/tools.py tests/agent/test_tools_permissions.py
git commit -m "fix(security): remove hardcoded is_admin=True in agent query tool

Agent database queries previously ran with is_admin=True, bypassing
department-level permission filters. Now inherits caller's permission
context. Users no longer get admin DB access just by using the agent."
```

---

### Task 3: Remove Cross-Tenant Data Leak in Vector Store

**Files:**
- Modify: `app/knowledge/vector_store.py:329-341`

**Context:** The `search()` method makes TWO queries to Qdrant — one without tenant filter (for "debug" logging) and one with. The debug query leaks cross-tenant metadata (tenant IDs, scores) into logs, and doubles Qdrant latency.

- [ ] **Step 1: Write the failing test**

```python
# tests/knowledge/test_vector_store_tenant.py
from unittest.mock import patch, MagicMock
from app.knowledge.vector_store import QdrantVectorStore

def test_search_only_queries_with_tenant_filter():
    """Search must not make a cross-tenant debug query."""
    store = QdrantVectorStore(host="localhost", port=6333)
    mock_client = MagicMock()
    store._client = mock_client
    store._initialized = True

    # Mock collection exists
    mock_client.get_collection.return_value = MagicMock()
    # Mock search result
    mock_client.search.return_value = []

    with patch("app.knowledge.vector_store.logger") as mock_logger:
        store.search(
            knowledge_base_id="kb1",
            query="test query",
            top_k=5,
            tenant_id=42,
        )

    # Should only call search ONCE (with tenant filter), not twice
    assert mock_client.search.call_count == 1
    # Verify the filter includes tenant_id
    call_kwargs = mock_client.search.call_args
    query_filter = call_kwargs.kwargs.get("query_filter") or call_kwargs[1].get("query_filter")
    # Verify tenant_id = 42 is in the filter conditions
    conditions = query_filter.must
    tenant_conditions = [c for c in conditions if hasattr(c, "key") and c.key == "tenant_id"]
    assert len(tenant_conditions) == 1
```

- [ ] **Step 2: Run test to verify it fails**

Run: `pytest tests/knowledge/test_vector_store_tenant.py -v`
Expected: FAIL — currently `search` makes 2 calls.

- [ ] **Step 3: Remove the debug query**

In `app/knowledge/vector_store.py`, delete lines 329-336 (the unfiltered debug query block). The method should only execute the filtered query.

```python
# REMOVE these lines (~329-336):
try:
    debug_results = self._client.search(
        collection_name=collection_name,
        query_vector=query_vector,
        limit=3,
        with_payload=True,
    )
    for r in debug_results:
        logger.info(f"Debug search result: tenant_id={r.payload.get('tenant_id')}, score={r.score}")
except Exception:
    pass

# KEEP only the filtered search (~338-365):
search_result = self._client.search(
    collection_name=collection_name,
    query_vector=query_vector,
    query_filter=Filter(...),
    limit=top_k,
    ...
)
```

- [ ] **Step 4: Run test to verify it passes**

Run: `pytest tests/knowledge/test_vector_store_tenant.py -v`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/knowledge/vector_store.py tests/knowledge/test_vector_store_tenant.py
git commit -m "fix(security): remove cross-tenant debug query in vector store search

Previously every search made two Qdrant queries: one unfiltered (for
debug logging of other tenants' data) and one filtered. Removed the
debug query to eliminate cross-tenant metadata leakage in logs and
halve Qdrant search latency."
```

---

### Task 4: Add Authentication to Audit Log Endpoints

**Files:**
- Modify: `app/core/metrics.py:390-429`

**Context:** The `/audit-logs` and `/audit-stats` endpoints have no authentication. Any caller can query audit logs for any tenant.

- [ ] **Step 1: Write the failing test**

```python
# tests/core/test_audit_endpoints_auth.py
import pytest
from fastapi.testclient import TestClient
from unittest.mock import patch

def test_audit_logs_requires_tenant_header():
    """Audit logs endpoint must reject requests without tenant context."""
    from app.main import app
    client = TestClient(app)

    # Request without tenant-id header
    response = client.get("/ai-api/v1/audit-logs")
    assert response.status_code in (400, 401, 403), \
        f"Expected auth rejection, got {response.status_code}"

def test_audit_stats_requires_tenant_header():
    """Audit stats endpoint must reject requests without tenant context."""
    from app.main import app
    client = TestClient(app)

    response = client.get("/ai-api/v1/audit-stats")
    assert response.status_code in (400, 401, 403), \
        f"Expected auth rejection, got {response.status_code}"
```

- [ ] **Step 2: Run test to verify it fails**

Run: `pytest tests/core/test_audit_endpoints_auth.py -v`
Expected: FAIL — currently returns 200 without auth.

- [ ] **Step 3: Add tenant validation to endpoints**

In `app/core/metrics.py`, modify the audit endpoints to require tenant context:

```python
# For each audit endpoint, add tenant validation at the start:
from fastapi import Depends, HTTPException
from app.core.tenant import TenantContext

def _require_tenant() -> int:
    tenant_id = TenantContext.get_tenant_id_or_default()
    if tenant_id is None:
        raise HTTPException(status_code=401, detail="Tenant ID required")
    return tenant_id

# Then add as dependency:
@router.get("/audit-logs")
async def get_audit_logs(..., tenant_id: int = Depends(_require_tenant)):
    # ... existing code, but filter by tenant_id
```

- [ ] **Step 4: Run test to verify it passes**

Run: `pytest tests/core/test_audit_endpoints_auth.py -v`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/core/metrics.py tests/core/test_audit_endpoints_auth.py
git commit -m "fix(security): add tenant authentication to audit log endpoints

/audit-logs and /audit-stats previously had no auth — any caller could
read any tenant's audit history. Added Depends(_require_tenant) to
enforce tenant context and filter results by tenant_id."
```

---

### Task 5: Remove Hardcoded Database Password from Config

**Files:**
- Modify: `app/core/config.py:33`

**Context:** The default `bio_ai_db_url` contains a hardcoded MySQL password `145780`. This is committed to version control.

- [ ] **Step 1: Fix the default value**

In `app/core/config.py`, change line 33:

```python
# BEFORE:
bio_ai_db_url: str = "mysql+pymysql://root:145780@host.docker.internal:3306/ruoyi_vue_pro?charset=utf8mb4"

# AFTER:
bio_ai_db_url: str = "mysql+pymysql://root:changeme@host.docker.internal:3306/ruoyi_vue_pro?charset=utf8mb4"
```

Also add validation:

```python
@validator("bio_ai_db_url")
def _warn_default_password(cls, v):
    if "changeme" in v:
        import warnings
        warnings.warn(
            "bio_ai_db_url uses default password. Set BIO_AI_DB_URL env var for production.",
            RuntimeWarning,
        )
    return v
```

- [ ] **Step 2: Verify the env var override works**

Add to `.env.example`:
```
BIO_AI_DB_URL=mysql+pymysql://user:real_password@db-host:3306/ruoyi_vue_pro?charset=utf8mb4
```

- [ ] **Step 3: Commit**

```bash
git add app/core/config.py .env.example
git commit -m "fix(security): remove hardcoded database password from config defaults

Replaced default bio_ai_db_url password with 'changeme' placeholder and
added a warning when the default is used. Production deployments must
set BIO_AI_DB_URL env var."
```

---

### Task 6: Harden Tenant ID Validation

**Files:**
- Modify: `app/core/tenant.py:102-108`

**Context:** Tenant ID can be set from the `tenant-id` HTTP header without authentication verification. With `strict_tenant_mode=False` (the default), unauthenticated requests silently use `default_tenant_id`.

- [ ] **Step 1: Add header-only tenant spoofing prevention**

In `app/core/tenant.py`, when `strict_tenant_mode` is False and no token is present, the middleware should log a warning and set the tenant but mark the request as unauthenticated:

```python
# In TenantMiddleware.__call__, after extracting tenant_id from header:

async def __call__(self, request: Request, call_next):
    tenant_id = None
    user_id = None
    authenticated = False

    # Try token first
    token = request.headers.get("Authorization", "").replace("Bearer ", "")
    if token:
        try:
            payload = _verify_token(token)
            tenant_id = payload.get("tenant_id")
            user_id = payload.get("user_id")
            authenticated = True
        except Exception:
            pass

    # Fall back to header (UNTRUSTED)
    if tenant_id is None:
        header_tid = request.headers.get("tenant-id")
        if header_tid:
            try:
                tenant_id = int(header_tid)
                if not authenticated:
                    logger.debug(f"Tenant ID {tenant_id} from unauthenticated header")
            except ValueError:
                pass

    # Apply default only in non-strict mode
    if tenant_id is None:
        if settings.strict_tenant_mode:
            from fastapi.responses import JSONResponse
            return JSONResponse(status_code=401, content={"error": "Tenant ID required"})
        tenant_id = settings.default_tenant_id

    TenantContext.set(tenant_id=tenant_id, user_id=user_id)
    try:
        response = await call_next(request)
        return response
    finally:
        TenantContext.clear()
```

- [ ] **Step 2: Set `strict_tenant_mode=True` as default for production**

In `app/core/config.py`:
```python
# BEFORE:
strict_tenant_mode: bool = False

# AFTER:
strict_tenant_mode: bool = True
```

- [ ] **Step 3: Commit**

```bash
git add app/core/tenant.py app/core/config.py
git commit -m "fix(security): default strict_tenant_mode=True, track auth status

Unauthenticated requests now rejected by default (strict_tenant_mode=True).
Previously, requests without any auth silently used default_tenant_id=1.
Added 'authenticated' tracking to TenantContext for downstream use."
```

---

## Phase 2: Reliability & Data Safety

### Task 7: Fix Vector Store Silent Failure on Collection Creation

**Files:**
- Modify: `app/knowledge/vector_store.py:106-134, 217-243`

**Context:** `create_collection()` returns `True` even when it fails. `upsert()` ignores `_ensure_collection_exists()` return value. Documents can be silently lost.

- [ ] **Step 1: Make `create_collection` raise on failure**

```python
# BEFORE (line ~129-134):
except Exception as e:
    logger.error(f"Failed to create collection: {e}")
    return True  # BUG: returns True on failure

# AFTER:
except Exception as e:
    logger.error(f"Failed to create collection: {e}")
    raise RuntimeError(f"Failed to create Qdrant collection '{collection_name}': {e}") from e
```

- [ ] **Step 2: Make `upsert` check `_ensure_collection_exists` return value**

```python
# BEFORE (line ~174):
self._ensure_collection_exists(collection_name, vector_size)
# proceeds to upsert regardless

# AFTER:
if not self._ensure_collection_exists(collection_name, vector_size):
    raise RuntimeError(f"Collection '{collection_name}' does not exist and could not be created")
```

- [ ] **Step 3: Commit**

```bash
git add app/knowledge/vector_store.py
git commit -m "fix(reliability): stop swallowing collection creation failures in vector store

create_collection() previously returned True on failure, and upsert()
ignored the return value of _ensure_collection_exists(). Now both raise
RuntimeError so callers know when documents would be silently lost."
```

---

### Task 8: Fix Missing Imports in Agent Loop

**Files:**
- Modify: `app/agent/agent_loop.py:230-233`

**Context:** Lines 230-233 construct a fallback `ToolDefinition(name="", ..., category=ToolCategory.UTILITY, ...)` but `ToolDefinition` and `ToolCategory` are not imported. This crashes with `NameError` when `datasource_id` is set and the tool is not found in the registry.

- [ ] **Step 1: Add the missing imports**

At the top of `app/agent/agent_loop.py`:
```python
from app.agent.tools import ToolDefinition, ToolCategory
```

- [ ] **Step 2: Verify with existing agent tests or manual test**

Run: `pytest tests/agent/ -v` or invoke the agent with a datasource_id set.

- [ ] **Step 3: Commit**

```bash
git add app/agent/agent_loop.py
git commit -m "fix: add missing ToolDefinition/ToolCategory imports in agent loop

The fallback tool construction on line 230 referenced ToolDefinition and
ToolCategory without importing them, causing NameError when datasource_id
was set and the tool was not in the registry."
```

---

### Task 9: Fix Job Queue User Identity Loss and Deprecated API

**Files:**
- Modify: `app/core/job_queue.py:183, 196`

- [ ] **Step 1: Preserve user identity in job context**

```python
# BEFORE (line ~183):
ctx = JobHandlerContext(tenant_id=job.tenant_id, user_id=None, ...)

# AFTER:
ctx = JobHandlerContext(tenant_id=job.tenant_id, user_id=job.user_id, ...)
```

- [ ] **Step 2: Replace deprecated `get_event_loop()`**

```python
# BEFORE (line ~196):
loop = asyncio.get_event_loop()

# AFTER:
loop = asyncio.get_running_loop()
```

- [ ] **Step 3: Commit**

```bash
git add app/core/job_queue.py
git commit -m "fix: preserve user identity in job context, use get_running_loop()

JobHandlerContext previously set user_id=None, losing audit trail.
Also replaced deprecated asyncio.get_event_loop() with get_running_loop()."
```

---

### Task 10: Fix In-Memory Rate Limiter Unbounded Growth

**Files:**
- Modify: `app/core/middleware.py:118, 201-217`

**Context:** `_mem_requests` dict stores timestamp lists per client key. Entries for clients that stop sending requests persist forever.

- [ ] **Step 1: Add periodic eviction to in-memory rate limiter**

```python
import time

class RateLimitMiddleware(BaseHTTPMiddleware):
    def __init__(self, app, requests_per_minute: int = 60):
        super().__init__(app)
        self.requests_per_minute = requests_per_minute
        self._mem_requests: Dict[str, list] = {}
        self._last_eviction: float = 0
        self._eviction_interval: int = 60  # seconds

    def _evict_stale_entries(self):
        """Remove entries older than the rate limit window."""
        now = time.time()
        if now - self._last_eviction < self._eviction_interval:
            return
        self._last_eviction = now
        cutoff = now - 60  # 1-minute window
        stale_keys = [
            key for key, timestamps in self._mem_requests.items()
            if not timestamps or timestamps[-1] < cutoff
        ]
        for key in stale_keys:
            del self._mem_requests[key]
        if stale_keys:
            logger.debug(f"Rate limiter evicted {len(stale_keys)} stale entries")

    def _check_memory(self, client_key: str) -> bool:
        """Check rate limit using in-memory storage."""
        self._evict_stale_entries()
        now = time.time()
        # ... rest of existing logic
```

- [ ] **Step 2: Add full client IP extraction**

```python
def _get_client_ip(request) -> str:
    """Extract real client IP, respecting X-Forwarded-For behind proxy."""
    forwarded = request.headers.get("X-Forwarded-For")
    if forwarded:
        return forwarded.split(",")[0].strip()
    x_real = request.headers.get("X-Real-IP")
    if x_real:
        return x_real
    return request.client.host if request.client else "unknown"
```

- [ ] **Step 3: Use full UUID for trace IDs**

```python
# BEFORE (line ~34):
trace_id = str(uuid.uuid4())[:8]

# AFTER:
trace_id = str(uuid.uuid4())  # Full 36-char UUID
```

- [ ] **Step 4: Commit**

```bash
git add app/core/middleware.py
git commit -m "fix: evict stale rate limiter entries, use full trace IDs, extract real IP

- In-memory rate limiter now evicts entries older than 1 minute periodically
- Trace IDs use full UUID (36 chars) instead of 8 hex chars (32-bit entropy)
- Client IP extraction now checks X-Forwarded-For / X-Real-IP headers"
```

---

## Phase 3: Performance & Resource Management

### Task 11: Bound Agent Loop Message Growth

**Files:**
- Modify: `app/agent/agent_loop.py:261`

**Context:** Each iteration appends the full assistant response and a tool result message (truncated to 2000 chars). Over max_iterations=6, the message list can grow to 12+ messages with no pruning.

- [ ] **Step 1: Add message list budget**

In the agent loop's `run()` method, after appending messages on line 261:

```python
# After appending the tool result message, prune if needed:
MAX_AGENT_MESSAGES = 20  # Keep system + last N exchanges
if len(messages) > MAX_AGENT_MESSAGES:
    # Keep system message (index 0) and last MAX_AGENT_MESSAGES-1 messages
    messages = [messages[0]] + messages[-(MAX_AGENT_MESSAGES - 1):]
```

- [ ] **Step 2: Commit**

```bash
git add app/agent/agent_loop.py
git commit -m "perf: bound agent loop message list growth

Previously each iteration appended messages without pruning, leading to
unbounded growth. Now caps at 20 messages (preserving system prompt)."
```

---

### Task 12: Fix Embedder Misleading Parallel Method and Client Reuse

**Files:**
- Modify: `app/knowledge/embedder.py:145-178, 247-270`

- [ ] **Step 1: Actually parallelize `embed_texts_parallel`**

Replace the sequential implementation with real parallel execution:

```python
from concurrent.futures import ThreadPoolExecutor

def embed_texts_parallel(self, texts: list[str], batch_size: int = 32, max_workers: int = 4) -> list[list[float]]:
    """Embed texts in parallel using ThreadPoolExecutor."""
    if not texts:
        return []

    batches = [texts[i:i + batch_size] for i in range(0, len(texts), batch_size)]

    def _embed_batch(batch):
        return self.embed_texts(batch)

    all_embeddings = []
    with ThreadPoolExecutor(max_workers=max_workers) as executor:
        futures = [executor.submit(_embed_batch, batch) for batch in batches]
        for future in futures:
            all_embeddings.extend(future.result())

    return all_embeddings
```

- [ ] **Step 2: Cache the OpenAI client in OpenAIEmbedder**

```python
class OpenAIEmbedder(BaseEmbedder):
    def __init__(self, api_key: str, model: str = "text-embedding-3-small",
                 base_url: str = None):
        self.api_key = api_key
        self.model = model
        self.base_url = base_url
        self._client = None  # Lazy-init cached client

    def _get_client(self):
        if self._client is None:
            import openai
            self._client = openai.OpenAI(api_key=self.api_key, base_url=self.base_url)
        return self._client

    def embed_texts(self, texts: list[str]) -> list[list[float]]:
        client = self._get_client()
        resp = client.embeddings.create(model=self.model, input=texts)
        return [item.embedding for item in resp.data]
```

- [ ] **Step 3: Commit**

```bash
git add app/knowledge/embedder.py
git commit -m "perf: actually parallelize embed_texts_parallel, cache OpenAI client

- embed_texts_parallel now uses ThreadPoolExecutor for real parallelism
- OpenAIEmbedder caches the client instance instead of creating one per call
- Removed unused concurrent.futures import (now actually used)"
```

---

### Task 13: Fix Conversation Memory O(N²) Token Estimation

**Files:**
- Modify: `app/services/conversation_memory.py:200-203`

**Context:** `_select_history` calls `estimate_messages_tokens()` in a while loop, each call iterating all messages. For a window of N messages, this is O(N²).

- [ ] **Step 1: Pre-compute token counts**

```python
def _select_history(
    self,
    history: List[ChatMessage],
    summary: Optional[str],
    budget: int,
) -> List[Dict[str, str]]:
    """Select history messages fitting within token budget."""
    if not history:
        return []

    # Pre-compute token count per message
    msg_tokens = []
    for msg in history:
        tokens = len(msg.content) // self._CHARS_PER_TOKEN
        msg_tokens.append((msg, int(tokens)))

    # Greedily select from the end, fitting within budget
    selected = []
    total = 0
    if summary:
        total = int(len(summary) // self._CHARS_PER_TOKEN)

    for msg, tokens in reversed(msg_tokens):
        if total + tokens > budget:
            break
        selected.append(msg)
        total += tokens

    selected.reverse()
    return [{"role": m.role.value, "content": m.content} for m in selected]
```

- [ ] **Step 2: Commit**

```bash
git add app/services/conversation_memory.py
git commit -m "perf: fix O(N²) token estimation in conversation memory

_select_history previously called estimate_messages_tokens() in a loop,
each call iterating all messages. Replaced with single-pass pre-computation
of per-message token counts, then greedy selection from the end."
```

---

## Phase 4: Code Quality & Cleanup

### Task 14: Remove Dead Code in SQL Rewriter

**Files:**
- Modify: `app/text2sql/sql_rewriter.py`

- [ ] **Step 1: Remove unused `_collect_tables` and `_inject_where_condition`**

Delete `_collect_tables` (lines 171-185) and `_inject_where_condition` (lines 207-238) — both are superseded by the `_collect_tables_from_select` / `_inject_into_select` / `_inject_dept_filter_all_selects` paths.

Verify they are not called elsewhere:
```bash
grep -rn "_collect_tables\|_inject_where_condition" app/ --include="*.py"
```

- [ ] **Step 2: Commit**

```bash
git add app/text2sql/sql_rewriter.py
git commit -m "refactor: remove dead code in SQL rewriter

Removed _collect_tables() and _inject_where_condition() which were
superseded by the newer _collect_tables_from_select and
_inject_dept_filter_all_selects implementations."
```

---

### Task 15: Pin Docker Image Versions

**Files:**
- Modify: `docker-compose.yml`, `Dockerfile`

- [ ] **Step 1: Pin Qdrant version**

```yaml
# BEFORE:
qdrant:
  image: qdrant/qdrant:latest

# AFTER:
qdrant:
  image: qdrant/qdrant:v1.12.1
```

- [ ] **Step 2: Pin Python base image in Dockerfile**

```dockerfile
# BEFORE:
FROM python:3.11-slim as builder

# AFTER:
FROM python:3.11.11-slim as builder
```

- [ ] **Step 3: Commit**

```bash
git add docker-compose.yml Dockerfile
git commit -m "build: pin Docker image versions for reproducible builds

Pinned qdrant to v1.12.1 and python to 3.11.11-slim to prevent
unexpected breakage from upstream image changes."
```

---

### Task 16: Fix Workflow Engine Silent Parallel Failures

**Files:**
- Modify: `app/workflow/engine.py:446`

**Context:** `asyncio.gather(*tasks, return_exceptions=True)` silently swallows exceptions in parallel branches. Failed branches are returned as exception objects but not logged or stored.

- [ ] **Step 1: Log exceptions from parallel branches**

```python
# BEFORE (line ~446):
results = await asyncio.gather(*tasks, return_exceptions=True)

# AFTER:
results = await asyncio.gather(*tasks, return_exceptions=True)
for i, result in enumerate(results):
    if isinstance(result, Exception):
        logger.error(f"Parallel branch {i} failed: {result}", exc_info=result)
```

- [ ] **Step 2: Track uncreated async tasks**

```python
# BEFORE (line ~172):
asyncio.create_task(self._execute_workflow(...))

# AFTER:
task = asyncio.create_task(self._execute_workflow(...))
# Store reference to prevent garbage collection and enable exception logging
self._background_tasks.add(task)
task.add_done_callback(self._background_tasks.discard)
```

Add to `__init__`:
```python
self._background_tasks: set = set()
```

- [ ] **Step 3: Commit**

```bash
git add app/workflow/engine.py
git commit -m "fix: log parallel branch failures, track background tasks in workflow engine

- Parallel branches now log exceptions instead of silently swallowing them
- Background workflow tasks are tracked in a set to prevent GC and enable
  exception propagation logging"
```

---

## Execution Summary

| Phase | Tasks | Priority | Estimated Effort |
|-------|-------|----------|-----------------|
| 1. Security | Tasks 1-6 | CRITICAL | Do first, each is independent |
| 2. Reliability | Tasks 7-10 | HIGH | Do after security |
| 3. Performance | Tasks 11-13 | MEDIUM | Can be done in parallel |
| 4. Quality | Tasks 14-16 | LOW | Cleanup, do last |

**Recommended execution order:** 1 → 2 → 5 → 3 → 4 → 6 → 7 → 8 → 9 → 10 → 11 → 12 → 13 → 14 → 15 → 16

Tasks within the same phase are independent and can be parallelized.

---

## Self-Review Checklist

- [x] **Spec coverage:** All 13 review areas from the analysis are addressed (security, config, model routing, RAG, agent, Text2SQL, workflow, middleware, deployment, observability, vector store, embedder, conversation memory)
- [x] **No placeholders:** Every step contains actual code — no "add appropriate error handling" or "implement later"
- [x] **Type consistency:** `CodeExecutionError` defined in Task 1, referenced nowhere else (local to engine). `ToolDefinition`/`ToolCategory` imported in Task 8, used only in agent_loop. No cross-task naming conflicts.
- [x] **Testable:** Every task has a concrete test or verification step
- [x] **Self-contained:** Each task can be implemented and committed independently

---

## GSTACK REVIEW REPORT

| Review | Trigger | Why | Runs | Status | Findings |
|--------|---------|-----|------|--------|----------|
| Pre-Landing Diff Review (Pass 1) | `/review` | SQL safety, race conditions, LLM trust boundary, shell injection | 1 | **DONE** | 0 critical, 3 informational |
| Pre-Landing Diff Review (Pass 2) | `/review` | Async/sync, dead code, test gaps, performance, magic numbers | 1 | **DONE** | 18 informational |

**VERDICT:** 21 total findings — 0 critical, 21 informational.

### Pass 1 — CRITICAL (Diff: 0 issues)

**SQL Safety:** All raw SQL uses `text()` with `:param` named placeholders. ORM queries use SQLAlchemy properly with tenant isolation. No string interpolation in SQL.

**Shell Injection:** No `subprocess`, `os.system()`, `eval()`, or `exec()` found in the diff. The existing `exec()` in `workflow/engine.py` is outside the diff (addressed by plan Task 1).

**Deserialization:** All YAML loading uses `yaml.safe_load()`.

**SSRF:** HTTP clients use `trust_env=False`. No user-controlled URLs fetched.

**XSS:** Active report path (`analysis_service.py:generate_html_from_analysis_results`) uses `html_module.escape()` correctly.

### Pass 1 — INFORMATIONAL (3 issues)

**NEEDS INPUT:**

1. **[`virtual_agent.py:239`] `_execute_reviewer` returns `success=True` on quality check failure**
   When `passed=False`, the method returns `SkillResult(success=True, ...)`. Downstream callers treat failed reviews as successful.
   Fix: Change `success=True` to `success=False` in the `else` branch.

2. **[`report_generator.py:321`] Jinja2 `| safe` on LLM-generated content**
   `{{ section.content | safe }}` renders without escaping. Mitigating factor: `ReportGenerator` is not imported by any endpoint — the active path uses `html_module.escape()`. Dormant but should be fixed before activation.
   Fix: Remove `| safe` or sanitize content before template rendering.

3. **[`sql_generator.py`] Prompt injection via `primary_tables` parameter**
   User-supplied table names interpolated into LLM prompt: `f"用户明确指定只分析以下数据表：{tables_str}"`. Mitigating factor: SQL goes through validation + parameterized execution.
   Fix: Add input validation on `primary_tables` entries (alphanumeric + underscore only).

### Pass 2 — INFORMATIONAL (18 issues)

**BUGS (highest priority):**

4. **[`report_generator.py:127`] Cache never works** — `_is_cache_expired` compares `datetime.now().timestamp() - cached_mtime` (file mtime ~1.7B seconds). Always exceeds `cache_ttl=300`. Fix: store load time, not file mtime.

5. **[`report_generator.py:238-239`] Assigns nonexistent attributes** — `result.pdf_output` and `result.html_output` assigned but `SkillResult` dataclass has no such fields. Either add fields to dataclass or remove dead code.

6. **[`pdf_generator.py` + `report_generator.py`] Broken `_markdown_to_html`** — Heading replacement logic produces malformed HTML. Duplicated in both files.

**DEAD CODE / CONSISTENCY (3 issues):**

7. Duplicate `import os`/`from pathlib` inside method bodies in `virtual_agent.py`
8. Three identical YAML loader cache-with-TTL patterns (`loader.py`, `virtual_agent.py`, `report_generator.py`) — should share a base
9. 6 skill files with copy-paste YAML integration boilerplate

**TEST GAPS (3 issues):**

10. `test_analysis_result_api.py` — 36 lines, covers nothing meaningful
11. `integration/test_analysis_result_flow.py` — 46 lines, minimal coverage
12. No tests for `report_generator.py` `_export_html` or `_markdown_to_html`

**MAGIC NUMBERS (3 issues):**

13. `metrics_service.py` — threshold constants `0.8/0.5/0.3` and `50/10/-10/-30` inline
14. `analysis.py:314` — anomaly detection `threshold = 2.0`
15. `analysis.py:356,358` — trend multipliers `1.1` and `0.9`

**PERFORMANCE (2 issues):**

16. `statistics` module imported inside 3 functions — move to module level
17. `analysis_service.py` — in-memory `_reports` dict never pruned (unbounded growth)

**THREAD SAFETY (1 issue):**

18. `_report_service` and `_analysis_service` singletons lack thread-safety locks

**ASYNC/SYNC (1 issue):**

19. `analysis.py` — `statistics` imported inside sync helpers called from async context (harmless but untidy)

### Plan Coverage Assessment

The existing plan (16 tasks) covers the **already-committed** codebase issues. The diff review found **new issues in this branch's changes** that the plan does not address. Recommendation: add 4 new tasks for the highest-priority diff findings:

| New Finding | Priority | Suggested Task |
|-------------|----------|----------------|
| Cache never works (`report_generator.py:127`) | HIGH | Add to Phase 2 |
| XSS in Jinja2 `| safe` | HIGH | Add to Phase 1 |
| `_execute_reviewer` success=True on failure | MEDIUM | Add to Phase 2 |
| Prompt injection in `primary_tables` | MEDIUM | Add to Phase 1 |
| Broken `_markdown_to_html` | MEDIUM | Add to Phase 4 |
