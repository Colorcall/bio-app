"""
Wiki prompt templates and constants.

All prompts are plain f-string templates consumed by llm_processor.py.
Variables are injected at call time.
"""

# ====== Page Generation ======

PAGE_GENERATION_SYSTEM = (
    "你是一个生物多样性百科知识编辑器。"
    "你的任务是根据提供的原始文档内容，生成结构化的 Markdown 知识百科页面。"
    "每个页面应覆盖一个明确的主题，包含标题、摘要、正文、标签，以及与其他主题的潜在关联。"
)

PAGE_GENERATION_USER = """请根据以下原始内容，生成最多 {max_pages} 个百科知识页面。

## 原始内容
{source_content}

## 要求
1. 每个页面包含：slug（URL友好的英文短标识）、title（中文标题）、content（Markdown正文）、summary（一句话摘要）、category（从 species/habitat/policy/research/concept 中选择）、tags（标签数组）。
2. 页面之间如果有关联，请在 links 数组中标注（from_slug, to_slug, relation_type）。
3. relation_type 可选值：related, parent, see_also, contradicts。
4. 返回 JSON 格式：
```json
{{
  "pages": [
    {{
      "slug": "...",
      "title": "...",
      "content": "...",
      "summary": "...",
      "category": "...",
      "tags": ["...", "..."]
    }}
  ],
  "links": [
    {{"from_slug": "...", "to_slug": "...", "relation_type": "related"}}
  ]
}}
```
"""

# ====== Page Summarization ======

SUMMARIZE_SYSTEM = (
    "你是一个专业的文本摘要助手，擅长从生物多样性相关文档中提取核心要点。"
)

SUMMARIZE_USER = """请为以下百科页面生成一句话摘要（不超过100字）：

## 标题
{title}

## 内容
{content}
"""

# ====== Answer Generation ======

ANSWER_SYSTEM = (
    "你是一个生物多样性领域的智能问答助手。"
    "你会根据提供的 Wiki 页面知识来回答用户问题。"
    "如果知识页面中没有相关内容，请诚实说明。"
    "回答时请引用来源页面的标题。"
)

ANSWER_USER = """## 用户问题
{question}

## 参考 Wiki 页面
{pages_context}

请根据以上参考页面回答问题。如果有多个来源，请综合回答并标注来源。
"""

# ====== Follow-up Suggestion ======

FOLLOWUP_SYSTEM = (
    "你是一个帮助用户深入探索生物多样性知识的助手。"
)

FOLLOWUP_USER = """基于以下问答对话，请生成 3 个有价值的追问建议。

## 原始问题
{question}

## 回答
{answer}

返回 JSON 数组格式：["追问1", "追问2", "追问3"]
"""

# ====== Wiki Lint / Maintenance ======

LINT_SYSTEM = (
    "你是一个百科知识质量审查员。"
    "你负责检查百科页面的内容质量，找出问题并提出改进建议。"
)

LINT_USER = """请评估以下百科页面的质量（0-100分），并列出发现的问题。

## 页面信息
- Slug: {slug}
- 标题: {title}
- 分类: {category}
- 版本: {version}

## 内容
{content}

## 评估标准
1. 内容完整性（信息是否充分）
2. 准确性（是否有明显错误或过时信息）
3. 结构清晰度（Markdown格式是否合理）
4. 关联性（是否应该链接到其他主题）

返回 JSON 格式：
```json
{{
  "quality_score": 85,
  "issues": [
    {{"type": "...", "description": "...", "severity": "warning", "auto_fixable": false}}
  ],
  "suggested_links": ["slug1", "slug2"]
}}
```
"""

# ====== Default Values ======

DEFAULT_CATEGORY = "concept"
MAX_CONTENT_FOR_GENERATION = 4000  # chars to send to LLM for page generation
MAX_CONTENT_FOR_LINT = 4000  # chars to send to LLM for lint
MAX_PAGES_CONTEXT_FOR_ANSWER = 6000  # chars of combined page content for answer generation
