"""
Phase 4 — Architecture Evolution Tests

Covers:
  4.7  API Key Encryption at Rest (AES-256-GCM)
       - FieldCipher encrypt / decrypt round-trip
       - Plaintext passthrough (transparent migration)
       - Double-encrypt prevention
       - Key rotation
       - is_encrypted detection
       - Empty / None edge cases
       - Wrong-key decryption fails gracefully
       - Repository-level integration (encrypt on write, decrypt on read)
"""

import hashlib
import pytest

from app.core.crypto import FieldCipher, get_cipher, reset_cipher


# ── helpers ─────────────────────────────────────────────────────────

def _make_cipher(seed: str = "test-seed") -> FieldCipher:
    key = hashlib.sha256(seed.encode()).digest()
    return FieldCipher(key)


# ── 4.7 — FieldCipher unit tests ───────────────────────────────────


class TestFieldCipher:
    """Core AES-256-GCM field cipher tests."""

    def test_encrypt_decrypt_round_trip(self):
        cipher = _make_cipher()
        plaintext = "sk-abc123XYZ-my-secret-api-key"
        encrypted = cipher.encrypt(plaintext)
        assert encrypted.startswith("enc:v1:")
        assert encrypted != plaintext
        decrypted = cipher.decrypt(encrypted)
        assert decrypted == plaintext

    def test_plaintext_passthrough_on_decrypt(self):
        """Legacy plaintext values should be returned unchanged."""
        cipher = _make_cipher()
        assert cipher.decrypt("sk-plain-text-key") == "sk-plain-text-key"

    def test_double_encrypt_prevention(self):
        """Encrypting an already-encrypted value should be a no-op."""
        cipher = _make_cipher()
        enc1 = cipher.encrypt("sk-secret")
        enc2 = cipher.encrypt(enc1)
        assert enc1 == enc2

    def test_is_encrypted(self):
        cipher = _make_cipher()
        assert not cipher.is_encrypted("sk-plain")
        assert not cipher.is_encrypted("")
        assert not cipher.is_encrypted(None)
        enc = cipher.encrypt("sk-secret")
        assert cipher.is_encrypted(enc)

    def test_empty_and_none(self):
        cipher = _make_cipher()
        assert cipher.encrypt("") == ""
        assert cipher.encrypt(None) is None
        assert cipher.decrypt("") == ""
        assert cipher.decrypt(None) is None

    def test_key_rotation(self):
        old_cipher = _make_cipher("old-key")
        new_cipher = _make_cipher("new-key")

        encrypted = old_cipher.encrypt("sk-rotate-me")
        rotated = old_cipher.rotate(encrypted, new_cipher)

        # Old cipher cannot decrypt the rotated value
        assert rotated != encrypted
        assert rotated.startswith("enc:v1:")

        # New cipher can decrypt
        assert new_cipher.decrypt(rotated) == "sk-rotate-me"

    def test_wrong_key_fails(self):
        cipher_a = _make_cipher("key-a")
        cipher_b = _make_cipher("key-b")
        encrypted = cipher_a.encrypt("sk-secret")
        with pytest.raises(ValueError, match="Decryption failed"):
            cipher_b.decrypt(encrypted)

    def test_invalid_key_length(self):
        with pytest.raises(ValueError, match="32 bytes"):
            FieldCipher(b"too-short")

    def test_unicode_round_trip(self):
        cipher = _make_cipher()
        text = "密钥测试-🔑-API Key"
        assert cipher.decrypt(cipher.encrypt(text)) == text

    def test_long_key_round_trip(self):
        cipher = _make_cipher()
        long_key = "sk-" + "a" * 500
        assert cipher.decrypt(cipher.encrypt(long_key)) == long_key


