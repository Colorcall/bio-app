# Bio Data Analysis & Report Generation Enhancement Plan
## Inspired by Microsoft Data Formulator - Practical & Actionable

### Overview
Based on Microsoft Data Formulator's practical approach to AI-powered data analysis and visualization, this plan outlines concrete, actionable improvements to our existing bio data analysis and report generation system, focusing on iterative refinement and natural language interaction.

---

## Core Data Formulator Concepts Applied

### 1. **Iterative Data Analysis (Data Threads)**
- **Concept**: Users can refine analyses through multiple iterations
- **Our Implementation**: Extend existing analysis results with versioning and refinement tracking
- **Benefit**: Users can improve analyses without starting from scratch

### 2. **Natural Language + UI Hybrid**
- **Concept**: Combine drag-and-drop UI with natural language input
- **Our Implementation**: Add NL descriptions to existing analysis types, not replace them
- **Benefit**: Lower barrier to entry while maintaining precision

### 3. **Concept Encoding**
- **Concept**: Make data transformation concepts explicit and reusable
- **Our Implementation**: Add user-defined concepts to analysis requests
- **Benefit**: Custom biodiversity metrics that can be reused across analyses

### 4. **Smart Recommendations**
- **Concept**: AI suggests next steps based on current context
- **Our Implementation**: Analysis suggestions based on data characteristics
- **Benefit**: Guide users to relevant analyses automatically

---

## Practical Enhancement Plan

### Phase 1: Iterative Analysis & Concept Encoding (4 weeks)

#### 1.1 Add Analysis Versioning (Data Threads)
**Current State**: Analysis results are stored once without versioning

**Implementation Steps**:
1. Add `parent_id` and `version` fields to analysis results
2. Create "Refine Analysis" button in frontend
3. Pre-populate new analysis with previous parameters
4. Track analysis evolution

**Code Changes**:
```python
# app/models/analysis.py - Add to AnalysisResult
class AnalysisResult(BaseModel):
    id: str
    type: AnalysisType
    question: str
    result: Dict[str, Any]
    # New fields for iterative analysis
    parent_id: Optional[str] = None  # Reference to previous version
    version: int = 1
    refinement_notes: Optional[str] = None  # What changed in this version
    analysis_thread_id: Optional[str] = None  # Group related analyses

# New model for analysis threads
class AnalysisThread(BaseModel):
    id: str
    title: str
    created_at: datetime
    updated_at: datetime
    analysis_ids: List[str]  # Ordered list of analyses in thread
```

**Frontend Changes**:
```typescript
// Add to analysis result card
<el-button @click="refineAnalysis(result)">
  <el-icon><Refresh /></el-icon> 优化分析
</el-button>

// Show analysis history
<el-timeline v-if="analysisHistory.length">
  <el-timeline-item v-for="version in analysisHistory" :key="version.id">
    {{ version.refinement_notes }}
  </el-timeline-item>
</el-timeline>
```

#### 1.2 Natural Language Enhancement
**Current State**: Static analysis prompts in `ANALYSIS_PROMPTS`

**Implementation Steps**:
1. Add optional `custom_context` field to analysis requests
2. Allow users to describe what they want in natural language
3. LLM combines standard prompt + user context

**Code Changes**:
```python
# app/models/analysis.py
class AnalysisRequest(BaseModel):
    type: AnalysisType
    question: str
    data: Dict[str, Any]
    # New: Natural language enhancement
    custom_context: Optional[str] = None  # "Focus on endangered species"
    output_style: Optional[str] = "detailed"  # "summary", "detailed", "technical"

# In analysis_service.py - Enhanced prompt generation
def generate_analysis_prompt(analysis_type: AnalysisType, request: AnalysisRequest) -> str:
    base_prompt = ANALYSIS_PROMPTS[analysis_type]

    if request.custom_context:
        base_prompt += f"\n\n用户特别关注点: {request.custom_context}\n请重点考虑以上方面。"

    if request.output_style == "summary":
        base_prompt += "\n请提供简洁的总结，控制在3-5个要点。"
    elif request.output_style == "technical":
        base_prompt += "\n请提供详细的技术分析，包括统计方法和数据来源。"

    return base_prompt
```

