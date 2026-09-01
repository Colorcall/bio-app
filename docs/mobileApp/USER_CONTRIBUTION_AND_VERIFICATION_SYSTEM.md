# User Contribution and Verification System

## 📋 Overview

This document outlines the design for a crowdsourced species data contribution system that allows users to update photos and distribution information, with a multi-level accuracy verification workflow.

---

## 🎯 System Goals

1. **Enable Crowdsourcing**: Allow users to contribute photos and distribution data
2. **Maintain Data Quality**: Implement verification workflow to ensure accuracy
3. **Encourage Participation**: Gamify contributions with reputation system
4. **Protect Data Integrity**: Prevent spam and incorrect data from polluting the database

---

## 🏗️ Architecture Overview

```
┌─────────────────────────────────────────────────────────────┐
│                    Mobile App User Flow                      │
├─────────────────────────────────────────────────────────────┤
│                                                               │
│  User Action:                                                │
│  1. Take Photo → 2. AI Identify → 3. Confirm/Correct        │
│  4. Add to Species → 5. Submit for Review                   │
│                                                               │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│              Contribution Management System                  │
├─────────────────────────────────────────────────────────────┤
│                                                               │
│  ┌──────────────┐    ┌──────────────┐    ┌──────────────┐ │
│  │   Pending    │───▶│  In Review   │───▶│   Approved   │ │
│  │ Contributions│    │              │    │              │ │
│  └──────────────┘    └──────────────┘    └──────────────┘ │
│         │                    │                    │         │
│         │                    │                    ▼         │
│         │                    │          ┌──────────────┐   │
│         │                    └─────────▶│   Rejected   │   │
│         │                               └──────────────┘   │
│         │                                                   │
│         ▼                                                   │
│  ┌──────────────────────────────────────────────────────┐ │
│  │         Automated Quality Checks                      │ │
│  │  - GPS validation                                     │ │
│  │  - Duplicate detection                                │ │
│  │  - AI confidence check                                │ │
│  │  - User reputation score                              │ │
│  └──────────────────────────────────────────────────────┘ │
│                                                               │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                  Expert Review System                        │
├─────────────────────────────────────────────────────────────┤
│                                                               │
│  ┌──────────────┐    ┌──────────────┐    ┌──────────────┐ │
│  │   Expert     │    │   Community  │    │   Auto       │ │
│  │   Review     │    │   Review     │    │   Approve    │ │
│  │  (High Risk) │    │  (Medium)    │    │  (Low Risk)  │ │
│  └──────────────┘    └──────────────┘    └──────────────┘ │
│                                                               │
└─────────────────────────────────────────────────────────────┘
```

---

## 📊 Database Schema

### 1. User Contributions Table

```sql
CREATE TABLE bio_user_contributions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    
    -- Basic Info
    contribution_type VARCHAR(50) NOT NULL COMMENT 'photo, distribution, correction',
    species_id BIGINT NOT NULL COMMENT '物种ID',
    species_type VARCHAR(20) NOT NULL COMMENT 'plant, animal, fungi',
    
    -- Contribution Data
    photo_url VARCHAR(500) COMMENT '照片URL',
    photo_urls JSON COMMENT '多张照片URLs',
    latitude DECIMAL(10, 8) COMMENT '纬度',
    longitude DECIMAL(11, 8) COMMENT '经度',
    altitude DECIMAL(8, 2) COMMENT '海拔',
    location_name VARCHAR(200) COMMENT '地点名称',
    observation_date DATETIME COMMENT '观测日期',
    
    -- AI Identification
    ai_species_id BIGINT COMMENT 'AI识别的物种ID',
    ai_confidence DECIMAL(5, 4) COMMENT 'AI置信度',
    user_corrected TINYINT(1) DEFAULT 0 COMMENT '用户是否修正了AI结果',
    
    -- Metadata
    habitat_description TEXT COMMENT '生境描述',
    behavior_notes TEXT COMMENT '行为备注',
    phenology VARCHAR(100) COMMENT '物候期 (flowering, fruiting, etc.)',
    quantity INT COMMENT '数量',
    
    -- Review Status
    status VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'pending, in_review, approved, rejected, auto_approved',
    review_priority INT DEFAULT 50 COMMENT '审核优先级 (0-100)',
    auto_check_score DECIMAL(5, 2) COMMENT '自动检查得分',
    
    -- Review Info
    reviewer_id BIGINT COMMENT '审核人ID',
    review_time DATETIME COMMENT '审核时间',
    review_notes TEXT COMMENT '审核备注',
    rejection_reason VARCHAR(500) COMMENT '拒绝原因',
    
    -- User Info
    contributor_id BIGINT NOT NULL COMMENT '贡献者ID',
    contributor_reputation INT DEFAULT 0 COMMENT '贡献者信誉分',
    is_expert TINYINT(1) DEFAULT 0 COMMENT '是否专家',
    
    -- Duplicate Detection
    duplicate_check_hash VARCHAR(64) COMMENT '重复检测哈希',
    is_duplicate TINYINT(1) DEFAULT 0 COMMENT '是否重复',
    original_contribution_id BIGINT COMMENT '原始贡献ID',
    
    -- Tenant
    tenant_id BIGINT NOT NULL COMMENT '租户ID',
    
    -- Audit Fields
    creator VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updater VARCHAR(64) DEFAULT '' COMMENT '更新者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',
    
    INDEX idx_species (species_id),
    INDEX idx_contributor (contributor_id),
    INDEX idx_status (status),
    INDEX idx_tenant (tenant_id),
    INDEX idx_create_time (create_time),
    INDEX idx_location (latitude, longitude)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户贡献表';
```