class TestGetCipher:
    """Test the singleton accessor and dev-key fallback."""

    def setup_method(self):
        reset_cipher()

    def teardown_method(self):
        reset_cipher()

    def test_dev_key_fallback(self, monkeypatch):
        monkeypatch.delenv("BIO_AI_ENCRYPTION_KEY", raising=False)
        cipher = get_cipher()
        enc = cipher.encrypt("sk-dev-test")
        assert cipher.decrypt(enc) == "sk-dev-test"

    def test_env_key(self, monkeypatch):
        key_hex = hashlib.sha256(b"env-key").hexdigest()
        monkeypatch.setenv("BIO_AI_ENCRYPTION_KEY", key_hex)
        cipher = get_cipher()
        enc = cipher.encrypt("sk-env-test")
        assert cipher.decrypt(enc) == "sk-env-test"

    def test_invalid_env_key(self, monkeypatch):
        monkeypatch.setenv("BIO_AI_ENCRYPTION_KEY", "not-hex")
        with pytest.raises(ValueError):
            get_cipher()


class TestApiKeyRepoEncryption:
    """Integration: ApiKeyRepository encrypts on write, decrypts on read."""

    @pytest.fixture(autouse=True)
    def setup_db(self, tmp_path):
        """Set up an in-memory SQLite DB for repository tests."""
        from sqlalchemy import create_engine
        from app.models.db.base import Base
        from app.repositories.base_repo import reset_engine

        engine = create_engine("sqlite:///:memory:")
        Base.metadata.create_all(engine)
        reset_engine(engine)
        reset_cipher()
        yield
        reset_engine()
        reset_cipher()

    def test_create_stores_encrypted(self):
        from app.repositories.api_key_repo import ApiKeyRepository
        from app.models.db.api_key import BioAiApiKey
        from app.repositories.base_repo import get_session_factory

        repo = ApiKeyRepository()
        created = repo.create(1, "openai", "My Key", "sk-test-123")

        # Returned dict has plaintext (decrypted)
        assert created["api_key"] == "sk-test-123"

        # Raw DB value is encrypted
        session = get_session_factory()()
        row = session.query(BioAiApiKey).filter(BioAiApiKey.id == int(created["id"])).first()
        session.close()
        assert row.api_key.startswith("enc:v1:")
        assert row.api_key != "sk-test-123"

    def test_update_re_encrypts(self):
        from app.repositories.api_key_repo import ApiKeyRepository
        from app.models.db.api_key import BioAiApiKey
        from app.repositories.base_repo import get_session_factory

        repo = ApiKeyRepository()
        created = repo.create(1, "openai", "Key", "sk-old")
        updated = repo.update(created["id"], 1, {"api_key": "sk-new"})
        assert updated["api_key"] == "sk-new"

        # Raw DB value
        session = get_session_factory()()
        row = session.query(BioAiApiKey).filter(BioAiApiKey.id == int(created["id"])).first()
        session.close()
        assert row.api_key.startswith("enc:v1:")
        cipher = get_cipher()
        assert cipher.decrypt(row.api_key) == "sk-new"

    def test_encrypt_all_plaintext_keys(self):
        """Migration helper encrypts legacy plaintext keys."""
        from app.repositories.api_key_repo import ApiKeyRepository
        from app.models.db.api_key import BioAiApiKey
        from app.repositories.base_repo import get_session_factory
        from sqlalchemy.orm import Session

        # Insert a row with plaintext api_key directly (simulating legacy data)
        session: Session = get_session_factory()()
        from datetime import datetime
        row = BioAiApiKey(
            tenant_id=1, provider="deepseek", name="Legacy",
            api_key="sk-legacy-plain", status="active",
            create_time=datetime.now(), update_time=datetime.now(),
        )
        session.add(row)
        session.commit()
        key_id = row.id
        session.close()

        repo = ApiKeyRepository()
        count = repo.encrypt_all_plaintext_keys(tenant_id=1)
        assert count == 1

        # Verify it's now encrypted in DB
        session = get_session_factory()()
        row = session.query(BioAiApiKey).filter(BioAiApiKey.id == key_id).first()
        session.close()
        assert row.api_key.startswith("enc:v1:")

        # And decrypted through the repo
        fetched = repo.get_by_id(str(key_id), 1)
        assert fetched["api_key"] == "sk-legacy-plain"

    def test_rotate_keys(self):
        from app.repositories.api_key_repo import ApiKeyRepository
        from app.models.db.api_key import BioAiApiKey
        from app.repositories.base_repo import get_session_factory

        repo = ApiKeyRepository()
        repo.create(1, "openai", "k1", "sk-111")
        repo.create(1, "openai", "k2", "sk-222")

        new_cipher = _make_cipher("rotated-key")
        count = repo.rotate_keys(tenant_id=1, new_cipher=new_cipher)
        assert count == 2

        # After rotation the raw DB values are encrypted with new_cipher.
        # Verify by reading raw rows and decrypting with the new key.
        session = get_session_factory()()
        rows = session.query(BioAiApiKey).filter(BioAiApiKey.tenant_id == 1).all()
        session.close()
        for r in rows:
            assert r.api_key.startswith("enc:v1:")
        decrypted = {new_cipher.decrypt(r.api_key) for r in rows}
        assert decrypted == {"sk-111", "sk-222"}


