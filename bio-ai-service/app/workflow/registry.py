"""
Phase 6: Enhanced Tool Registry with Schema Declarations and Permissions

Provides a standardized tool registry with:
- Input/Output JSON Schema declarations
- Permission requirements (roles, scopes)
- Async execution support flag
- Tool versioning and metadata
- Audit logging integration
"""

from typing import Dict, Any, Optional, List, Callable, Set
from dataclasses import dataclass, field, asdict
from enum import Enum
from datetime import datetime
import json

from app.core.logging import get_logger

logger = get_logger(__name__)


class ToolPermission(str, Enum):
    """Tool permission levels"""
    PUBLIC = "public"           # Available to all authenticated users
    TENANT_ADMIN = "tenant_admin"   # Requires tenant admin role
    DATA_READ = "data_read"     # Requires data read permission
    DATA_WRITE = "data_write"   # Requires data write permission
    SYSTEM = "system"           # System-level tools only


class ToolCategory(str, Enum):
    """Tool categories"""
    KNOWLEDGE = "knowledge"     # Knowledge base operations
    DATA = "data"               # Data query/analysis
    LLM = "llm"                 # LLM operations
    REPORT = "report"           # Report generation
    NOTIFICATION = "notification"  # Notifications
    HTTP = "http"               # HTTP requests
    SYSTEM = "system"           # System utilities


@dataclass
class ParameterSchema:
    """JSON Schema for a tool parameter"""
    name: str
    type: str  # string, number, integer, boolean, object, array
    description: str
    required: bool = True
    default: Any = None
    enum: Optional[List[Any]] = None  # Allowed values
    min_value: Optional[float] = None
    max_value: Optional[float] = None
    pattern: Optional[str] = None  # Regex pattern for strings
    items_type: Optional[str] = None  # For array type
    properties: Optional[Dict[str, Any]] = None  # For object type

    def to_json_schema(self) -> Dict[str, Any]:
        """Convert to JSON Schema format"""
        schema: Dict[str, Any] = {
            "type": self.type,
            "description": self.description,
        }
        if self.default is not None:
            schema["default"] = self.default
        if self.enum:
            schema["enum"] = self.enum
        if self.min_value is not None:
            schema["minimum"] = self.min_value
        if self.max_value is not None:
            schema["maximum"] = self.max_value
        if self.pattern:
            schema["pattern"] = self.pattern
        if self.type == "array" and self.items_type:
            schema["items"] = {"type": self.items_type}
        if self.type == "object" and self.properties:
            schema["properties"] = self.properties
        return schema


@dataclass
class OutputSchema:
    """Schema for tool output"""
    type: str = "object"
    description: str = ""
    properties: Dict[str, Dict[str, Any]] = field(default_factory=dict)
    
    def to_json_schema(self) -> Dict[str, Any]:
        return {
            "type": self.type,
            "description": self.description,
            "properties": self.properties,
        }


@dataclass
class ToolMetadata:
    """Enhanced tool definition with full schema and permissions"""
    name: str
    description: str
    version: str = "1.0.0"
    
    # Schemas
    input_schema: List[ParameterSchema] = field(default_factory=list)
    output_schema: Optional[OutputSchema] = None
    
    # Permissions
    category: ToolCategory = ToolCategory.SYSTEM
    permissions: Set[ToolPermission] = field(default_factory=lambda: {ToolPermission.PUBLIC})
    required_scopes: Set[str] = field(default_factory=set)  # e.g., {"kb:read", "data:query"}
    
    # Execution
    is_async: bool = False  # Whether tool supports async execution
    timeout_seconds: int = 60
    max_retries: int = 0
    
    # Metadata
    author: str = "system"
    created_at: datetime = field(default_factory=datetime.now)
    deprecated: bool = False
    deprecation_message: Optional[str] = None
    
    def to_dict(self) -> Dict[str, Any]:
        """Convert to dictionary for API response"""
        return {
            "name": self.name,
            "description": self.description,
            "version": self.version,
            "category": self.category.value,
            "permissions": [p.value for p in self.permissions],
            "required_scopes": list(self.required_scopes),
            "is_async": self.is_async,
            "timeout_seconds": self.timeout_seconds,
            "deprecated": self.deprecated,
            "input_schema": self.get_input_json_schema(),
            "output_schema": self.output_schema.to_json_schema() if self.output_schema else None,
        }
    
    def get_input_json_schema(self) -> Dict[str, Any]:
        """Get full JSON Schema for input parameters"""
        properties = {}
        required = []
        
        for param in self.input_schema:
            properties[param.name] = param.to_json_schema()
            if param.required:
                required.append(param.name)
        
        return {
            "type": "object",
            "properties": properties,
            "required": required,
        }