### 2. Contribution Reviews Table

```sql
CREATE TABLE bio_contribution_reviews (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    
    contribution_id BIGINT NOT NULL COMMENT '贡献ID',
    reviewer_id BIGINT NOT NULL COMMENT '审核人ID',
    reviewer_type VARCHAR(20) NOT NULL COMMENT 'expert, community, auto',
    
    review_result VARCHAR(20) NOT NULL COMMENT 'approved, rejected, needs_info',
    confidence_score DECIMAL(5, 2) COMMENT '审核置信度',
    
    review_notes TEXT COMMENT '审核意见',
    suggested_species_id BIGINT COMMENT '建议的物种ID',
    
    review_time DATETIME NOT NULL COMMENT '审核时间',
    review_duration_seconds INT COMMENT '审核耗时(秒)',
    
    tenant_id BIGINT NOT NULL COMMENT '租户ID',
    
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_contribution (contribution_id),
    INDEX idx_reviewer (reviewer_id),
    FOREIGN KEY (contribution_id) REFERENCES bio_user_contributions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='贡献审核记录表';
```

### 3. User Reputation Table

```sql
CREATE TABLE bio_user_reputation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    
    user_id BIGINT NOT NULL UNIQUE COMMENT '用户ID',
    
    -- Reputation Scores
    total_score INT DEFAULT 0 COMMENT '总信誉分',
    contribution_count INT DEFAULT 0 COMMENT '贡献总数',
    approved_count INT DEFAULT 0 COMMENT '通过数量',
    rejected_count INT DEFAULT 0 COMMENT '拒绝数量',
    
    -- Accuracy Metrics
    accuracy_rate DECIMAL(5, 2) DEFAULT 0 COMMENT '准确率',
    expert_agreement_rate DECIMAL(5, 2) DEFAULT 0 COMMENT '与专家一致率',
    
    -- Badges and Levels
    user_level VARCHAR(20) DEFAULT 'beginner' COMMENT 'beginner, intermediate, advanced, expert',
    badges JSON COMMENT '徽章列表',
    
    -- Specialization
    best_species_group VARCHAR(50) COMMENT '最擅长的物种类别',
    best_region VARCHAR(100) COMMENT '最熟悉的地区',
    
    -- Trust Level
    is_trusted TINYINT(1) DEFAULT 0 COMMENT '是否可信用户',
    is_expert TINYINT(1) DEFAULT 0 COMMENT '是否专家',
    can_review TINYINT(1) DEFAULT 0 COMMENT '是否可以审核',
    auto_approve_threshold DECIMAL(5, 2) DEFAULT 0.95 COMMENT '自动通过阈值',
    
    tenant_id BIGINT NOT NULL COMMENT '租户ID',
    
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_user (user_id),
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户信誉表';
```

### 4. Species Distribution Updates Table

```sql
CREATE TABLE bio_species_distribution_updates (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    
    species_id BIGINT NOT NULL COMMENT '物种ID',
    contribution_id BIGINT NOT NULL COMMENT '贡献ID',
    
    -- Location Data
    latitude DECIMAL(10, 8) NOT NULL COMMENT '纬度',
    longitude DECIMAL(11, 8) NOT NULL COMMENT '经度',
    altitude DECIMAL(8, 2) COMMENT '海拔',
    location_accuracy DECIMAL(8, 2) COMMENT 'GPS精度(米)',
    
    -- Geographic Info
    country VARCHAR(100) COMMENT '国家',
    province VARCHAR(100) COMMENT '省份',
    city VARCHAR(100) COMMENT '城市',
    county VARCHAR(100) COMMENT '县区',
    location_name VARCHAR(200) COMMENT '地点名称',
    
    -- Distribution Type
    distribution_type VARCHAR(50) COMMENT 'new_location, range_extension, common_area',
    is_new_record TINYINT(1) DEFAULT 0 COMMENT '是否新记录',
    
    -- Verification
    verified TINYINT(1) DEFAULT 0 COMMENT '是否已验证',
    verification_method VARCHAR(50) COMMENT '验证方法',
    
    -- Applied to Database
    applied TINYINT(1) DEFAULT 0 COMMENT '是否已应用到物种数据库',
    applied_time DATETIME COMMENT '应用时间',
    
    tenant_id BIGINT NOT NULL COMMENT '租户ID',
    
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_species (species_id),
    INDEX idx_contribution (contribution_id),
    INDEX idx_location (latitude, longitude),
    FOREIGN KEY (contribution_id) REFERENCES bio_user_contributions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物种分布更新表';
```