**Frontend Changes**:
```vue
<!-- Add to analysis configuration -->
<el-form-item label="分析侧重点">
  <el-input
    v-model="analysisForm.custom_context"
    type="textarea"
    placeholder="例如：重点关注濒危物种的分布情况"
    :rows="2"
  />
</el-form-item>

<el-form-item label="输出风格">
  <el-radio-group v-model="analysisForm.output_style">
    <el-radio-button label="summary">简洁总结</el-radio-button>
    <el-radio-button label="detailed">详细分析</el-radio-button>
    <el-radio-button label="technical">技术报告</el-radio-button>
  </el-radio-group>
</el-form-item>
```

#### 1.3 User-Defined Concepts
**Current State**: Fixed analysis types, no custom metrics

**Implementation Steps**:
1. Add concept definition interface
2. Allow users to define custom biodiversity metrics
3. Store and reuse concepts across analyses

**Code Changes**:
```python
# app/models/analysis.py
class BioConcept(BaseModel):
    id: str
    name: str  # e.g., "Shannon Diversity Index"
    description: str  # Natural language description
    formula: Optional[str] = None  # Optional mathematical formula
    prompt_template: str  # How to calculate/apply this concept
    created_by: str
    is_public: bool = False  # Share with other users?

# Usage in analysis
class AnalysisRequest(BaseModel):
    # ... existing fields ...
    custom_concepts: Optional[List[str]] = []  # IDs of concepts to apply
```

**Example Concepts**:
```python
# Pre-defined concepts users can use
CONCEPTS = {
    "shannon_diversity": BioConcept(
        name="Shannon多样性指数",
        description="衡量物种多样性，考虑物种丰富度和均匀度",
        prompt_template="计算Shannon多样性指数: H' = -Σ(pi × ln(pi))"
    ),
    "endemic_richness": BioConcept(
        name="特有种丰富度",
        description="统计某一区域内特有种的数量和分布",
        prompt_template="识别并统计该区域内的特有种（endemic species）"
    ),
    "habitat_fragmentation": BioConcept(
        name="栖息地破碎化指数",
        description="评估栖息地破碎化程度及其对物种的影响",
        prompt_template="分析栖息地破碎化程度，计算斑块数量和平均斑块面积"
    )
}
```

### Phase 2: Enhanced Report Generation (4 weeks)

#### 2.1 Improve Current Report Assembly
**Current State**: Basic report generation from analysis results in `generate.vue`

**Enhancements**:
- Better organization of analysis results in reports
- Intelligent section ordering based on analysis types
- Enhanced RAG content integration

**Implementation**:
```typescript
// Enhanced report configuration
interface ReportConfig {
  title: string
  format: string
  includeCharts: boolean
  analysisResultIds: string[]
  additionalNotes?: string
  ragChunks?: RagChunk[]
  // New features
  autoOrganize: boolean = true
  narrativeStyle: 'technical' | 'executive' | 'educational'
  includeRecommendations: boolean = false
}
```

#### 2.2 AI-Powered Report Enhancement
**Current State**: Basic HTML generation with static templates

**Enhancements**:
- Generate contextual narratives between analysis sections
- Add executive summaries and key insights
- Include data-driven recommendations

**Implementation**:
```python
# Enhanced report generation
def generate_enhanced_report(analysis_results, rag_chunks, style='technical'):
    # Generate executive summary
    summary = generate_executive_summary(analysis_results)

    # Create contextual narratives
    narratives = generate_section_narratives(analysis_results, rag_chunks)

    # Add recommendations if applicable
    recommendations = generate_recommendations(analysis_results)
```

#### 2.3 Improved Report Templates
**Current State**: Basic HTML/Markdown output

**Enhancements**:
- Multiple report templates (scientific, management, public)
- Better visualization integration
- Enhanced table and chart formatting

### Phase 3: Analysis Recommendations & Insights (3 weeks)

#### 3.1 Data-Driven Analysis Suggestions
**Current State**: Users manually select analysis types