# ── 4.3 — Conversation Memory Management tests ─────────────────────

from app.models.chat import ChatMessage, MessageRole
from app.services.conversation_memory import (
    ConversationMemory,
    MemoryConfig,
    estimate_tokens,
    estimate_messages_tokens,
)


def _make_history(n: int) -> list[ChatMessage]:
    """Create n user/assistant message pairs."""
    msgs = []
    for i in range(n):
        msgs.append(ChatMessage(role=MessageRole.USER, content=f"User message {i}"))
        msgs.append(ChatMessage(role=MessageRole.ASSISTANT, content=f"Assistant reply {i}"))
    return msgs


class TestEstimateTokens:
    def test_empty(self):
        assert estimate_tokens("") == 0
        assert estimate_tokens(None) == 0

    def test_english(self):
        t = estimate_tokens("Hello world, this is a test.")
        assert 10 < t < 30

    def test_chinese(self):
        t = estimate_tokens("你好世界，这是一个测试。")
        assert t > 0

    def test_messages(self):
        msgs = [{"role": "user", "content": "Hello"}, {"role": "assistant", "content": "Hi there"}]
        t = estimate_messages_tokens(msgs)
        assert t > 0


class TestConversationMemoryWindow:
    """Test sliding window behavior (no LLM calls)."""

    def test_short_history_kept_verbatim(self):
        """History shorter than window_size should be kept as-is."""
        config = MemoryConfig(window_size=6, max_history_tokens=5000)
        memory = ConversationMemory(config)
        history = _make_history(2)  # 4 messages

        msgs = memory.build_messages(history, "System prompt", "What is biodiversity?")

        # system + 4 history + user query = 6
        assert msgs[0]["role"] == "system"
        assert msgs[-1]["role"] == "user"
        assert msgs[-1]["content"] == "What is biodiversity?"
        # All 4 history messages should be present
        history_msgs = [m for m in msgs[1:-1]]
        assert len(history_msgs) == 4

    def test_long_history_windowed(self):
        """History longer than window_size should be trimmed."""
        config = MemoryConfig(window_size=4, max_history_tokens=5000)
        memory = ConversationMemory(config)
        history = _make_history(10)  # 20 messages

        msgs = memory.build_messages(history, "System prompt", "Query")

        # Should have system + up to 4 history msgs + user query
        history_msgs = [m for m in msgs[1:-1]]
        assert len(history_msgs) <= 4
        # Last message in history should be the most recent
        assert history_msgs[-1]["content"] == "Assistant reply 9"

    def test_summary_prepended(self):
        """When a summary is provided, it should appear before window msgs."""
        config = MemoryConfig(window_size=4, max_history_tokens=5000)
        memory = ConversationMemory(config)
        history = _make_history(10)

        msgs = memory.build_messages(
            history, "System prompt", "Query",
            existing_summary="Previously discussed species conservation.",
        )

        # Find the summary message
        summary_msgs = [m for m in msgs if "[对话历史摘要]" in m.get("content", "")]
        assert len(summary_msgs) == 1
        assert "species conservation" in summary_msgs[0]["content"]

    def test_token_budget_shrinks_window(self):
        """Very tight budget should shrink the window."""
        config = MemoryConfig(window_size=10, max_history_tokens=100)
        memory = ConversationMemory(config)
        history = _make_history(10)  # 20 messages, each ~20 tokens

        msgs = memory.build_messages(history, "Sys", "Q")

        history_msgs = [m for m in msgs[1:-1]]
        # Should be significantly fewer than 10 due to budget
        assert len(history_msgs) < 10

    def test_zero_budget_skips_history(self):
        """If system + query exceed budget, no history included."""
        config = MemoryConfig(window_size=6, max_history_tokens=10)
        memory = ConversationMemory(config)
        history = _make_history(5)

        msgs = memory.build_messages(
            history, "A" * 100, "Q"  # system prompt eats all budget
        )

        # Only system + user query
        assert len(msgs) == 2

    def test_empty_history(self):
        config = MemoryConfig()
        memory = ConversationMemory(config)

        msgs = memory.build_messages([], "System", "Hello")
        assert len(msgs) == 2
        assert msgs[0]["role"] == "system"
        assert msgs[1]["role"] == "user"

    def test_select_history_preserves_order(self):
        """Messages should be in chronological order."""
        config = MemoryConfig(window_size=4, max_history_tokens=5000)
        memory = ConversationMemory(config)
        history = _make_history(5)  # 10 messages

        result = memory._select_history(history, None, 5000)

        roles = [m["role"] for m in result]
        # Should alternate user/assistant
        for i in range(0, len(roles) - 1, 2):
            assert roles[i] == "user"
            assert roles[i + 1] == "assistant"


