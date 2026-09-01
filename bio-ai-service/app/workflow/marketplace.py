"""
Workflow Template Marketplace — Phase 4 Task 4.4

Import / export workflow templates as portable JSON bundles.

Export format::

    {
        "format_version": "1.0",
        "exported_at": "2026-02-26T18:00:00Z",
        "template": {
            "name": "...",
            "description": "...",
            "category": "general",
            "nodes": [...],
            "edges": [...],
            "input_schema": {...},
            "output_schema": {...}
        }
    }

Tenant-specific data (tenant_id, created_by, execution stats) is
stripped on export and re-injected on import so that bundles are
portable across environments.
"""

from __future__ import annotations

import uuid
from datetime import datetime, timezone
from typing import Any, Dict, List, Optional

from pydantic import BaseModel, Field

from app.core.logging import get_logger
from app.workflow.models import (
    WorkflowDefinition,
    WorkflowNode,
    WorkflowEdge,
    WorkflowStatus,
)

logger = get_logger(__name__)

FORMAT_VERSION = "1.0"


# ── Pydantic models for the portable bundle ─────────────────────────

class TemplateBundle(BaseModel):
    """Portable JSON representation of a workflow template."""

    format_version: str = Field(FORMAT_VERSION, description="Bundle format version")
    exported_at: str = Field(
        default_factory=lambda: datetime.now(timezone.utc).isoformat(),
        description="ISO-8601 export timestamp",
    )
    template: TemplateBundlePayload


class TemplateBundlePayload(BaseModel):
    """Core template data inside a bundle (tenant-agnostic)."""

    name: str = Field(..., min_length=1, max_length=100)
    description: Optional[str] = Field(None, max_length=500)
    category: str = Field("general", max_length=64)
    nodes: List[WorkflowNode] = Field(default_factory=list)
    edges: List[WorkflowEdge] = Field(default_factory=list)
    input_schema: Dict[str, Any] = Field(default_factory=dict)
    output_schema: Dict[str, Any] = Field(default_factory=dict)


# Allow forward-ref resolution
TemplateBundle.model_rebuild()


# ── Export ───────────────────────────────────────────────────────────

def export_workflow(workflow: WorkflowDefinition) -> Dict[str, Any]:
    """
    Export a *WorkflowDefinition* to a portable JSON-serialisable dict.

    Strips tenant_id, execution stats, timestamps, and IDs so the
    bundle can be imported into any tenant.
    """
    payload = TemplateBundlePayload(
        name=workflow.name,
        description=workflow.description,
        category="general",
        nodes=workflow.nodes,
        edges=workflow.edges,
        input_schema=workflow.input_schema,
        output_schema=workflow.output_schema,
    )
    bundle = TemplateBundle(template=payload)
    return bundle.model_dump(mode="json")


# ── Import ───────────────────────────────────────────────────────────

def import_workflow(
    bundle_dict: Dict[str, Any],
    tenant_id: int,
    name_override: Optional[str] = None,
) -> WorkflowDefinition:
    """
    Create a new *WorkflowDefinition* from a portable bundle dict.

    Validates the bundle schema, assigns a fresh ID, sets the target
    *tenant_id*, and returns a DRAFT workflow ready to be saved.

    Raises ``ValueError`` on invalid bundle format.
    """
    # Validate
    fmt = bundle_dict.get("format_version")
    if fmt is None:
        raise ValueError("Missing 'format_version' — not a valid template bundle")

    tpl = bundle_dict.get("template")
    if not isinstance(tpl, dict):
        raise ValueError("Missing or invalid 'template' key in bundle")

    try:
        payload = TemplateBundlePayload(**tpl)
    except Exception as exc:
        raise ValueError(f"Invalid template payload: {exc}") from exc

    name = name_override or payload.name

    workflow = WorkflowDefinition(
        id=str(uuid.uuid4()),
        tenant_id=tenant_id,
        name=name,
        description=payload.description,
        nodes=payload.nodes,
        edges=payload.edges,
        input_schema=payload.input_schema,
        output_schema=payload.output_schema,
        status=WorkflowStatus.DRAFT,
        version=1,
    )
    logger.info(
        "Imported workflow template '%s' (%d nodes, %d edges) for tenant %d",
        name, len(workflow.nodes), len(workflow.edges), tenant_id,
    )
    return workflow


# ── Validation helper ────────────────────────────────────────────────

def validate_bundle(bundle_dict: Dict[str, Any]) -> List[str]:
    """
    Return a list of human-readable validation errors for a bundle dict.

    Returns an empty list when the bundle is valid.
    """
    errors: List[str] = []

    if "format_version" not in bundle_dict:
        errors.append("Missing 'format_version'")
    if "template" not in bundle_dict:
        errors.append("Missing 'template'")
        return errors

    tpl = bundle_dict["template"]
    if not isinstance(tpl, dict):
        errors.append("'template' must be an object")
        return errors

    if not tpl.get("name"):
        errors.append("'template.name' is required")

    nodes = tpl.get("nodes", [])
    if not isinstance(nodes, list):
        errors.append("'template.nodes' must be an array")
    else:
        node_ids = set()
        for i, n in enumerate(nodes):
            nid = n.get("id")
            if nid is None:
                errors.append(f"Node {i} missing 'id'")
            elif nid in node_ids:
                errors.append(f"Duplicate node id '{nid}'")
            else:
                node_ids.add(nid)

    edges = tpl.get("edges", [])
    if not isinstance(edges, list):
        errors.append("'template.edges' must be an array")

    return errors