---

## 🔄 Contribution Workflow

### Integration Points

**Option 1: Integrate with Photo Identification (Recommended)** ✅

**Rationale**:
- Natural workflow: User takes photo → AI identifies → User can add to species database
- GPS data already captured during photo taking
- AI confidence score available for quality assessment
- Seamless user experience

**User Flow**:
```
1. User takes photo in Field Survey or Photo Identification module
2. AI identifies species (e.g., "Pinus tabuliformis" 92% confidence)
3. User reviews result:
   - If correct: Tap "Add to Species Database"
   - If incorrect: Correct species → Tap "Add to Species Database"
4. System shows contribution form:
   - Photo (already attached)
   - Location (auto-filled from GPS)
   - Date (auto-filled)
   - Additional notes (optional)
5. User submits → Goes to verification queue
```

**Option 2: Add to Species List Detail Page**

**Rationale**:
- Users browsing species can contribute photos
- Good for adding photos to existing species records
- Less common use case

**User Flow**:
```
1. User browses species list
2. Opens species detail page
3. Taps "Contribute Photo" button
4. Takes photo or selects from gallery
5. Adds location and notes
6. Submits for review
```

**Recommended Approach: Hybrid** 🎯

Implement both integration points:
- **Primary**: Photo Identification → Add to Species (80% of contributions)
- **Secondary**: Species Detail → Contribute Photo (20% of contributions)

---

## ✅ Automated Quality Checks

### 1. GPS Validation

```python
def validate_gps_location(latitude, longitude, species_id):
    """
    Validate GPS coordinates against known species distribution
    """
    checks = {
        'in_valid_range': -90 <= latitude <= 90 and -180 <= longitude <= 180,
        'in_known_range': check_species_range(species_id, latitude, longitude),
        'in_country': check_country_boundaries(latitude, longitude),
        'reasonable_distance': check_distance_from_previous_records(species_id, latitude, longitude)
    }
    
    score = sum(checks.values()) / len(checks) * 100
    
    return {
        'valid': score >= 75,
        'score': score,
        'checks': checks,
        'risk_level': 'low' if score >= 90 else 'medium' if score >= 75 else 'high'
    }
```

### 2. Duplicate Detection

```python
import hashlib
from datetime import timedelta

def detect_duplicate_contribution(photo_url, latitude, longitude, species_id, timestamp):
    """
    Detect duplicate contributions using perceptual hashing and location
    """
    # Create hash from photo + location + species + time window
    hash_input = f"{photo_url}_{latitude:.4f}_{longitude:.4f}_{species_id}"
    contribution_hash = hashlib.sha256(hash_input.encode()).hexdigest()
    
    # Check for duplicates within 24 hours and 100m radius
    duplicates = db.query("""
        SELECT id, contributor_id, create_time
        FROM bio_user_contributions
        WHERE duplicate_check_hash = %s
        OR (
            species_id = %s
            AND ABS(latitude - %s) < 0.001
            AND ABS(longitude - %s) < 0.001
            AND create_time BETWEEN %s AND %s
        )
    """, (contribution_hash, species_id, latitude, longitude, 
          timestamp - timedelta(hours=24), timestamp + timedelta(hours=24)))
    
    return {
        'is_duplicate': len(duplicates) > 0,
        'hash': contribution_hash,
        'similar_contributions': duplicates
    }
```

### 3. AI Confidence Check

```python
def evaluate_ai_confidence(ai_confidence, user_corrected, user_reputation):
    """
    Evaluate contribution quality based on AI confidence and user behavior
    """
    base_score = ai_confidence * 100
    
    # Penalty if user corrected AI (might indicate low confidence)
    if user_corrected:
        base_score *= 0.8
    
    # Boost based on user reputation
    reputation_multiplier = 1 + (user_reputation / 1000)
    final_score = min(base_score * reputation_multiplier, 100)
    
    return {
        'score': final_score,
        'risk_level': 'low' if final_score >= 85 else 'medium' if final_score >= 70 else 'high',
        'auto_approve': final_score >= 95 and user_reputation >= 500
    }
```

### 4. User Reputation Check

