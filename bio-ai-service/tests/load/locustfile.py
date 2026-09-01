"""
Load Testing Script for Bio AI Service (Phase 3 — Task 3.8)

Usage:
    pip install locust
    locust -f tests/load/locustfile.py --host http://localhost:8000

Environment variables:
    BIO_AI_TOKEN   — Bearer token for authenticated endpoints
    BIO_AI_TENANT  — Tenant ID (default: 1)
"""

import os
import json
import random

from locust import HttpUser, task, between, tag


_TOKEN = os.environ.get("BIO_AI_TOKEN", "test-token")
_TENANT_ID = os.environ.get("BIO_AI_TENANT", "1")

_COMMON_HEADERS = {
    "Authorization": f"Bearer {_TOKEN}",
    "tenant-id": _TENANT_ID,
    "Content-Type": "application/json",
}

# Sample natural-language questions for Text2SQL load testing
_SAMPLE_QUESTIONS = [
    "查询今年新增的物种数量",
    "按月份统计调查记录数",
    "哪些区域的物种多样性指数最高？",
    "列出濒危物种清单",
    "各部门的数据录入量趋势",
    "查看最近30天的调查汇总",
    "统计每个保护区的动物种类数",
    "对比去年和今年的样本数量",
]


class BioAIUser(HttpUser):
    """Simulates a typical frontend user hitting the Bio AI service."""

    wait_time = between(1, 3)

    # ── Health / readiness ──────────────────────────────────────────

    @tag("health")
    @task(5)
    def health_check(self):
        self.client.get("/ai-api/v1/health", name="/health")

    @tag("health")
    @task(2)
    def readiness_check(self):
        self.client.get("/ai-api/v1/health/ready", name="/health/ready")

    # ── Metrics ─────────────────────────────────────────────────────

    @tag("metrics")
    @task(1)
    def metrics(self):
        self.client.get("/ai-api/v1/metrics", name="/metrics")

    # ── Token usage API ─────────────────────────────────────────────

    @tag("usage")
    @task(3)
    def usage_summary(self):
        self.client.get(
            "/ai-api/v1/usage/summary",
            headers=_COMMON_HEADERS,
            name="/usage/summary",
        )

    # ── Budget API ──────────────────────────────────────────────────

    @tag("budget")
    @task(2)
    def budget_list(self):
        self.client.get(
            "/ai-api/v1/budget/list",
            headers=_COMMON_HEADERS,
            name="/budget/list",
        )

    # ── Data Chat / Text2SQL ────────────────────────────────────────

    @tag("text2sql")
    @task(4)
    def data_chat_query(self):
        question = random.choice(_SAMPLE_QUESTIONS)
        payload = {
            "datasourceId": "1",
            "question": question,
            "showSql": True,
            "interpretResult": False,
        }
        with self.client.post(
            "/ai-api/v1/data-chat/query",
            headers=_COMMON_HEADERS,
            json=payload,
            name="/data-chat/query",
            catch_response=True,
        ) as resp:
            if resp.status_code == 200:
                body = resp.json()
                if body.get("code", -1) != 0:
                    resp.failure(f"Business error: {body.get('msg', 'unknown')}")
            else:
                resp.failure(f"HTTP {resp.status_code}")

    # ── Chat / RAG ──────────────────────────────────────────────────

    @tag("chat")
    @task(3)
    def chat_message(self):
        payload = {
            "message": "什么是生物多样性？",
            "knowledgeBaseId": None,
        }
        with self.client.post(
            "/ai-api/v1/chat/message",
            headers=_COMMON_HEADERS,
            json=payload,
            name="/chat/message",
            catch_response=True,
        ) as resp:
            if resp.status_code == 200:
                body = resp.json()
                if body.get("code", -1) != 0:
                    resp.failure(f"Business error: {body.get('msg', 'unknown')}")
            else:
                resp.failure(f"HTTP {resp.status_code}")

    # ── Audit logs ──────────────────────────────────────────────────

    @tag("audit")
    @task(1)
    def audit_logs(self):
        self.client.get(
            "/ai-api/v1/audit-logs?limit=20",
            headers=_COMMON_HEADERS,
            name="/audit-logs",
        )
