"""Repository for bio_ai_wiki_usage_log (Phase 5 observability)."""

from datetime import datetime, timedelta
from typing import Dict, List, Optional

from sqlalchemy import func, and_

from app.core.logging import get_logger
from app.models.db.wiki_usage_log import BioAiWikiUsageLog
from app.repositories.base_repo import BaseRepository

logger = get_logger(__name__)


class WikiUsageRepository(BaseRepository):
    """CRUD + aggregations for wiki usage events."""

    def log(
        self,
        tenant_id: int,
        feature: str,
        query: str,
        page_ids: List[int] = None,
        top_score: Optional[float] = None,
        match_type: Optional[str] = None,
        user_id: Optional[int] = None,
    ) -> None:
        """Insert a single usage event. Best-effort — swallows errors to never break caller."""
        try:
            session = self.get_session()
            try:
                obj = BioAiWikiUsageLog(
                    tenant_id=tenant_id,
                    feature=(feature or "unknown")[:32],
                    query=(query or "")[:1024],
                    page_ids=",".join(str(i) for i in (page_ids or [])) or None,
                    page_count=len(page_ids or []),
                    top_score=top_score,
                    match_type=(match_type or None),
                    user_id=user_id,
                    create_time=datetime.now(),
                )
                session.add(obj)
                session.commit()
            except Exception:
                session.rollback()
                raise
            finally:
                session.close()
        except Exception as e:
            logger.warning(f"WikiUsageRepository.log failed (non-critical): {e}")

    def stats(
        self,
        tenant_id: int,
        days: int = 30,
    ) -> Dict:
        """Return aggregated stats for the tenant in the last N days."""
        session = self.get_session()
        try:
            since = datetime.now() - timedelta(days=days)
            base = session.query(BioAiWikiUsageLog).filter(
                BioAiWikiUsageLog.tenant_id == tenant_id,
                BioAiWikiUsageLog.create_time >= since,
            )

            total = base.count()
            hit_count = base.filter(BioAiWikiUsageLog.page_count > 0).count()

            # Per-feature breakdown: total and hits
            feat_rows = (
                session.query(
                    BioAiWikiUsageLog.feature,
                    func.count(BioAiWikiUsageLog.id),
                )
                .filter(
                    BioAiWikiUsageLog.tenant_id == tenant_id,
                    BioAiWikiUsageLog.create_time >= since,
                )
                .group_by(BioAiWikiUsageLog.feature)
                .all()
            )
            by_feature: Dict[str, Dict[str, int]] = {
                row[0]: {"total": int(row[1]), "hits": 0} for row in feat_rows
            }
            hit_rows = (
                session.query(
                    BioAiWikiUsageLog.feature,
                    func.count(BioAiWikiUsageLog.id),
                )
                .filter(
                    BioAiWikiUsageLog.tenant_id == tenant_id,
                    BioAiWikiUsageLog.create_time >= since,
                    BioAiWikiUsageLog.page_count > 0,
                )
                .group_by(BioAiWikiUsageLog.feature)
                .all()
            )
            for row in hit_rows:
                if row[0] in by_feature:
                    by_feature[row[0]]["hits"] = int(row[1])

            # Top pages (explode the comma-separated page_ids in Python)
            top_rows = (
                session.query(BioAiWikiUsageLog.page_ids)
                .filter(
                    BioAiWikiUsageLog.tenant_id == tenant_id,
                    BioAiWikiUsageLog.create_time >= since,
                    BioAiWikiUsageLog.page_ids.isnot(None),
                    BioAiWikiUsageLog.page_ids != "",
                )
                .all()
            )
            counts: Dict[int, int] = {}
            for (pids,) in top_rows:
                for pid in (pids or "").split(","):
                    pid = pid.strip()
                    if not pid:
                        continue
                    try:
                        counts[int(pid)] = counts.get(int(pid), 0) + 1
                    except ValueError:
                        pass
            top_pages = sorted(counts.items(), key=lambda x: -x[1])[:10]

            return {
                "days": days,
                "total": total,
                "hits": hit_count,
                "hit_rate": round(hit_count / total, 4) if total else 0.0,
                "miss_rate": round((total - hit_count) / total, 4) if total else 0.0,
                "by_feature": by_feature,
                "top_pages": [
                    {"page_id": pid, "used_count": cnt} for pid, cnt in top_pages
                ],
            }
        finally:
            session.close()


_wiki_usage_repo: Optional[WikiUsageRepository] = None


def get_wiki_usage_repo() -> WikiUsageRepository:
    global _wiki_usage_repo
    if _wiki_usage_repo is None:
        _wiki_usage_repo = WikiUsageRepository()
    return _wiki_usage_repo