```python
def calculate_review_priority(contribution):
    """
    Calculate review priority (0-100, higher = more urgent)
    """
    priority = 50  # Base priority
    
    # High priority for new species records
    if contribution.is_new_record:
        priority += 30
    
    # Lower priority for trusted users
    if contribution.contributor_reputation >= 500:
        priority -= 20
    
    # Higher priority for low AI confidence
    if contribution.ai_confidence < 0.7:
        priority += 20
    
    # Higher priority for user corrections
    if contribution.user_corrected:
        priority += 15
    
    # Lower priority for high-reputation users
    if contribution.contributor_reputation >= 1000:
        priority -= 30
    
    return max(0, min(100, priority))
```

---

## 👥 Review System

### Three-Tier Review Process

#### Tier 1: Auto-Approval (Low Risk)

**Criteria**:
- AI confidence ≥ 95%
- User reputation ≥ 500
- GPS within known range
- No duplicate detected
- User has 90%+ approval rate

**Action**: Automatically approve and apply to database

```python
def auto_approve_contribution(contribution):
    """
    Automatically approve low-risk contributions
    """
    checks = {
        'ai_confidence': contribution.ai_confidence >= 0.95,
        'user_reputation': contribution.contributor_reputation >= 500,
        'gps_valid': validate_gps_location(contribution.latitude, contribution.longitude, contribution.species_id)['valid'],
        'not_duplicate': not detect_duplicate_contribution(...)['is_duplicate'],
        'user_accuracy': get_user_accuracy(contribution.contributor_id) >= 0.90
    }
    
    if all(checks.values()):
        contribution.status = 'auto_approved'
        contribution.review_time = datetime.now()
        apply_to_species_database(contribution)
        award_reputation_points(contribution.contributor_id, 10)
        return True
    
    return False
```

#### Tier 2: Community Review (Medium Risk)

**Criteria**:
- AI confidence 70-95%
- User reputation 100-500
- GPS validation passed
- No major red flags

**Action**: Route to community reviewers (users with reputation ≥ 1000)

**Review Interface**:
```
┌─────────────────────────────────────────────────────────┐
│           Community Review Queue                         │
├─────────────────────────────────────────────────────────┤
│                                                           │
│  Contribution #12345                                     │
│  Species: Pinus tabuliformis (Chinese Pine)             │
│  AI Confidence: 87%                                      │
│  Contributor: User123 (Reputation: 250)                 │
│                                                           │
│  [Photo Display]                                         │
│                                                           │
│  Location: 39.9042° N, 116.4074° E                      │
│  Date: 2026-02-03                                        │
│  Notes: Found in Beijing Botanical Garden               │
│                                                           │
│  ┌─────────────────────────────────────────────────┐   │
│  │ Review Decision:                                 │   │
│  │ ○ Approve - Species identification is correct   │   │
│  │ ○ Reject - Incorrect species                    │   │
│  │ ○ Suggest Different Species: [Dropdown]         │   │
│  │ ○ Request More Information                       │   │
│  │                                                   │   │
│  │ Notes: [Text Area]                               │   │
│  │                                                   │   │
│  │ [Submit Review]                                  │   │
│  └─────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────┘
```

**Consensus Mechanism**:
- Require 3 community reviews
- Approve if 2/3 agree
- Route to expert if reviewers disagree

#### Tier 3: Expert Review (High Risk)

**Criteria**:
- AI confidence < 70%
- New species record
- User reputation < 100
- Community reviewers disagree
- Rare or endangered species

**Action**: Route to designated experts (biologists, taxonomists)

**Expert Review Features**:
- Access to full resolution images
- Comparison with reference specimens
- Distribution map overlay
- Literature references
- Ability to request additional photos/information

---

## 🎮 Gamification & Reputation System

### Reputation Points

| Action | Points | Notes |
|--------|--------|-------|
| **Contribution Approved** | +10 | Base reward |
| **First Contribution** | +20 | Welcome bonus |
| **New Species Record** | +50 | Significant discovery |
| **100 Contributions** | +100 | Milestone bonus |
| **Expert Agreement** | +15 | High quality contribution |
| **Contribution Rejected** | -5 | Quality penalty |
| **Duplicate Submission** | -10 | Spam penalty |
| **Community Review** | +5 | Per review completed |
| **Expert Review** | +20 | Per expert review completed |

### User Levels

| Level | Reputation | Benefits |
|-------|------------|----------|
| **Beginner** | 0-99 | All contributions require review |
| **Intermediate** | 100-499 | Community review for most contributions |
| **Advanced** | 500-999 | Auto-approve for high-confidence contributions |
| **Expert** | 1000+ | Auto-approve, can review others, priority support |

### Badges

```json
{
  "photographer": "Contributed 50+ photos",
  "explorer": "Recorded species in 10+ locations",
  "specialist": "90%+ accuracy in specific species group",
  "pioneer": "Discovered 5+ new distribution records",
  "reviewer": "Completed 100+ reviews",
  "trusted": "Maintained 95%+ approval rate for 6 months"
}
```