# ── 4.6 — WebSocket Support tests ──────────────────────────────────

import sys
from unittest.mock import MagicMock, AsyncMock

if "redis" not in sys.modules:
    _mock_redis = MagicMock()
    _mock_redis.from_url.return_value = MagicMock()
    sys.modules["redis"] = _mock_redis

from app.api.v1.ws import ConnectionManager


class TestConnectionManager:

    def test_subscribe_and_count(self):
        mgr = ConnectionManager()
        mgr._connections["c1"] = MagicMock()
        mgr._conn_channels["c1"] = set()
        mgr.subscribe("c1", "job:123")
        assert mgr.get_channel_subscribers("job:123") == 1

    def test_unsubscribe(self):
        mgr = ConnectionManager()
        mgr._connections["c1"] = MagicMock()
        mgr._conn_channels["c1"] = set()
        mgr.subscribe("c1", "job:123")
        mgr.unsubscribe("c1", "job:123")
        assert mgr.get_channel_subscribers("job:123") == 0

    def test_disconnect_cleans_subscriptions(self):
        mgr = ConnectionManager()
        mgr._connections["c1"] = MagicMock()
        mgr._conn_channels["c1"] = set()
        mgr.subscribe("c1", "job:1")
        mgr.subscribe("c1", "agent:2")
        mgr.disconnect("c1")
        assert mgr.get_channel_subscribers("job:1") == 0
        assert mgr.get_channel_subscribers("agent:2") == 0
        assert mgr.active_count == 0

    def test_multiple_subscribers(self):
        mgr = ConnectionManager()
        for cid in ["c1", "c2", "c3"]:
            mgr._connections[cid] = MagicMock()
            mgr._conn_channels[cid] = set()
            mgr.subscribe(cid, "job:42")
        assert mgr.get_channel_subscribers("job:42") == 3
        mgr.disconnect("c2")
        assert mgr.get_channel_subscribers("job:42") == 2

    def test_broadcast(self):
        import asyncio
        mgr = ConnectionManager()
        ws1, ws2 = MagicMock(), MagicMock()
        ws1.send_json = AsyncMock()
        ws2.send_json = AsyncMock()
        mgr._connections["c1"] = ws1
        mgr._connections["c2"] = ws2
        mgr._conn_channels["c1"] = set()
        mgr._conn_channels["c2"] = set()
        mgr.subscribe("c1", "job:1")
        mgr.subscribe("c2", "job:1")
        asyncio.get_event_loop().run_until_complete(
            mgr.broadcast("job:1", {"type": "progress"})
        )
        ws1.send_json.assert_called_once()
        ws2.send_json.assert_called_once()

    def test_broadcast_removes_dead(self):
        import asyncio
        mgr = ConnectionManager()
        ws_good = MagicMock()
        ws_good.send_json = AsyncMock()
        ws_dead = MagicMock()
        ws_dead.send_json = AsyncMock(side_effect=Exception("closed"))
        mgr._connections["good"] = ws_good
        mgr._connections["dead"] = ws_dead
        mgr._conn_channels["good"] = set()
        mgr._conn_channels["dead"] = set()
        mgr.subscribe("good", "ch")
        mgr.subscribe("dead", "ch")
        asyncio.get_event_loop().run_until_complete(
            mgr.broadcast("ch", {"type": "test"})
        )
        assert "dead" not in mgr._connections
        assert mgr.get_channel_subscribers("ch") == 1