**Enhancements**:
- AI suggests relevant analyses based on data characteristics
- Automatic detection of data patterns and relationships
- Analysis workflow recommendations

**Implementation**:
```python
def suggest_analyses(data_dict):
    """Suggest relevant analyses based on data characteristics"""
    suggestions = []

    # Check for geographic data
    if has_geographic_data(data_dict):
        suggestions.append({
            'type': 'species_distribution',
            'reason': 'Geographic coordinates detected',
            'confidence': 0.9
        })

    # Check for temporal data
    if has_temporal_data(data_dict):
        suggestions.append({
            'type': 'temporal_trends',
            'reason': 'Time series data detected',
            'confidence': 0.8
        })

    return suggestions
```

#### 3.2 Enhanced Analysis Results
**Current State**: Basic analysis output with insights

**Enhancements**:
- More detailed statistical analysis
- Automated significance testing
- Better visualization recommendations

### Phase 4: User Experience Improvements (2 weeks)

#### 4.1 Improved Analysis Interface
**Current State**: Basic analysis configuration

**Enhancements**:
- Better data upload and preview
- Drag-and-drop field mapping
- Real-time analysis preview

#### 4.2 Enhanced Report Builder
**Current State**: Basic report assembly interface

**Enhancements**:
- Drag-and-drop report section organization
- Live preview of report content
- Better template selection

---

## Detailed Implementation Roadmap

### Phase 1: Iterative Analysis (Weeks 1-4)

**Week 1: Backend - Analysis Versioning**
- [ ] Add `parent_id`, `version`, `refinement_notes` to `AnalysisResult` model
- [ ] Create `AnalysisThread` model for grouping related analyses
- [ ] Add database migration scripts
- [ ] Create API endpoints: `/analysis/{id}/refine`, `/analysis/threads`, `/analysis/{id}/history`

**Week 2: Frontend - Refine Analysis UI**
- [ ] Add "Refine Analysis" button to analysis result cards
- [ ] Create analysis history timeline component
- [ ] Implement pre-population of previous analysis parameters
- [ ] Add refinement notes input dialog

**Week 3: Backend - Natural Language Enhancement**
- [ ] Add `custom_context` and `output_style` fields to `AnalysisRequest`
- [ ] Implement `generate_analysis_prompt()` function with context injection
- [ ] Add output style-specific prompt modifications
- [ ] Test with different natural language inputs

**Week 4: Frontend - NL Input & Concepts**
- [ ] Add custom context textarea to analysis form
- [ ] Create output style selector (summary/detailed/technical)
- [ ] Implement concept selection dropdown
- [ ] Add concept definition modal (for power users)

**Deliverable**: Users can refine analyses with version history, add custom context in natural language, and apply biodiversity concepts

### Phase 2: Smart Reports (Weeks 5-8)

**Week 5: Backend - Report Enhancement**
- [ ] Add `auto_organize`, `narrative_style`, `include_recommendations` to report config
- [ ] Implement `generate_executive_summary()` function using LLM
- [ ] Create `generate_section_narratives()` for contextual transitions
- [ ] Add report template system (scientific/management/executive)

**Week 6: Backend - Analysis Suggestions**
- [ ] Implement `suggest_analyses()` based on data characteristics
- [ ] Add data inspection functions: `has_geographic_data()`, `has_temporal_data()`
- [ ] Create suggestion API endpoint
- [ ] Add confidence scoring for suggestions

**Week 7: Frontend - Enhanced Report Builder**
- [ ] Create report template selector component
- [ ] Add executive summary preview
- [ ] Implement narrative style selector
- [ ] Enhance RAG content display in reports

**Week 8: Frontend - Analysis Suggestions UI**
- [ ] Create "Recommended Analyses" panel on data upload
- [ ] Add confidence badges to suggestions
- [ ] Implement one-click analysis creation from suggestions
- [ ] Add "Why this suggestion?" explanation tooltips

**Deliverable**: Reports include AI-generated narratives and executive summaries, system suggests relevant analyses based on data

### Phase 3: Integration & Polish (Weeks 9-11)