---

## 📱 Mobile App Implementation

### 1. Photo Identification Integration

```vue
<!-- PhotoIdentificationResult.vue -->
<template>
  <view class="identification-result">
    <image :src="photoUrl" class="result-photo" />
    
    <view class="species-info">
      <text class="species-name">{{ result.scientificName }}</text>
      <text class="common-name">{{ result.commonName }}</text>
      <progress :percent="result.confidence * 100" />
      <text class="confidence">置信度: {{ (result.confidence * 100).toFixed(1) }}%</text>
    </view>
    
    <!-- Contribution Button -->
    <button 
      v-if="result.confidence >= 0.7"
      @click="openContributionForm"
      class="contribute-btn"
    >
      <uni-icons type="cloud-upload" />
      添加到物种数据库
    </button>
    
    <!-- Correction Option -->
    <view v-if="result.confidence < 0.9" class="correction-hint">
      <text>识别不准确？</text>
      <button @click="correctSpecies" type="default" size="mini">
        手动选择物种
      </button>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useContributionStore } from '@/store/modules/contribution'

const contributionStore = useContributionStore()

const openContributionForm = () => {
  uni.navigateTo({
    url: `/pages/contribution/add?photoUrl=${photoUrl}&speciesId=${result.speciesId}&confidence=${result.confidence}&latitude=${location.latitude}&longitude=${location.longitude}`
  })
}

const correctSpecies = () => {
  uni.navigateTo({
    url: `/pages/species/search?mode=correction&photoUrl=${photoUrl}`
  })
}
</script>
```

### 2. Contribution Form

```vue
<!-- pages/contribution/add.vue -->
<template>
  <view class="contribution-form">
    <uni-card title="贡献物种数据">
      <!-- Photo Preview -->
      <view class="photo-section">
        <image :src="form.photoUrl" mode="aspectFit" />
        <button @click="addMorePhotos" size="mini">添加更多照片</button>
      </view>
      
      <!-- Species Info -->
      <uni-forms ref="formRef" :model="form" :rules="rules">
        <uni-forms-item label="物种" name="speciesId" required>
          <uni-data-select 
            v-model="form.speciesId"
            :localdata="speciesList"
            @change="onSpeciesChange"
          />
        </uni-forms-item>
        
        <!-- Location (Auto-filled) -->
        <uni-forms-item label="位置" name="location">
          <view class="location-info">
            <text>{{ form.locationName }}</text>
            <text class="coordinates">
              {{ form.latitude.toFixed(6) }}, {{ form.longitude.toFixed(6) }}
            </text>
          </view>
        </uni-forms-item>
        
        <!-- Date -->
        <uni-forms-item label="观测日期" name="observationDate">
          <uni-datetime-picker v-model="form.observationDate" />
        </uni-forms-item>
        
        <!-- Optional Fields -->
        <uni-forms-item label="数量">
          <uni-number-box v-model="form.quantity" :min="1" />
        </uni-forms-item>
        
        <uni-forms-item label="物候期">
          <uni-data-checkbox 
            v-model="form.phenology"
            :localdata="phenologyOptions"
          />
        </uni-forms-item>
        
        <uni-forms-item label="生境描述">
          <textarea 
            v-model="form.habitatDescription"
            placeholder="描述发现物种的环境..."
            maxlength="500"
          />
        </uni-forms-item>
        
        <uni-forms-item label="备注">
          <textarea 
            v-model="form.notes"
            placeholder="其他观察到的信息..."
            maxlength="500"
          />
        </uni-forms-item>
      </uni-forms>
      
      <!-- AI Info Display -->
      <view class="ai-info">
        <uni-icons type="info-filled" color="#909399" />
        <text>AI识别置信度: {{ (aiConfidence * 100).toFixed(1) }}%</text>
        <text v-if="userCorrected" class="corrected-tag">已修正</text>
      </view>
      
      <!-- Submit Button -->
      <button 
        @click="submitContribution"
        type="primary"
        :loading="submitting"
      >
        提交贡献
      </button>
      
      <!-- Terms -->
      <view class="terms">
        <checkbox v-model="agreedToTerms" />
        <text>我确认提供的信息准确无误，并同意数据用于科研和保护目的</text>
      </view>
    </uni-card>
  </view>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { submitUserContribution } from '@/api/contribution'

const form = reactive({
  photoUrl: '',
  photoUrls: [],
  speciesId: null,
  speciesType: 'plant',
  latitude: 0,
  longitude: 0,
  altitude: 0,
  locationName: '',
  observationDate: new Date(),
  quantity: 1,
  phenology: [],
  habitatDescription: '',
  notes: '',
  aiSpeciesId: null,
  aiConfidence: 0,
  userCorrected: false
})

const submitContribution = async () => {
  if (!agreedToTerms.value) {
    uni.showToast({ title: '请同意贡献条款', icon: 'none' })
    return
  }
  
  submitting.value = true
  
  try {
    const result = await submitUserContribution(form)
    
    uni.showModal({
      title: '提交成功',
      content: `您的贡献已提交审核。\n预计审核时间: ${result.estimatedReviewTime}\n您将获得 ${result.potentialPoints} 信誉分`,
      success: () => {
        uni.navigateBack()
      }
    })
  } catch (error) {
    uni.showToast({ title: '提交失败', icon: 'error' })
  } finally {
    submitting.value = false
  }
}
</script>
```