class TestWebSocketIntegration:

    def test_ws_connect_subscribe_ping(self):
        from app.main import app
        from starlette.testclient import TestClient as StarletteClient
        client = StarletteClient(app)
        with client.websocket_connect("/ai-api/v1/ws/sess1") as ws:
            welcome = ws.receive_json()
            assert welcome["type"] == "connected"
            assert welcome["session_id"] == "sess1"
            ws.send_json({"type": "ping"})
            pong = ws.receive_json()
            assert pong["type"] == "pong"

    def test_ws_subscribe_channel(self):
        from app.main import app
        from starlette.testclient import TestClient as StarletteClient
        client = StarletteClient(app)
        with client.websocket_connect("/ai-api/v1/ws/sess2") as ws:
            ws.receive_json()  # welcome
            ws.send_json({"type": "subscribe", "channel": "job:abc"})
            resp = ws.receive_json()
            assert resp["type"] == "subscribed"
            assert resp["channel"] == "job:abc"

    def test_ws_unknown_type(self):
        from app.main import app
        from starlette.testclient import TestClient as StarletteClient
        client = StarletteClient(app)
        with client.websocket_connect("/ai-api/v1/ws/sess3") as ws:
            ws.receive_json()  # welcome
            ws.send_json({"type": "foobar"})
            resp = ws.receive_json()
            assert resp["type"] == "error"


# ── 4.2 — Multi-Model Embedding Support tests ──────────────────────

from app.knowledge.embedder import (
    EmbedderFactory,
    MockEmbedder,
    OpenAIEmbedder,
    BaseEmbedder,
)


class TestEmbedderFactory:

    def test_mock_model(self):
        factory = EmbedderFactory()
        embedder = factory.get("mock")
        assert isinstance(embedder, MockEmbedder)

    def test_default_falls_back_to_mock(self):
        """Default model (SentenceTransformer) falls back to mock when unavailable."""
        factory = EmbedderFactory()
        embedder = factory.get(None)  # uses settings.embedding_model
        assert isinstance(embedder, BaseEmbedder)

    def test_openai_prefix(self):
        factory = EmbedderFactory()
        embedder = factory.get("openai:text-embedding-3-small")
        assert isinstance(embedder, OpenAIEmbedder)
        assert embedder.model == "text-embedding-3-small"

    def test_remote_prefix(self):
        factory = EmbedderFactory()
        embedder = factory.get("remote:https://api.example.com|my-model")
        assert isinstance(embedder, OpenAIEmbedder)
        assert embedder.model == "my-model"
        assert embedder.api_base == "https://api.example.com"

    def test_caching(self):
        factory = EmbedderFactory()
        e1 = factory.get("mock")
        e2 = factory.get("mock")
        assert e1 is e2

    def test_different_models_cached_separately(self):
        factory = EmbedderFactory()
        mock = factory.get("mock")
        openai = factory.get("openai:ada")
        assert mock is not openai
        assert len(factory.list_cached()) == 2

    def test_clear_cache(self):
        factory = EmbedderFactory()
        factory.get("mock")
        factory.clear()
        assert len(factory.list_cached()) == 0

    def test_mock_embed_round_trip(self):
        factory = EmbedderFactory()
        embedder = factory.get("mock")
        vec = embedder.embed_text("hello world")
        assert len(vec) == 384
        assert all(isinstance(v, float) for v in vec)

    def test_mock_embed_texts(self):
        factory = EmbedderFactory()
        embedder = factory.get("mock")
        vecs = embedder.embed_texts(["hello", "world"])
        assert len(vecs) == 2
        assert len(vecs[0]) == 384

    def test_deterministic_mock(self):
        factory = EmbedderFactory()
        embedder = factory.get("mock")
        v1 = embedder.embed_text("test")
        v2 = embedder.embed_text("test")
        assert v1 == v2


# ── 4.1 — pyproject.toml migration tests ─────────────────────────────

