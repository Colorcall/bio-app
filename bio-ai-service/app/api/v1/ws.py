"""
WebSocket endpoint for real-time streaming.

Phase 4 Task 4.6 — WebSocket Support.

Provides bidirectional real-time communication for:
  - Job progress updates (document processing, etc.)
  - Agent loop step-by-step streaming
  - Long-running analysis progress

Protocol (JSON messages):
  Client → Server:
    {"type": "subscribe", "channel": "job:<job_id>"}
    {"type": "subscribe", "channel": "agent:<session_id>"}
    {"type": "unsubscribe", "channel": "job:<job_id>"}
    {"type": "ping"}

  Server → Client:
    {"type": "pong"}
    {"type": "subscribed", "channel": "..."}
    {"type": "progress", "channel": "...", "data": {...}}
    {"type": "complete", "channel": "...", "data": {...}}
    {"type": "error", "message": "..."}
"""

from __future__ import annotations

import asyncio
import json
import time
from typing import Any, Dict, Optional, Set

from fastapi import APIRouter, WebSocket, WebSocketDisconnect, Query

from app.core.logging import get_logger

logger = get_logger(__name__)

router = APIRouter()


class ConnectionManager:
    """Manages active WebSocket connections and channel subscriptions."""

    def __init__(self):
        self._connections: Dict[str, WebSocket] = {}  # conn_id → ws
        self._subscriptions: Dict[str, Set[str]] = {}  # channel → {conn_ids}
        self._conn_channels: Dict[str, Set[str]] = {}  # conn_id → {channels}

    async def connect(self, conn_id: str, websocket: WebSocket) -> None:
        await websocket.accept()
        self._connections[conn_id] = websocket
        self._conn_channels[conn_id] = set()
        logger.info(f"WS connected: {conn_id}")

    def disconnect(self, conn_id: str) -> None:
        self._connections.pop(conn_id, None)
        channels = self._conn_channels.pop(conn_id, set())
        for ch in channels:
            subs = self._subscriptions.get(ch)
            if subs:
                subs.discard(conn_id)
                if not subs:
                    del self._subscriptions[ch]
        logger.info(f"WS disconnected: {conn_id}")

    def subscribe(self, conn_id: str, channel: str) -> None:
        self._subscriptions.setdefault(channel, set()).add(conn_id)
        self._conn_channels.setdefault(conn_id, set()).add(channel)

    def unsubscribe(self, conn_id: str, channel: str) -> None:
        subs = self._subscriptions.get(channel)
        if subs:
            subs.discard(conn_id)
            if not subs:
                del self._subscriptions[channel]
        chans = self._conn_channels.get(conn_id)
        if chans:
            chans.discard(channel)

    async def broadcast(self, channel: str, message: Dict[str, Any]) -> None:
        """Send a message to all subscribers of a channel."""
        conn_ids = self._subscriptions.get(channel, set()).copy()
        dead = []
        for cid in conn_ids:
            ws = self._connections.get(cid)
            if ws:
                try:
                    await ws.send_json(message)
                except Exception:
                    dead.append(cid)
        for cid in dead:
            self.disconnect(cid)

    async def send_to(self, conn_id: str, message: Dict[str, Any]) -> None:
        ws = self._connections.get(conn_id)
        if ws:
            try:
                await ws.send_json(message)
            except Exception:
                self.disconnect(conn_id)

    @property
    def active_count(self) -> int:
        return len(self._connections)

    def get_channel_subscribers(self, channel: str) -> int:
        return len(self._subscriptions.get(channel, set()))


# Global connection manager
manager = ConnectionManager()


def get_ws_manager() -> ConnectionManager:
    """Return the global WebSocket connection manager."""
    return manager


@router.websocket("/ws/{session_id}")
async def websocket_endpoint(
    websocket: WebSocket,
    session_id: str,
    token: Optional[str] = Query(default=None),
):
    """
    WebSocket endpoint for real-time streaming.

    Connect: ws://host/ai-api/v1/ws/{session_id}?token=xxx
    """
    conn_id = f"{session_id}_{id(websocket)}"

    # Optional: validate token here for auth
    # For now, accept all connections (auth can be added later)

    await manager.connect(conn_id, websocket)

    try:
        # Send welcome message
        await manager.send_to(conn_id, {
            "type": "connected",
            "session_id": session_id,
            "message": "WebSocket connected",
        })

        # Message loop
        while True:
            try:
                raw = await asyncio.wait_for(websocket.receive_text(), timeout=60.0)
            except asyncio.TimeoutError:
                # Send keepalive ping
                await manager.send_to(conn_id, {"type": "ping"})
                continue

            try:
                msg = json.loads(raw)
            except json.JSONDecodeError:
                await manager.send_to(conn_id, {
                    "type": "error",
                    "message": "Invalid JSON",
                })
                continue

            msg_type = msg.get("type", "")

            if msg_type == "ping":
                await manager.send_to(conn_id, {"type": "pong"})

            elif msg_type == "pong":
                pass  # client responding to our ping

            elif msg_type == "subscribe":
                channel = msg.get("channel", "")
                if channel:
                    manager.subscribe(conn_id, channel)
                    await manager.send_to(conn_id, {
                        "type": "subscribed",
                        "channel": channel,
                    })
                else:
                    await manager.send_to(conn_id, {
                        "type": "error",
                        "message": "Missing 'channel' field",
                    })

            elif msg_type == "unsubscribe":
                channel = msg.get("channel", "")
                if channel:
                    manager.unsubscribe(conn_id, channel)
                    await manager.send_to(conn_id, {
                        "type": "unsubscribed",
                        "channel": channel,
                    })

            else:
                await manager.send_to(conn_id, {
                    "type": "error",
                    "message": f"Unknown message type: {msg_type}",
                })

    except WebSocketDisconnect:
        pass
    except Exception as e:
        logger.error(f"WS error for {conn_id}: {e}")
    finally:
        manager.disconnect(conn_id)


# ── Helper for broadcasting from other parts of the app ─────────

async def notify_job_progress(
    job_id: str,
    progress: int,
    status: str = "running",
    message: Optional[str] = None,
    result: Optional[Dict[str, Any]] = None,
) -> None:
    """Broadcast job progress to subscribers of ``job:<job_id>``."""
    channel = f"job:{job_id}"
    msg_type = "complete" if status in ("completed", "failed") else "progress"
    payload: Dict[str, Any] = {
        "type": msg_type,
        "channel": channel,
        "data": {
            "job_id": job_id,
            "progress": progress,
            "status": status,
        },
    }
    if message:
        payload["data"]["message"] = message
    if result:
        payload["data"]["result"] = result
    await manager.broadcast(channel, payload)


async def notify_agent_step(
    session_id: str,
    step_type: str,
    content: str,
    tool_name: Optional[str] = None,
    **extra: Any,
) -> None:
    """Broadcast agent loop step to subscribers of ``agent:<session_id>``."""
    channel = f"agent:{session_id}"
    payload: Dict[str, Any] = {
        "type": "progress",
        "channel": channel,
        "data": {
            "step_type": step_type,
            "content": content[:2000],
            "timestamp_ms": time.time() * 1000,
            **extra,
        },
    }
    if tool_name:
        payload["data"]["tool_name"] = tool_name
    await manager.broadcast(channel, payload)