### 3. My Contributions Page

```vue
<!-- pages/user/contributions.vue -->
<template>
  <view class="my-contributions">
    <uni-card title="我的贡献">
      <!-- Stats -->
      <view class="stats-row">
        <view class="stat-item">
          <text class="stat-value">{{ stats.total }}</text>
          <text class="stat-label">总贡献</text>
        </view>
        <view class="stat-item">
          <text class="stat-value">{{ stats.approved }}</text>
          <text class="stat-label">已通过</text>
        </view>
        <view class="stat-item">
          <text class="stat-value">{{ stats.pending }}</text>
          <text class="stat-label">审核中</text>
        </view>
        <view class="stat-item">
          <text class="stat-value">{{ stats.rejected }}</text>
          <text class="stat-label">已拒绝</text>
        </view>
      </view>
      
      <!-- Accuracy Rate -->
      <view class="accuracy-section">
        <text>准确率: {{ (stats.accuracyRate * 100).toFixed(1) }}%</text>
        <progress :percent="stats.accuracyRate * 100" activeColor="#10b981" />
      </view>
    </uni-card>
    
    <!-- Contribution List -->
    <uni-list>
      <uni-list-item 
        v-for="item in contributions"
        :key="item.id"
        :title="item.speciesName"
        :note="item.locationName"
        :rightText="getStatusText(item.status)"
        @click="viewContribution(item.id)"
      >
        <template #header>
          <image :src="item.photoUrl" class="contribution-thumb" />
        </template>
        <template #footer>
          <view class="contribution-meta">
            <text>{{ formatDate(item.createTime) }}</text>
            <uni-tag 
              :text="getStatusText(item.status)"
              :type="getStatusType(item.status)"
            />
          </view>
        </template>
      </uni-list-item>
    </uni-list>
  </view>
</template>
```

---

## 🔧 Backend API Implementation

### 1. Submit Contribution API

```java
// ContributionController.java
@RestController
@RequestMapping("/admin-api/bio/contribution")
public class ContributionController {
    
    @PostMapping("/submit")
    @Operation(summary = "提交用户贡献")
    public CommonResult<ContributionSubmitRespVO> submitContribution(
        @Valid @RequestBody ContributionSubmitReqVO reqVO
    ) {
        // 1. Validate contribution data
        validateContribution(reqVO);
        
        // 2. Run automated quality checks
        QualityCheckResult qualityCheck = contributionService.runQualityChecks(reqVO);
        
        // 3. Calculate review priority
        int priority = contributionService.calculateReviewPriority(reqVO, qualityCheck);
        
        // 4. Check for auto-approval
        if (qualityCheck.canAutoApprove()) {
            return autoApproveContribution(reqVO);
        }
        
        // 5. Create contribution record
        Long contributionId = contributionService.createContribution(reqVO, qualityCheck, priority);
        
        // 6. Route to appropriate review queue
        contributionService.routeToReviewQueue(contributionId, qualityCheck.getRiskLevel());
        
        // 7. Send notification to user
        notificationService.sendContributionReceived(reqVO.getContributorId(), contributionId);
        
        return success(ContributionSubmitRespVO.builder()
            .contributionId(contributionId)
            .status("pending")
            .estimatedReviewTime(calculateEstimatedReviewTime(priority))
            .potentialPoints(calculatePotentialPoints(reqVO))
            .build());
    }
    
    @GetMapping("/my-contributions")
    @Operation(summary = "获取我的贡献列表")
    public CommonResult<PageResult<ContributionVO>> getMyContributions(
        @Valid ContributionPageReqVO pageReqVO
    ) {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        PageResult<ContributionDO> pageResult = contributionService.getContributionPage(
            userId, pageReqVO
        );
        return success(ContributionConvert.INSTANCE.convertPage(pageResult));
    }
}
```

### 2. Review API