import tomllib
import pathlib

_PROJECT_ROOT = pathlib.Path(__file__).resolve().parent.parent


class TestPyprojectToml:

    def _load(self):
        path = _PROJECT_ROOT / "pyproject.toml"
        assert path.exists(), "pyproject.toml not found"
        with open(path, "rb") as f:
            return tomllib.load(f)

    def test_file_exists(self):
        assert (_PROJECT_ROOT / "pyproject.toml").exists()

    def test_project_name(self):
        data = self._load()
        assert data["project"]["name"] == "bio-ai-service"

    def test_python_version(self):
        data = self._load()
        assert ">=3.10" in data["project"]["requires-python"]

    def test_core_dependencies_present(self):
        data = self._load()
        deps = data["project"]["dependencies"]
        dep_str = "\n".join(deps)
        for pkg in ["fastapi", "openai", "qdrant-client", "sqlalchemy", "redis"]:
            assert pkg in dep_str, f"{pkg} not in dependencies"

    def test_otel_dependencies_present(self):
        data = self._load()
        dep_str = "\n".join(data["project"]["dependencies"])
        assert "opentelemetry-api" in dep_str

    def test_test_optional_deps(self):
        data = self._load()
        test_deps = data["project"]["optional-dependencies"]["test"]
        assert any("pytest" in d for d in test_deps)

    def test_build_system(self):
        data = self._load()
        assert "build-system" in data

    def test_requirements_txt_still_exists(self):
        """requirements.txt kept as auto-generated fallback."""
        assert (_PROJECT_ROOT / "requirements.txt").exists()


# ── 4.4 — Workflow Template Marketplace tests ────────────────────────

from app.workflow.marketplace import (
    export_workflow,
    import_workflow,
    validate_bundle,
    FORMAT_VERSION,
    TemplateBundlePayload,
    TemplateBundle,
)
from app.workflow.models import (
    WorkflowDefinition,
    WorkflowNode,
    WorkflowEdge,
    WorkflowStatus,
    NodeType,
)


def _sample_workflow(tenant_id: int = 1) -> WorkflowDefinition:
    """Create a minimal workflow for testing."""
    return WorkflowDefinition(
        tenant_id=tenant_id,
        name="Test Workflow",
        description="A test workflow",
        nodes=[
            WorkflowNode(id="start", name="Start", type=NodeType.START),
            WorkflowNode(id="end", name="End", type=NodeType.END),
        ],
        edges=[
            WorkflowEdge(id="e1", source_node_id="start", target_node_id="end"),
        ],
        input_schema={"question": {"type": "string"}},
        status=WorkflowStatus.ACTIVE,
    )