class EnhancedToolRegistry:
    """
    Phase 6: Enhanced Tool Registry
    
    Features:
    - Full JSON Schema for inputs/outputs
    - Permission-based access control
    - Async execution tracking
    - Audit logging
    - Tool versioning
    """
    
    def __init__(self):
        self._tools: Dict[str, ToolMetadata] = {}
        self._tool_handlers: Dict[str, Callable] = {}
        self._register_builtin_tools()
    
    def _register_builtin_tools(self):
        """Register built-in tools with enhanced metadata"""
        # Knowledge Search Tool
        self.register_metadata(ToolMetadata(
            name="knowledge_search",
            description="Search knowledge base for relevant content using semantic similarity",
            version="1.0.0",
            category=ToolCategory.KNOWLEDGE,
            permissions={ToolPermission.PUBLIC, ToolPermission.DATA_READ},
            required_scopes={"kb:read"},
            is_async=False,
            timeout_seconds=30,
            input_schema=[
                ParameterSchema(
                    name="knowledge_base_id",
                    type="string",
                    description="Knowledge base ID to search",
                    required=True,
                ),
                ParameterSchema(
                    name="query",
                    type="string",
                    description="Search query text",
                    required=True,
                ),
                ParameterSchema(
                    name="top_k",
                    type="integer",
                    description="Number of results to return",
                    required=False,
                    default=5,
                    min_value=1,
                    max_value=20,
                ),
            ],
            output_schema=OutputSchema(
                type="object",
                description="Search results with relevance scores",
                properties={
                    "success": {"type": "boolean", "description": "Whether search succeeded"},
                    "results": {"type": "array", "description": "List of matching documents"},
                    "count": {"type": "integer", "description": "Number of results"},
                },
            ),
        ))
        
        # SQL Query Tool
        self.register_metadata(ToolMetadata(
            name="sql_query",
            description="Execute natural language query against database using Text-to-SQL",
            version="1.0.0",
            category=ToolCategory.DATA,
            permissions={ToolPermission.PUBLIC, ToolPermission.DATA_READ},
            required_scopes={"data:query"},
            is_async=True,  # Can be async for complex queries
            timeout_seconds=60,
            input_schema=[
                ParameterSchema(
                    name="datasource_id",
                    type="string",
                    description="Data source ID",
                    required=True,
                ),
                ParameterSchema(
                    name="question",
                    type="string",
                    description="Natural language query",
                    required=True,
                ),
                ParameterSchema(
                    name="interpret",
                    type="boolean",
                    description="Whether to include AI interpretation of results",
                    required=False,
                    default=True,
                ),
            ],
            output_schema=OutputSchema(
                type="object",
                description="Query results with optional interpretation",
                properties={
                    "success": {"type": "boolean"},
                    "sql": {"type": "string", "description": "Generated SQL query"},
                    "columns": {"type": "array", "description": "Column names"},
                    "rows": {"type": "array", "description": "Result rows"},
                    "row_count": {"type": "integer"},
                    "interpretation": {"type": "string", "description": "AI interpretation"},
                },
            ),
        ))
        
        # Data Analysis Tool
        self.register_metadata(ToolMetadata(
            name="analyze_data",
            description="Analyze data using AI to extract insights",
            version="1.0.0",
            category=ToolCategory.DATA,
            permissions={ToolPermission.PUBLIC, ToolPermission.DATA_READ},
            required_scopes={"data:analyze"},
            is_async=True,
            timeout_seconds=120,
            input_schema=[
                ParameterSchema(
                    name="data",
                    type="object",
                    description="Data to analyze (JSON object or array)",
                    required=True,
                ),
                ParameterSchema(
                    name="question",
                    type="string",
                    description="Analysis question or goal",
                    required=True,
                ),
                ParameterSchema(
                    name="analysis_type",
                    type="string",
                    description="Type of analysis",
                    required=False,
                    default="general",
                    enum=["general", "trend", "comparison", "statistical", "forecast"],
                ),
            ],
            output_schema=OutputSchema(
                type="object",
                properties={
                    "success": {"type": "boolean"},
                    "analysis": {"type": "string", "description": "Analysis result"},
                    "analysis_type": {"type": "string"},
                },
            ),
        ))
        
        # Report Generation Tool
        self.register_metadata(ToolMetadata(
            name="generate_report",
            description="Generate formatted report from content",
            version="1.0.0",
            category=ToolCategory.REPORT,
            permissions={ToolPermission.PUBLIC},
            is_async=True,
            timeout_seconds=180,
            input_schema=[
                ParameterSchema(
                    name="title",
                    type="string",
                    description="Report title",
                    required=True,
                ),
                ParameterSchema(
                    name="content",
                    type="object",
                    description="Report content sections",
                    required=True,
                ),
                ParameterSchema(
                    name="format",
                    type="string",
                    description="Output format",
                    required=False,
                    default="markdown",
                    enum=["markdown", "html", "pdf"],
                ),
            ],
            output_schema=OutputSchema(
                type="object",
                properties={
                    "success": {"type": "boolean"},
                    "report": {"type": "string", "description": "Generated report"},
                    "format": {"type": "string"},
                },
            ),
        ))
        
        # HTTP Request Tool
        self.register_metadata(ToolMetadata(
            name="http_request",
            description="Send HTTP request to external API",
            version="1.0.0",
            category=ToolCategory.HTTP,
            permissions={ToolPermission.TENANT_ADMIN},  # Restricted
            required_scopes={"http:external"},
            is_async=True,
            timeout_seconds=30,
            input_schema=[
                ParameterSchema(
                    name="url",
                    type="string",
                    description="Request URL (external only)",
                    required=True,
                ),
                ParameterSchema(
                    name="method",
                    type="string",
                    description="HTTP method",
                    required=False,
                    default="GET",
                    enum=["GET", "POST", "PUT", "DELETE"],
                ),
                ParameterSchema(
                    name="headers",
                    type="object",
                    description="Request headers",
                    required=False,
                ),
                ParameterSchema(
                    name="body",
                    type="object",
                    description="Request body (for POST/PUT)",
                    required=False,
                ),
                ParameterSchema(
                    name="timeout",
                    type="integer",
                    description="Request timeout in seconds",
                    required=False,
                    default=30,
                    min_value=1,
                    max_value=60,
                ),
            ],
            output_schema=OutputSchema(
                type="object",
                properties={
                    "success": {"type": "boolean"},
                    "status_code": {"type": "integer"},
                    "data": {"type": "object"},
                    "headers": {"type": "object"},
                },
            ),
        ))
        
        # Send Notification Tool
        self.register_metadata(ToolMetadata(
            name="send_notification",
            description="Send notification via configured channels",
            version="1.0.0",
            category=ToolCategory.NOTIFICATION,
            permissions={ToolPermission.PUBLIC},
            is_async=True,
            timeout_seconds=30,
            input_schema=[
                ParameterSchema(
                    name="channel",
                    type="string",
                    description="Notification channel",
                    required=True,
                    enum=["email", "webhook", "log"],
                ),
                ParameterSchema(
                    name="title",
                    type="string",
                    description="Notification title",
                    required=True,
                ),
                ParameterSchema(
                    name="message",
                    type="string",
                    description="Notification content",
                    required=True,
                ),
                ParameterSchema(
                    name="recipients",
                    type="array",
                    description="List of recipients",
                    required=False,
                    items_type="string",
                ),
            ],
            output_schema=OutputSchema(
                type="object",
                properties={
                    "success": {"type": "boolean"},
                    "channel": {"type": "string"},
                    "message": {"type": "string"},
                },
            ),
        ))
        
        logger.info(f"Registered {len(self._tools)} built-in tools")
    
    def register_metadata(self, metadata: ToolMetadata):
        """Register tool metadata"""
        self._tools[metadata.name] = metadata
        logger.debug(f"Registered tool metadata: {metadata.name} v{metadata.version}")
    
    def register_handler(self, name: str, handler: Callable):
        """Register tool execution handler"""
        self._tool_handlers[name] = handler
    
    def get_metadata(self, name: str) -> Optional[ToolMetadata]:
        """Get tool metadata by name"""
        return self._tools.get(name)
    
    def list_all(self) -> List[ToolMetadata]:
        """List all registered tools"""
        return list(self._tools.values())
    
    def list_by_category(self, category: ToolCategory) -> List[ToolMetadata]:
        """List tools by category"""
        return [t for t in self._tools.values() if t.category == category]
    
    def list_available(self, user_permissions: Set[str], user_scopes: Set[str]) -> List[ToolMetadata]:
        """List tools available to user based on permissions"""
        available = []
        for tool in self._tools.values():
            if tool.deprecated:
                continue
            # Check permissions
            has_permission = any(
                p.value in user_permissions or p == ToolPermission.PUBLIC
                for p in tool.permissions
            )
            # Check scopes
            has_scopes = tool.required_scopes.issubset(user_scopes) or not tool.required_scopes
            
            if has_permission and has_scopes:
                available.append(tool)
        
        return available
    
    def validate_input(self, name: str, params: Dict[str, Any]) -> tuple[bool, Optional[str]]:
        """Validate input parameters against schema"""
        metadata = self.get_metadata(name)
        if not metadata:
            return False, f"Tool not found: {name}"
        
        for param_schema in metadata.input_schema:
            value = params.get(param_schema.name)
            
            # Check required
            if param_schema.required and value is None:
                return False, f"Missing required parameter: {param_schema.name}"
            
            if value is None:
                continue
            
            # Type checking
            expected_type = param_schema.type
            if expected_type == "string" and not isinstance(value, str):
                return False, f"Parameter {param_schema.name} must be string"
            elif expected_type == "integer" and not isinstance(value, int):
                return False, f"Parameter {param_schema.name} must be integer"
            elif expected_type == "number" and not isinstance(value, (int, float)):
                return False, f"Parameter {param_schema.name} must be number"
            elif expected_type == "boolean" and not isinstance(value, bool):
                return False, f"Parameter {param_schema.name} must be boolean"
            elif expected_type == "object" and not isinstance(value, dict):
                return False, f"Parameter {param_schema.name} must be object"
            elif expected_type == "array" and not isinstance(value, list):
                return False, f"Parameter {param_schema.name} must be array"
            
            # Enum validation
            if param_schema.enum and value not in param_schema.enum:
                return False, f"Parameter {param_schema.name} must be one of {param_schema.enum}"
            
            # Range validation
            if param_schema.min_value is not None and isinstance(value, (int, float)):
                if value < param_schema.min_value:
                    return False, f"Parameter {param_schema.name} must be >= {param_schema.min_value}"
            if param_schema.max_value is not None and isinstance(value, (int, float)):
                if value > param_schema.max_value:
                    return False, f"Parameter {param_schema.name} must be <= {param_schema.max_value}"
        
        return True, None
    
    def get_openapi_spec(self) -> Dict[str, Any]:
        """Generate OpenAPI-style specification for all tools"""
        tools_spec = {}
        for name, metadata in self._tools.items():
            tools_spec[name] = metadata.to_dict()
        return {
            "version": "1.0.0",
            "tools": tools_spec,
        }


# Singleton instance
_enhanced_registry: Optional[EnhancedToolRegistry] = None


def get_enhanced_tool_registry() -> EnhancedToolRegistry:
    """Get enhanced tool registry singleton"""
    global _enhanced_registry
    if _enhanced_registry is None:
        _enhanced_registry = EnhancedToolRegistry()
    return _enhanced_registry