```java
// ContributionReviewController.java
@RestController
@RequestMapping("/admin-api/bio/contribution/review")
@PreAuthorize("@ss.hasPermission('bio:contribution:review')")
public class ContributionReviewController {
    
    @GetMapping("/queue")
    @Operation(summary = "获取审核队列")
    public CommonResult<PageResult<ContributionReviewVO>> getReviewQueue(
        @Valid ReviewQueueReqVO reqVO
    ) {
        Long reviewerId = SecurityFrameworkUtils.getLoginUserId();
        
        // Check if user has review permission
        if (!userReputationService.canReview(reviewerId)) {
            return error(ErrorCodeConstants.INSUFFICIENT_REPUTATION);
        }
        
        PageResult<ContributionDO> pageResult = contributionService.getReviewQueue(
            reviewerId, reqVO
        );
        
        return success(ContributionConvert.INSTANCE.convertReviewPage(pageResult));
    }
    
    @PostMapping("/submit-review")
    @Operation(summary = "提交审核意见")
    public CommonResult<Boolean> submitReview(
        @Valid @RequestBody ReviewSubmitReqVO reqVO
    ) {
        Long reviewerId = SecurityFrameworkUtils.getLoginUserId();
        
        // 1. Validate reviewer permission
        validateReviewerPermission(reviewerId, reqVO.getContributionId());
        
        // 2. Submit review
        contributionReviewService.submitReview(reviewerId, reqVO);
        
        // 3. Check if consensus reached
        ReviewConsensus consensus = contributionReviewService.checkConsensus(
            reqVO.getContributionId()
        );
        
        // 4. Apply decision if consensus reached
        if (consensus.isReached()) {
            if (consensus.getDecision() == ReviewDecision.APPROVED) {
                contributionService.approveContribution(reqVO.getContributionId());
                applyToSpeciesDatabase(reqVO.getContributionId());
            } else if (consensus.getDecision() == ReviewDecision.REJECTED) {
                contributionService.rejectContribution(
                    reqVO.getContributionId(), 
                    consensus.getReason()
                );
            }
        }
        
        // 5. Award reputation points to reviewer
        userReputationService.awardReviewPoints(reviewerId, 5);
        
        return success(true);
    }
}
```

### 3. Apply to Species Database

```java
// ContributionApplicationService.java
@Service
public class ContributionApplicationService {
    
    @Transactional
    public void applyToSpeciesDatabase(Long contributionId) {
        ContributionDO contribution = contributionMapper.selectById(contributionId);
        
        if (contribution.getContributionType().equals("photo")) {
            // Add photo to species
            addPhotoToSpecies(contribution);
        }
        
        if (contribution.getLatitude() != null && contribution.getLongitude() != null) {
            // Update species distribution
            updateSpeciesDistribution(contribution);
        }
        
        // Mark as applied
        contribution.setStatus("approved");
        contribution.setApplied(true);
        contribution.setAppliedTime(LocalDateTime.now());
        contributionMapper.updateById(contribution);
        
        // Award reputation points
        userReputationService.awardApprovalPoints(
            contribution.getContributorId(), 
            10
        );
        
        // Send notification
        notificationService.sendContributionApproved(
            contribution.getContributorId(), 
            contributionId
        );
    }
    
    private void addPhotoToSpecies(ContributionDO contribution) {
        // Add photo to bio_plants/animals/fungi table
        if (contribution.getSpeciesType().equals("plant")) {
            BioPlantsPhotoDO photo = new BioPlantsPhotoDO();
            photo.setPlantId(contribution.getSpeciesId());
            photo.setPhotoUrl(contribution.getPhotoUrl());
            photo.setLatitude(contribution.getLatitude());
            photo.setLongitude(contribution.getLongitude());
            photo.setPhotographer(getUserName(contribution.getContributorId()));
            photo.setPhotoDate(contribution.getObservationDate());
            photo.setSource("user_contribution");
            photo.setContributionId(contribution.getId());
            plantsPhotoMapper.insert(photo);
        }
        // Similar for animals and fungi
    }
    
    private void updateSpeciesDistribution(ContributionDO contribution) {
        // Check if this is a new distribution record
        boolean isNewRecord = distributionService.isNewDistributionRecord(
            contribution.getSpeciesId(),
            contribution.getLatitude(),
            contribution.getLongitude()
        );
        
        // Create distribution update record
        BioSpeciesDistributionUpdateDO update = new BioSpeciesDistributionUpdateDO();
        update.setSpeciesId(contribution.getSpeciesId());
        update.setContributionId(contribution.getId());
        update.setLatitude(contribution.getLatitude());
        update.setLongitude(contribution.getLongitude());
        update.setAltitude(contribution.getAltitude());
        update.setLocationName(contribution.getLocationName());
        update.setIsNewRecord(isNewRecord);
        update.setVerified(true);
        update.setApplied(true);
        update.setAppliedTime(LocalDateTime.now());
        distributionUpdateMapper.insert(update);
        
        // If new record, award bonus points
        if (isNewRecord) {
            userReputationService.awardNewRecordBonus(
                contribution.getContributorId(), 
                50
            );
        }
    }
}
```

---

## 📊 Admin Dashboard

### Review Dashboard