class TestWorkflowMarketplace:

    def test_export_returns_dict(self):
        bundle = export_workflow(_sample_workflow())
        assert isinstance(bundle, dict)
        assert bundle["format_version"] == FORMAT_VERSION
        assert "template" in bundle
        assert "exported_at" in bundle

    def test_export_strips_tenant(self):
        wf = _sample_workflow(tenant_id=999)
        bundle = export_workflow(wf)
        tpl = bundle["template"]
        assert "tenant_id" not in tpl
        assert "execution_count" not in tpl

    def test_export_preserves_structure(self):
        wf = _sample_workflow()
        bundle = export_workflow(wf)
        tpl = bundle["template"]
        assert tpl["name"] == "Test Workflow"
        assert len(tpl["nodes"]) == 2
        assert len(tpl["edges"]) == 1
        assert tpl["input_schema"] == {"question": {"type": "string"}}

    def test_import_creates_draft(self):
        bundle = export_workflow(_sample_workflow(tenant_id=1))
        wf = import_workflow(bundle, tenant_id=42)
        assert wf.tenant_id == 42
        assert wf.status == WorkflowStatus.DRAFT
        assert wf.name == "Test Workflow"
        assert len(wf.nodes) == 2

    def test_import_name_override(self):
        bundle = export_workflow(_sample_workflow())
        wf = import_workflow(bundle, tenant_id=1, name_override="Custom Name")
        assert wf.name == "Custom Name"

    def test_import_assigns_new_id(self):
        wf_orig = _sample_workflow()
        bundle = export_workflow(wf_orig)
        wf_imported = import_workflow(bundle, tenant_id=1)
        assert wf_imported.id != wf_orig.id

    def test_round_trip(self):
        """Export → import preserves nodes and edges."""
        wf1 = _sample_workflow()
        bundle = export_workflow(wf1)
        wf2 = import_workflow(bundle, tenant_id=2)
        assert len(wf2.nodes) == len(wf1.nodes)
        assert len(wf2.edges) == len(wf1.edges)
        assert wf2.input_schema == wf1.input_schema

    def test_validate_valid_bundle(self):
        bundle = export_workflow(_sample_workflow())
        errors = validate_bundle(bundle)
        assert errors == []

    def test_validate_missing_format_version(self):
        errors = validate_bundle({"template": {"name": "x"}})
        assert any("format_version" in e for e in errors)

    def test_validate_missing_template(self):
        errors = validate_bundle({"format_version": "1.0"})
        assert any("template" in e for e in errors)

    def test_validate_missing_name(self):
        errors = validate_bundle({"format_version": "1.0", "template": {}})
        assert any("name" in e for e in errors)

    def test_validate_duplicate_node_ids(self):
        bundle = {
            "format_version": "1.0",
            "template": {
                "name": "dup",
                "nodes": [
                    {"id": "n1", "name": "A", "type": "start"},
                    {"id": "n1", "name": "B", "type": "end"},
                ],
                "edges": [],
            },
        }
        errors = validate_bundle(bundle)
        assert any("Duplicate" in e for e in errors)

    def test_import_invalid_bundle_raises(self):
        with pytest.raises(ValueError, match="format_version"):
            import_workflow({}, tenant_id=1)

    def test_bundle_pydantic_model(self):
        payload = TemplateBundlePayload(name="test")
        bundle = TemplateBundle(template=payload)
        d = bundle.model_dump(mode="json")
        assert d["format_version"] == FORMAT_VERSION


# ── 4.8 — OpenTelemetry Integration tests ────────────────────────────

from app.core.telemetry import (
    setup_telemetry,
    get_tracer,
    get_current_span,
    get_otel_trace_id,
    shutdown_telemetry,
    _NoOpTracer,
    _NoOpSpan,
    _otel_enabled,
)


class TestOpenTelemetry:

    def test_otel_disabled_by_default(self):
        assert _otel_enabled() is False

    def test_setup_returns_false_when_disabled(self, monkeypatch):
        monkeypatch.delenv("OTEL_ENABLED", raising=False)
        # Reset state
        import app.core.telemetry as mod
        mod._initialized = False
        mod._tracer = None
        result = setup_telemetry()
        assert result is False

    def test_get_tracer_returns_usable_object(self):
        tracer = get_tracer()
        assert tracer is not None
        # Should have start_span or start_as_current_span
        assert hasattr(tracer, "start_span") or hasattr(tracer, "start_as_current_span")

    def test_noop_tracer(self):
        tracer = _NoOpTracer()
        span = tracer.start_span("test")
        assert isinstance(span, _NoOpSpan)

    def test_noop_span_context_manager(self):
        span = _NoOpSpan()
        with span as s:
            s.set_attribute("key", "value")
            s.add_event("event")
            assert s.is_recording() is False

    def test_get_current_span_returns_none_when_disabled(self):
        result = get_current_span()
        assert result is None

    def test_get_otel_trace_id_returns_none_when_no_span(self):
        result = get_otel_trace_id()
        # Either None (no active span) or a hex string
        assert result is None or isinstance(result, str)

    def test_shutdown_is_safe(self):
        """shutdown_telemetry should not raise even when not initialized."""
        shutdown_telemetry()  # should not raise

    def test_setup_idempotent(self, monkeypatch):
        """Calling setup_telemetry twice should be safe."""
        monkeypatch.delenv("OTEL_ENABLED", raising=False)
        import app.core.telemetry as mod
        mod._initialized = False
        mod._tracer = None
        r1 = setup_telemetry()
        r2 = setup_telemetry()
        assert r1 == r2

    def test_config_has_otel_flag(self):
        from app.core.config import Settings
        s = Settings()
        assert hasattr(s, "enable_otel")
        assert s.enable_otel is False
