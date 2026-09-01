"""Repository for bio_ai_conversation and bio_ai_message operations."""

from typing import List, Optional, Dict, Any
from datetime import datetime

from app.models.db.conversation import BioAiConversation
from app.models.db.message import BioAiMessage
from app.repositories.base_repo import BaseRepository


class ConversationRepository(BaseRepository):
    """CRUD operations for conversations and messages with tenant isolation."""

    # ---- Conversations ----

    def create_conversation(
        self,
        conversation_id: str,
        tenant_id: int,
        user_id: int = None,
        title: str = "新对话",
        knowledge_base_id: str = None,
    ) -> Dict[str, Any]:
        session = self.get_session()
        try:
            obj = BioAiConversation(
                id=conversation_id,
                tenant_id=tenant_id,
                user_id=user_id,
                title=title,
                knowledge_base_id=knowledge_base_id,
                message_count=0,
                create_time=datetime.now(),
                update_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            return self._conv_to_dict(obj)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get_conversation(self, conversation_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiConversation)
                .filter(
                    BioAiConversation.id == conversation_id,
                    BioAiConversation.tenant_id == tenant_id,
                    BioAiConversation.deleted == 0,
                )
                .first()
            )
            return self._conv_to_dict(row) if row else None
        finally:
            session.close()

    def list_conversations(self, tenant_id: int, user_id: int = None) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            q = session.query(BioAiConversation).filter(
                BioAiConversation.tenant_id == tenant_id,
                BioAiConversation.deleted == 0,
            )
            if user_id:
                q = q.filter(BioAiConversation.user_id == user_id)
            rows = q.order_by(BioAiConversation.update_time.desc()).all()
            return [self._conv_to_dict(r) for r in rows]
        finally:
            session.close()

    def update_conversation(self, conversation_id: str, tenant_id: int, updates: Dict[str, Any]) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiConversation)
                .filter(
                    BioAiConversation.id == conversation_id,
                    BioAiConversation.tenant_id == tenant_id,
                    BioAiConversation.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            if "title" in updates:
                row.title = updates["title"]
            if "message_count" in updates:
                row.message_count = updates["message_count"]
            row.update_time = datetime.now()
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def delete_conversation(self, conversation_id: str, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiConversation)
                .filter(
                    BioAiConversation.id == conversation_id,
                    BioAiConversation.tenant_id == tenant_id,
                    BioAiConversation.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            row.deleted = 1
            row.update_time = datetime.now()
            # Soft-delete messages too
            session.query(BioAiMessage).filter(
                BioAiMessage.conversation_id == conversation_id,
                BioAiMessage.tenant_id == tenant_id,
            ).update({"deleted": 1})
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    # ---- Messages ----

    def add_message(
        self,
        conversation_id: str,
        tenant_id: int,
        role: str,
        content: str,
        metadata: Dict[str, Any] = None,
    ) -> int:
        session = self.get_session()
        try:
            msg = BioAiMessage(
                tenant_id=tenant_id,
                conversation_id=conversation_id,
                role=role,
                content=content,
                metadata_json=self._safe_json_dumps(metadata),
                create_time=datetime.now(),
            )
            session.add(msg)
            # Increment message count
            conv = (
                session.query(BioAiConversation)
                .filter(
                    BioAiConversation.id == conversation_id,
                    BioAiConversation.tenant_id == tenant_id,
                )
                .first()
            )
            if conv:
                conv.message_count = (conv.message_count or 0) + 1
                conv.update_time = datetime.now()
            session.commit()
            return msg.id
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get_messages(self, conversation_id: str, tenant_id: int) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            rows = (
                session.query(BioAiMessage)
                .filter(
                    BioAiMessage.conversation_id == conversation_id,
                    BioAiMessage.tenant_id == tenant_id,
                    BioAiMessage.deleted == 0,
                )
                .order_by(BioAiMessage.create_time.asc())
                .all()
            )
            return [self._msg_to_dict(r) for r in rows]
        finally:
            session.close()

    # ---- Serialization ----

    @staticmethod
    def _conv_to_dict(row: BioAiConversation) -> Dict[str, Any]:
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "user_id": row.user_id,
            "title": row.title,
            "knowledge_base_id": row.knowledge_base_id,
            "message_count": row.message_count,
            "created_at": row.create_time,
            "updated_at": row.update_time,
        }

    def _msg_to_dict(self, row: BioAiMessage) -> Dict[str, Any]:
        return {
            "id": row.id,
            "role": row.role,
            "content": row.content,
            "metadata": self._safe_json_loads(row.metadata_json),
            "created_at": row.create_time,
        }