```vue
<!-- Admin Review Dashboard -->
<template>
  <div class="review-dashboard">
    <el-row :gutter="20">
      <!-- Stats Cards -->
      <el-col :span="6">
        <el-card>
          <div class="stat-card">
            <div class="stat-value">{{ stats.pendingCount }}</div>
            <div class="stat-label">待审核</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="stat-card">
            <div class="stat-value">{{ stats.todayReviewed }}</div>
            <div class="stat-label">今日已审</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="stat-card">
            <div class="stat-value">{{ stats.approvalRate }}%</div>
            <div class="stat-label">通过率</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="stat-card">
            <div class="stat-value">{{ stats.avgReviewTime }}min</div>
            <div class="stat-label">平均审核时间</div>
          </div>
        </el-card>
      </el-col>
    </el-row>
    
    <!-- Review Queue -->
    <el-card class="review-queue">
      <template #header>
        <div class="card-header">
          <span>审核队列</span>
          <el-radio-group v-model="queueFilter">
            <el-radio-button label="high">高优先级</el-radio-button>
            <el-radio-button label="medium">中优先级</el-radio-button>
            <el-radio-button label="low">低优先级</el-radio-button>
            <el-radio-button label="all">全部</el-radio-button>
          </el-radio-group>
        </div>
      </template>
      
      <el-table :data="reviewQueue" stripe>
        <el-table-column label="贡献ID" prop="id" width="100" />
        <el-table-column label="缩略图" width="100">
          <template #default="{ row }">
            <el-image :src="row.photoUrl" fit="cover" style="width: 60px; height: 60px" />
          </template>
        </el-table-column>
        <el-table-column label="物种" prop="speciesName" />
        <el-table-column label="AI置信度" width="120">
          <template #default="{ row }">
            <el-progress :percentage="row.aiConfidence * 100" />
          </template>
        </el-table-column>
        <el-table-column label="贡献者" prop="contributorName" width="120" />
        <el-table-column label="信誉分" prop="contributorReputation" width="100" />
        <el-table-column label="优先级" width="100">
          <template #default="{ row }">
            <el-tag :type="getPriorityType(row.reviewPriority)">
              {{ getPriorityText(row.reviewPriority) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" prop="createTime" width="160" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="reviewContribution(row.id)">
              审核
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>
```

---

## 📈 Metrics and Monitoring

### Key Metrics to Track

1. **Contribution Metrics**
   - Total contributions per day/week/month
   - Contribution type distribution (photo, distribution, correction)
   - Species type distribution (plant, animal, fungi)

2. **Review Metrics**
   - Average review time
   - Review backlog size
   - Approval rate
   - Rejection reasons distribution

3. **User Metrics**
   - Active contributors
   - User level distribution
   - Top contributors
   - Reputation score distribution

4. **Quality Metrics**
   - Auto-approval rate
   - Duplicate detection rate
   - GPS validation success rate
   - AI confidence distribution

5. **Impact Metrics**
   - New distribution records added
   - Photos added to species database
   - Data quality improvements

---

## 🎯 Success Criteria

### Phase 1 (MVP - Month 1-2)
- ✅ Users can submit photos from identification module
- ✅ Basic automated quality checks working
- ✅ Manual review system functional
- ✅ Reputation system tracking contributions
- **Target**: 100 contributions, 80% approval rate

### Phase 2 (Optimization - Month 3-4)
- ✅ Auto-approval for trusted users working
- ✅ Community review system active
- ✅ Duplicate detection preventing spam
- ✅ Distribution updates applied to database
- **Target**: 500 contributions/month, 85% approval rate

### Phase 3 (Scale - Month 5-6)
- ✅ Gamification driving engagement
- ✅ Expert review for high-risk contributions
- ✅ Real-time notifications
- ✅ Analytics dashboard for admins
- **Target**: 1000+ contributions/month, 90% approval rate

---

## 📝 Summary

### Recommended Integration Points

**Primary**: Photo Identification Module (80% of use cases)
- Natural workflow after AI identification
- GPS and metadata already captured
- Seamless user experience

**Secondary**: Species Detail Page (20% of use cases)
- Users browsing can contribute
- Good for adding photos to known species

### Verification Strategy

**Three-Tier System**:
1. **Auto-Approval** (30% of contributions): High-confidence + trusted users
2. **Community Review** (50% of contributions): Medium-risk contributions
3. **Expert Review** (20% of contributions): High-risk or disputed contributions

### Expected Outcomes

- **Data Quality**: 90%+ accuracy through multi-tier verification
- **User Engagement**: Gamification drives continuous participation
- **Database Growth**: 1000+ new photos and distribution records per month
- **Community Building**: Active reviewer community with 100+ trusted users

---

**Document Version**: v1.0  
**Created**: 2026-02-04  
**Author**: Cascade AI  
**Status**: Ready for Implementation