**Week 9: Integration**
- [ ] Connect analysis suggestions to concept system
- [ ] Integrate refined analyses into report builder
- [ ] Add cross-references between analyses in reports
- [ ] Test end-to-end workflows

**Week 10: Testing & Optimization**
- [ ] Performance testing with large datasets
- [ ] User acceptance testing with biodiversity researchers
- [ ] Optimize LLM prompt engineering for better results
- [ ] Add caching for analysis suggestions

**Week 11: Documentation & Launch**
- [ ] Write user documentation for new features
- [ ] Create tutorial videos for iterative analysis workflow
- [ ] Add feature flags for gradual rollout
- [ ] Prepare release notes

**Deliverable**: Fully integrated system with documentation, tested and ready for production

---

## Quick Start Implementation (Week 1-2 MVP)

### Priority 1: Add "Refine Analysis" Feature
**Files to modify**:
- `bio-ai-service/app/models/analysis.py` - Add versioning fields
- `yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/analysis/results.vue` - Add refine button
- `bio-ai-service/app/api/v1/analysis.py` - Add refine endpoint

**Simplest implementation**:
```python
@router.post("/{analysis_id}/refine")
async def refine_analysis(
    analysis_id: str,
    refinement_request: RefinementRequest,
    current_user: User = Depends(get_current_user)
):
    # 1. Fetch original analysis
    original = await get_analysis(analysis_id)

    # 2. Create new analysis with same parameters + refinements
    new_analysis = await create_analysis(
        type=original.type,
        question=refinement_request.new_question or original.question,
        data=original.data,
        custom_context=refinement_request.additional_context,
        parent_id=analysis_id,  # Track relationship
        version=original.version + 1
    )

    return new_analysis
```

### Priority 2: Add Natural Language Context
**Files to modify**:
- `bio-ai-service/app/models/analysis.py` - Add `custom_context` field
- `yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/analysis/config.vue` - Add context input
- `bio-ai-service/app/services/analysis_service.py` - Modify prompt generation

**Implementation**:
```python
# In prompt generation
def create_prompt(analysis_type, custom_context=None):
    base = ANALYSIS_PROMPTS[analysis_type]
    if custom_context:
        base += f"\n\n特别注意: {custom_context}"
    return base
```

### Priority 3: Basic Analysis Suggestions
**Files to modify**:
- `bio-ai-service/app/services/analysis_service.py` - Add suggestion logic
- `yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/analysis/index.vue` - Add suggestions panel

**Implementation**:
```python
def suggest_analyses(data_sample):
    suggestions = []
    columns = [k.lower() for k in data_sample.keys()]

    if any(c in columns for c in ['lat', 'latitude', 'lng', 'longitude']):
        suggestions.append({
            'type': 'species_distribution',
            'reason': '发现地理坐标数据，适合进行物种分布分析',
            'confidence': 0.9
        })

    if any(c in columns for c in ['date', 'time', 'year']):
        suggestions.append({
            'type': 'temporal_trends',
            'reason': '发现时间数据，适合进行趋势分析',
            'confidence': 0.8
        })

    return suggestions
```

**Total MVP effort**: ~2 weeks for experienced developer

---

## Success Metrics (Practical & Measurable)

### Phase 1 Success (Week 4)
- **Analysis Refinement**: 70% of users use the "Refine Analysis" feature at least once
- **Natural Language Usage**: 50% of analyses include custom context
- **Feature Awareness**: 80% of users can explain the refinement feature

### Phase 2 Success (Week 8)
- **Report Enhancement**: 60% of reports use enhanced narrative features
- **Analysis Suggestions**: 40% of analyses started from AI suggestions
- **User Satisfaction**: Average rating 4.2+ out of 5 for new features

### Phase 3 Success (Week 11)
- **System Performance**: Analysis suggestions < 3 seconds response time
- **Feature Adoption**: 50% of active users regularly use iterative analysis
- **Production Readiness**: Zero critical bugs, stable uptime 99.5%+

