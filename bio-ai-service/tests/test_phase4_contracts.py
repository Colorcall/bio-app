import sys
from pathlib import Path
from unittest.mock import MagicMock

import pytest


def _reset_singletons():
    import app.knowledge.vector_store as vector_store
    import app.services.knowledge_service as knowledge_service
    import app.knowledge.splitter as splitter

    vector_store._vector_store = None
    knowledge_service._knowledge_service = None
    splitter.reset_splitter()


@pytest.fixture(autouse=True)
def _isolate(monkeypatch: pytest.MonkeyPatch):
    # Avoid redis/qdrant dependencies if imported transitively
    if 'redis' not in sys.modules:
        mock_redis_module = MagicMock()
        mock_redis_module.from_url.return_value = MagicMock()
        sys.modules['redis'] = mock_redis_module

    _reset_singletons()
    yield
    _reset_singletons()


class TestPhase4Contracts:
    def test_retriever_sources_include_citation_fields(self):
        from app.rag.retriever import RetrievedContext, RAGRetriever

        retriever = RAGRetriever()
        ctxs = [
            RetrievedContext(
                content='abc',
                source='doc.pdf',
                score=0.9,
                metadata={
                    'document_id': 'd1',
                    'chunk_index': 0,
                    'chunk_id': 'c1',
                    'start_char': 10,
                    'end_char': 20,
                },
            )
        ]

        sources = retriever.get_sources(ctxs)
        assert sources and sources[0]['chunk_id'] == 'c1'
        assert sources[0]['start_char'] == 10
        assert sources[0]['end_char'] == 20

    def test_vector_upsert_enforces_payload_fields(self, monkeypatch: pytest.MonkeyPatch):
        import types

        from app.knowledge.vector_store import QdrantVectorStore, VectorDocument

        # Fake qdrant_client.models.PointStruct
        qdrant_client = types.ModuleType('qdrant_client')
        qdrant_models = types.ModuleType('qdrant_client.models')

        created_points = []

        class PointStruct:
            def __init__(self, id, vector, payload):
                self.id = id
                self.vector = vector
                self.payload = payload
                created_points.append(self)

        qdrant_models.PointStruct = PointStruct
        qdrant_client.models = qdrant_models
        sys.modules['qdrant_client'] = qdrant_client
        sys.modules['qdrant_client.models'] = qdrant_models

        store = QdrantVectorStore()

        # Provide a stub client
        stub_client = MagicMock()
        stub_client.get_collections.return_value = MagicMock(collections=[])
        stub_client.create_collection.return_value = True
        stub_client.upsert.return_value = True
        store._client = stub_client

        docs = [
            VectorDocument(
                id='chunk-uuid-1',
                content='hello',
                embedding=[0.1, 0.2],
                metadata={'document_id': 'doc-1'},
            )
        ]

        inserted = store.upsert('kb-1', docs, tenant_id=123)
        assert inserted == 1
        assert created_points

        payload = created_points[0].payload
        assert payload['tenant_id'] == 123
        assert payload['kb_id'] == 'kb-1'
        assert payload['knowledge_base_id'] == 'kb-1'
        assert payload['doc_id'] == 'doc-1'
        assert payload['document_id'] == 'doc-1'
        assert payload['chunk_id'] == 'chunk-uuid-1'

    def test_upload_document_dedup_returns_existing(self, monkeypatch: pytest.MonkeyPatch, tmp_path: Path):
        from datetime import datetime
        from app.services.knowledge_service import KnowledgeService

        # Prepare an existing file on disk
        existing_bytes = b'same-content'
        existing_file = tmp_path / 'existing.txt'
        existing_file.write_bytes(existing_bytes)

        mock_db_list_documents = MagicMock(return_value=[
            {
                'id': 'doc-1',
                'filename': 'a.txt',
                'file_size': len(existing_bytes),
                'file_path': str(existing_file),
            }
        ])
        mock_db_get_document = MagicMock(return_value={
            'id': 'doc-1',
            'tenant_id': 1,
            'knowledge_base_id': 'kb-1',
            'filename': 'a.txt',
            'file_type': 'txt',
            'file_size': len(existing_bytes),
            'file_path': str(existing_file),
            'status': 'pending',
            'chunk_count': 0,
            'error_message': None,
            'created_at': datetime.now(),
            'processed_at': None,
        })

        monkeypatch.setattr('app.services.knowledge_service.db_list_documents', mock_db_list_documents)
        monkeypatch.setattr('app.services.knowledge_service.db_get_document', mock_db_get_document)
        monkeypatch.setattr('app.services.knowledge_service.db_create_document', MagicMock())
        monkeypatch.setattr(
            'app.services.knowledge_service.db_get_knowledge_base',
            MagicMock(return_value={'id': 'kb-1', 'name': 'kb', 'tenant_id': 1, 'description': None, 'created_at': None, 'updated_at': None}),
        )

        service = KnowledgeService()
        doc = service.upload_document(
            kb_id='kb-1',
            filename='a.txt',
            content=existing_bytes,
            tenant_id=1,
            user_id=1,
        )

        assert doc.id == 'doc-1'
        assert mock_db_get_document.called
