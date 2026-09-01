"""
OpenTelemetry Integration - Phase 4 Task 4.8

Provides optional OpenTelemetry instrumentation for FastAPI, httpx,
and SQLAlchemy. Bridges with the existing TraceContext for backward
compatibility.

Environment variables:
  OTEL_ENABLED        - "true" to activate (default: "false")
  OTEL_SERVICE_NAME   - service name (default: "bio-ai-service")
  OTEL_EXPORTER_OTLP_ENDPOINT - OTLP collector endpoint
  OTEL_EXPORTER_TYPE  - "otlp" or "console" (default: "otlp")
"""

from __future__ import annotations

import os
from typing import Optional

from app.core.logging import get_logger

logger = get_logger(__name__)

_tracer = None
_initialized = False


def _otel_enabled() -> bool:
    return os.getenv("OTEL_ENABLED", "false").lower() in ("true", "1", "yes")


def setup_telemetry(app=None) -> bool:
    """
    Initialize OpenTelemetry SDK and instrument libraries.

    Returns True if OTel was successfully set up, False otherwise.
    Safe to call multiple times (idempotent).
    """
    global _initialized, _tracer

    if _initialized:
        return _tracer is not None

    _initialized = True

    if not _otel_enabled():
        logger.info("OpenTelemetry disabled (set OTEL_ENABLED=true to activate)")
        return False

    try:
        from opentelemetry import trace
        from opentelemetry.sdk.trace import TracerProvider
        from opentelemetry.sdk.resources import Resource

        service_name = os.getenv("OTEL_SERVICE_NAME", "bio-ai-service")
        resource = Resource.create({"service.name": service_name})
        provider = TracerProvider(resource=resource)

        # Configure exporter
        exporter_type = os.getenv("OTEL_EXPORTER_TYPE", "otlp")
        if exporter_type == "console":
            from opentelemetry.sdk.trace.export import (
                SimpleSpanProcessor,
                ConsoleSpanExporter,
            )
            provider.add_span_processor(SimpleSpanProcessor(ConsoleSpanExporter()))
        else:
            endpoint = os.getenv("OTEL_EXPORTER_OTLP_ENDPOINT", "http://localhost:4317")
            try:
                from opentelemetry.exporter.otlp.proto.grpc.trace_exporter import (
                    OTLPSpanExporter,
                )
                from opentelemetry.sdk.trace.export import BatchSpanProcessor
                exporter = OTLPSpanExporter(endpoint=endpoint, insecure=True)
                provider.add_span_processor(BatchSpanProcessor(exporter))
            except ImportError:
                from opentelemetry.sdk.trace.export import (
                    SimpleSpanProcessor,
                    ConsoleSpanExporter,
                )
                logger.warning("OTLP exporter not installed, falling back to console")
                provider.add_span_processor(
                    SimpleSpanProcessor(ConsoleSpanExporter())
                )

        trace.set_tracer_provider(provider)
        _tracer = trace.get_tracer("bio-ai-service")

        # Auto-instrument FastAPI
        if app is not None:
            try:
                from opentelemetry.instrumentation.fastapi import FastAPIInstrumentor
                FastAPIInstrumentor.instrument_app(app)
                logger.info("OpenTelemetry: FastAPI instrumented")
            except ImportError:
                logger.warning("opentelemetry-instrumentation-fastapi not installed")

        # Auto-instrument httpx
        try:
            from opentelemetry.instrumentation.httpx import HTTPXClientInstrumentor
            HTTPXClientInstrumentor().instrument()
            logger.info("OpenTelemetry: httpx instrumented")
        except ImportError:
            pass

        # Auto-instrument SQLAlchemy
        try:
            from opentelemetry.instrumentation.sqlalchemy import SQLAlchemyInstrumentor
            SQLAlchemyInstrumentor().instrument()
            logger.info("OpenTelemetry: SQLAlchemy instrumented")
        except ImportError:
            pass

        logger.info(
            "OpenTelemetry initialized: service=%s exporter=%s",
            service_name, exporter_type,
        )
        return True

    except ImportError as exc:
        logger.warning("OpenTelemetry SDK not installed (%s), skipping", exc)
        return False
    except Exception as exc:
        logger.error("Failed to initialize OpenTelemetry: %s", exc)
        return False


def get_tracer():
    """
    Return the OTel tracer, or a no-op tracer if OTel is not available.
    """
    global _tracer
    if _tracer is not None:
        return _tracer

    try:
        from opentelemetry import trace
        return trace.get_tracer("bio-ai-service")
    except ImportError:
        return _NoOpTracer()


def get_current_span():
    """Return the current OTel span, or None."""
    try:
        from opentelemetry import trace
        span = trace.get_current_span()
        if span and span.is_recording():
            return span
        return None
    except ImportError:
        return None


def get_otel_trace_id() -> Optional[str]:
    """
    Return the current OTel trace ID as a hex string, or None.

    Bridges OTel trace_id to the existing TraceContext system.
    """
    try:
        from opentelemetry import trace
        span = trace.get_current_span()
        ctx = span.get_span_context()
        if ctx and ctx.trace_id:
            return format(ctx.trace_id, "032x")
        return None
    except (ImportError, Exception):
        return None


def shutdown_telemetry():
    """Flush and shut down the tracer provider."""
    global _initialized, _tracer
    try:
        from opentelemetry import trace
        provider = trace.get_tracer_provider()
        if hasattr(provider, "shutdown"):
            provider.shutdown()
    except (ImportError, Exception):
        pass
    _initialized = False
    _tracer = None


# ── No-op fallback ──────────────────────────────────────────────────

class _NoOpSpan:
    """Minimal span stub when OTel is not installed."""

    def set_attribute(self, key, value):
        pass

    def set_status(self, status):
        pass

    def add_event(self, name, attributes=None):
        pass

    def is_recording(self):
        return False

    def __enter__(self):
        return self

    def __exit__(self, *args):
        pass


class _NoOpTracer:
    """Minimal tracer stub when OTel is not installed."""

    def start_span(self, name, **kwargs):
        return _NoOpSpan()

    def start_as_current_span(self, name, **kwargs):
        return _NoOpSpan()