### Long-term Impact (3 months post-launch)
- **Analysis Efficiency**: 25% reduction in time from data upload to insight
- **Report Quality**: 35% improvement in user satisfaction scores
- **Research Impact**: 3+ published reports using the enhanced system

---

## Risk Mitigation (Practical Approach)

### Technical Risks
1. **LLM Response Quality**
   - **Mitigation**: A/B test prompt templates, add fallback to basic analysis
   - **Monitor**: Track analysis quality scores from user feedback

2. **Database Migration Complexity**
   - **Mitigation**: Add versioning fields as nullable, migrate incrementally
   - **Backup**: Full database backup before migration

3. **Performance with Large Datasets**
   - **Mitigation**: Add caching layer for analysis suggestions
   - **Optimize**: Lazy loading for analysis history

### User Adoption Risks
1. **Feature Discovery**
   - **Mitigation**: Add feature tour on first use, highlight new capabilities
   - **Training**: 5-minute tutorial video for iterative analysis

2. **Resistance to Change**
   - **Mitigation**: Keep all existing functionality unchanged
   - **Gradual Rollout**: Feature flags allow enabling features incrementally

3. **Over-Reliance on AI**
   - **Mitigation**: Always show raw data alongside AI interpretations
   - **Education**: Clear explanation of AI limitations in UI

### Resource Constraints
1. **Development Time**
   - **Mitigation**: MVP approach - core features first (Week 1-2)
   - **Parallel Development**: Frontend and backend can be developed simultaneously

2. **LLM API Costs**
   - **Mitigation**: Cache common suggestions, batch similar requests
   - **Monitoring**: Set up cost alerts and usage limits

---

## Files to Modify (Checklist)

### Backend Files
- [ ] `bio-ai-service/app/models/analysis.py` - Add versioning and NL fields
- [ ] `bio-ai-service/app/api/v1/analysis.py` - Add refine endpoint
- [ ] `bio-ai-service/app/services/analysis_service.py` - Update prompt generation
- [ ] `bio-ai-service/app/repositories/analysis_repo.py` - Add thread queries
- [ ] Database migrations - Add new columns

### Frontend Files
- [ ] `yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/analysis/results.vue` - Add refine button
- [ ] `yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/analysis/config.vue` - Add NL context input
- [ ] `yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/analysis/index.vue` - Add suggestions panel
- [ ] `yudao-ui/yudao-ui-admin-vue3/src/views/bio-ai/report/generate.vue` - Enhance report builder
- [ ] `yudao-ui/yudao-ui-admin-vue3/src/api/bio-ai/analysis.ts` - Add new API calls

### Documentation
- [ ] Update API documentation
- [ ] Create user guide for iterative analysis
- [ ] Write release notes

---

## Conclusion

This practical enhancement plan applies core Data Formulator concepts (iterative refinement, natural language + UI hybrid, concept encoding, smart recommendations) to our existing bio data analysis system in a focused, achievable way.

### Key Principles Applied
1. **Iterative Refinement**: Users can improve analyses without starting from scratch
2. **NL + UI Hybrid**: Natural language complements existing UI, doesn't replace it
3. **Concept Encoding**: Make biodiversity metrics explicit and reusable
4. **Smart Guidance**: AI suggests relevant analyses based on data characteristics

### Implementation Strategy
- **MVP First**: Core features in 2 weeks (refine + context + suggestions)
- **Build on Existing**: All changes enhance current system, no rewrites
- **Measurable Impact**: Clear success metrics for each phase
- **Risk-Aware**: Practical mitigation strategies for common issues

### Expected Outcome
Biodiversity researchers will be able to:
- Refine analyses iteratively with version tracking
- Add natural language context to guide AI analysis
- Get intelligent suggestions based on their data
- Generate richer reports with AI-powered narratives

**Total Timeline**: 11 weeks for full implementation
**MVP Available**: 2 weeks for core features
**Production Ready**: Week 11 with full documentation and testing

This focused approach delivers immediate value while setting the foundation for future enhancements, ensuring successful adoption and measurable impact on biodiversity research workflows.

---

**Document Version**: 2.0
**Last Updated**: April 8, 2026
**Status**: Ready for implementation
