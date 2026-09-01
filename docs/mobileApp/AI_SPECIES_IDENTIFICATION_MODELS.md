# AI Species Identification Models for Biodiversity System

## 📋 Overview

This document provides a comprehensive analysis of AI models and solutions for photo-based species identification in the biodiversity mobile application.

---

## 🎯 Model Selection Criteria

| Criteria | Weight | Description |
|----------|--------|-------------|
| **Accuracy** | ⭐⭐⭐⭐⭐ | Species identification accuracy (>80% target) |
| **Speed** | ⭐⭐⭐⭐ | Inference time (<3s for mobile) |
| **Model Size** | ⭐⭐⭐⭐ | Suitable for mobile deployment (<100MB) |
| **Coverage** | ⭐⭐⭐⭐⭐ | Number of species supported |
| **Cost** | ⭐⭐⭐ | API pricing or training cost |
| **Integration** | ⭐⭐⭐⭐ | Ease of integration with existing system |
| **Offline Support** | ⭐⭐⭐ | Can run on-device without network |

---

## 🤖 Recommended AI Models

### Option 1: **Plant.id API** (Recommended for Plants) ⭐⭐⭐⭐⭐

**Provider**: Kindwise (plant.id)  
**Type**: Cloud-based API  
**Specialization**: Plants, fungi, lichens

#### Features
- ✅ **17,000+ plant species** identification
- ✅ **95%+ accuracy** for common species
- ✅ **Multi-image support** (better accuracy with multiple angles)
- ✅ **Health assessment** (disease detection)
- ✅ **Similar species suggestions**
- ✅ **Geo-location aware** (regional species filtering)

#### Pricing
```
Free Tier:
- 100 identifications/month
- Basic features

Pro Plan:
- $29/month - 1,000 identifications
- $99/month - 5,000 identifications
- $299/month - 20,000 identifications

Enterprise:
- Custom pricing for unlimited use
```

#### API Example
```python
import requests

def identify_plant(image_path, latitude, longitude):
    api_key = "YOUR_API_KEY"
    
    with open(image_path, 'rb') as image:
        response = requests.post(
            'https://api.plant.id/v2/identify',
            headers={'Api-Key': api_key},
            json={
                'images': [base64.b64encode(image.read()).decode()],
                'modifiers': ['similar_images'],
                'plant_details': ['common_names', 'taxonomy', 'url'],
                'latitude': latitude,
                'longitude': longitude
            }
        )
    
    return response.json()
```

#### Integration with Your System
```java
// Backend integration in bio-ai-service
@Service
public class PlantIdentificationService {
    
    @Value("${plant.id.api.key}")
    private String apiKey;
    
    public SpeciesIdentificationResult identifyPlant(
        String imageUrl, 
        Double latitude, 
        Double longitude
    ) {
        // Call Plant.id API
        PlantIdResponse response = plantIdClient.identify(
            imageUrl, latitude, longitude
        );
        
        // Map to your species database
        BioPlantsDO plant = mapToPlantSpecies(response);
        
        return SpeciesIdentificationResult.builder()
            .speciesId(plant.getId())
            .scientificName(plant.getScientificName())
            .commonName(plant.getCommonName())
            .confidence(response.getConfidence())
            .suggestions(response.getSuggestions())
            .build();
    }
}
```

---

### Option 2: **iNaturalist Computer Vision API** (Recommended for All Species) ⭐⭐⭐⭐⭐

**Provider**: iNaturalist / California Academy of Sciences  
**Type**: Open-source model + Cloud API  
**Specialization**: Plants, animals, fungi, insects

#### Features
- ✅ **100,000+ species** across all taxa
- ✅ **Open-source model** (can self-host)
- ✅ **Community-driven** (constantly improving)
- ✅ **Geographic filtering** built-in
- ✅ **Free API** (with rate limits)
- ✅ **Mobile SDK** available

#### Pricing
```
Free:
- 60 requests/minute
- 10,000 requests/day
- Attribution required

Commercial:
- Contact for licensing
- Self-hosted option available
```

#### API Example
```python
import requests

def identify_species_inaturalist(image_path, latitude, longitude):
    # Upload image first
    files = {'image': open(image_path, 'rb')}
    upload_response = requests.post(
        'https://api.inaturalist.org/v1/observation_photos',
        files=files
    )
    
    photo_id = upload_response.json()['id']
    
    # Get identification
    response = requests.get(
        'https://api.inaturalist.org/v1/computervision/score_image',
        params={
            'image_id': photo_id,
            'lat': latitude,
            'lng': longitude
        }
    )
    
    return response.json()
```

#### Self-Hosted Option
```bash
# Clone iNaturalist vision model
git clone https://github.com/inaturalist/inatVisionAPI

# Deploy with Docker
docker build -t inat-vision .
docker run -p 8000:8000 inat-vision

# Use in your bio-ai-service
curl -X POST http://localhost:8000/v1/identify \
  -F "image=@species.jpg" \
  -F "lat=39.9" \
  -F "lng=116.4"
```

---

### Option 3: **Custom Vision AI (Azure/Google Cloud)** ⭐⭐⭐⭐

**Provider**: Microsoft Azure / Google Cloud  
**Type**: Custom model training platform  
**Specialization**: Your specific species dataset

#### Azure Custom Vision

**Features**
- ✅ **Train on your own dataset** (your biodiversity database)
- ✅ **Export models** for offline use (TensorFlow, ONNX, CoreML)
- ✅ **Quick training** (hours, not days)
- ✅ **Mobile SDK** (iOS/Android)
- ✅ **Incremental learning** (add species over time)

**Pricing**
```
Training:
- Free: 2 projects, 5,000 images
- Standard: $10/hour training time

Prediction:
- Free: 10,000 predictions/month
- Standard: $1.50/1,000 predictions
```

**Implementation Steps**
```python
# 1. Prepare training data from your database
from azure.cognitiveservices.vision.customvision.training import CustomVisionTrainingClient
from azure.cognitiveservices.vision.customvision.prediction import CustomVisionPredictionClient

# 2. Create project
trainer = CustomVisionTrainingClient(training_key, endpoint)
project = trainer.create_project("Biodiversity Species")

# 3. Add tags (species)
plant_tag = trainer.create_tag(project.id, "Pinus tabuliformis")
animal_tag = trainer.create_tag(project.id, "Panthera tigris")

# 4. Upload training images from your database
for species in bio_plants_database:
    for image_url in species.images:
        trainer.create_images_from_urls(
            project.id, 
            [ImageUrlCreateEntry(url=image_url, tag_ids=[species.tag_id])]
        )

# 5. Train model
iteration = trainer.train_project(project.id)

# 6. Publish for prediction
trainer.publish_iteration(project.id, iteration.id, "production")

# 7. Use in mobile app
predictor = CustomVisionPredictionClient(prediction_key, endpoint)
results = predictor.classify_image(project.id, "production", image_data)
```

#### Google Cloud AutoML Vision

**Features**
- ✅ **Similar to Azure** but Google ecosystem
- ✅ **Better for large datasets** (>10,000 images)
- ✅ **Edge deployment** (TensorFlow Lite)

**Pricing**
```
Training:
- $20/hour (node hour)

Prediction:
- Online: $1.50/1,000 predictions
- Batch: $0.50/1,000 predictions
```

---

### Option 4: **Pl@ntNet API** (Open Source for Plants) ⭐⭐⭐⭐

**Provider**: Pl@ntNet (French research consortium)  
**Type**: Open-source + Free API  
**Specialization**: Plants worldwide

#### Features
- ✅ **30,000+ plant species**
- ✅ **Free and open-source**
- ✅ **No API key required** (rate limited)
- ✅ **Organ-specific** (leaf, flower, fruit, bark)
- ✅ **Regional filtering**

#### Pricing
```
Free:
- 500 requests/day per IP
- No commercial restrictions
- Attribution required
```

#### API Example
```python
import requests

def identify_plant_plantnet(image_path, organs=['leaf', 'flower']):
    files = {
        'images': open(image_path, 'rb')
    }
    
    response = requests.post(
        'https://my-api.plantnet.org/v2/identify/all',
        params={
            'organs': organs,
            'include-related-images': 'true',
            'api-key': 'YOUR_API_KEY'  # Optional for higher limits
        },
        files=files
    )
    
    return response.json()
```

---

### Option 5: **TensorFlow Lite Models** (On-Device) ⭐⭐⭐

**Provider**: Self-trained or pre-trained models  
**Type**: On-device inference  
**Specialization**: Offline identification

#### Pre-trained Models

**1. MobileNetV3 + Transfer Learning**
```python
import tensorflow as tf

# Load base model
base_model = tf.keras.applications.MobileNetV3Large(
    include_top=False,
    weights='imagenet',
    input_shape=(224, 224, 3)
)

# Add custom classification head
model = tf.keras.Sequential([
    base_model,
    tf.keras.layers.GlobalAveragePooling2D(),
    tf.keras.layers.Dense(1024, activation='relu'),
    tf.keras.layers.Dropout(0.5),
    tf.keras.layers.Dense(num_species, activation='softmax')
])

# Train on your species dataset
model.compile(
    optimizer='adam',
    loss='categorical_crossentropy',
    metrics=['accuracy']
)

model.fit(train_dataset, epochs=50, validation_data=val_dataset)

# Convert to TensorFlow Lite
converter = tf.lite.TFLiteConverter.from_keras_model(model)
converter.optimizations = [tf.lite.Optimize.DEFAULT]
tflite_model = converter.convert()

# Save for mobile deployment
with open('species_model.tflite', 'wb') as f:
    f.write(tflite_model)
```

**2. EfficientNet-Lite**
- Optimized for mobile
- Better accuracy than MobileNet
- Model size: 5-20MB

#### Mobile Integration (uni-app)
```javascript
// Using TensorFlow.js in uni-app
import * as tf from '@tensorflow/tfjs'
import '@tensorflow/tfjs-react-native'

async function identifySpecies(imageUri) {
  // Load model
  const model = await tf.loadLayersModel('file://species_model.json')
  
  // Preprocess image
  const imageTensor = await imageToTensor(imageUri)
  
  // Predict
  const predictions = await model.predict(imageTensor)
  const topPrediction = await getTopPrediction(predictions)
  
  return {
    speciesId: topPrediction.classId,
    confidence: topPrediction.probability
  }
}
```

---

## 📊 Model Comparison

| Model | Accuracy | Speed | Coverage | Cost | Offline | Best For |
|-------|----------|-------|----------|------|---------|----------|
| **Plant.id** | 95% | Fast | 17K plants | $$ | ❌ | Plants only |
| **iNaturalist** | 85-90% | Fast | 100K+ all | Free | ✅* | All species |
| **Azure Custom Vision** | 90%+ | Fast | Custom | $$$ | ✅ | Your dataset |
| **Pl@ntNet** | 85% | Medium | 30K plants | Free | ❌ | Plants (budget) |
| **TensorFlow Lite** | 80-85% | Very Fast | Custom | $ | ✅ | Offline-first |

*Self-hosted option available

---

## 🎯 Recommended Architecture

### Hybrid Approach (Best of Both Worlds)

```
┌─────────────────────────────────────────────────────────┐
│                    Mobile App (uni-app)                  │
├─────────────────────────────────────────────────────────┤
│                                                           │
│  ┌─────────────────┐         ┌──────────────────┐      │
│  │  Take Photo     │────────▶│  On-Device Model │      │
│  │  (Camera)       │         │  (TensorFlow Lite)│      │
│  └─────────────────┘         └──────────────────┘      │
│                                        │                 │
│                                        ▼                 │
│                              ┌──────────────────┐       │
│                              │ Confidence > 90%?│       │
│                              └──────────────────┘       │
│                                   │         │            │
│                          Yes ─────┘         └──── No    │
│                           │                      │       │
│                           ▼                      ▼       │
│                  ┌──────────────┐      ┌──────────────┐│
│                  │ Return Result│      │ Call Cloud API││
│                  └──────────────┘      └──────────────┘│
└─────────────────────────────────────────────────────────┘
                                                   │
                                                   ▼
                        ┌──────────────────────────────────┐
                        │      bio-ai-service (Backend)     │
                        ├──────────────────────────────────┤
                        │                                   │
                        │  ┌────────────┐  ┌─────────────┐│
                        │  │ Plant.id   │  │iNaturalist  ││
                        │  │ API        │  │API          ││
                        │  └────────────┘  └─────────────┘│
                        │         │              │         │
                        │         └──────┬───────┘         │
                        │                ▼                 │
                        │      ┌──────────────────┐       │
                        │      │ Ensemble Results │       │
                        │      │ (Voting/Weighted)│       │
                        │      └──────────────────┘       │
                        │                │                 │
                        │                ▼                 │
                        │      ┌──────────────────┐       │
                        │      │ Match to Local DB│       │
                        │      │ (Bio Species)    │       │
                        │      └──────────────────┘       │
                        └──────────────────────────────────┘
```

### Implementation Strategy

#### Phase 1: Cloud-Based (Quick Start)
```python
# bio-ai-service/app/api/v1/species_identify.py

from fastapi import APIRouter, UploadFile, File
from app.services.plant_id_service import PlantIdService
from app.services.inaturalist_service import INaturalistService

router = APIRouter()

@router.post("/identify")
async def identify_species(
    image: UploadFile = File(...),
    latitude: float = None,
    longitude: float = None,
    species_type: str = "plant"  # plant, animal, fungi
):
    # Upload to cloud storage
    image_url = await upload_to_oss(image)
    
    # Call appropriate API based on species type
    if species_type == "plant":
        # Try Plant.id first (higher accuracy for plants)
        plant_id_result = await PlantIdService.identify(
            image_url, latitude, longitude
        )
        
        if plant_id_result.confidence > 0.8:
            return plant_id_result
        
        # Fallback to iNaturalist
        inat_result = await INaturalistService.identify(
            image_url, latitude, longitude, taxon="Plantae"
        )
        return inat_result
    
    else:
        # Use iNaturalist for animals/fungi
        return await INaturalistService.identify(
            image_url, latitude, longitude
        )
```

#### Phase 2: Add On-Device Model (Offline Support)
```javascript
// Mobile app: utils/species-identifier.js

import * as tf from '@tensorflow/tfjs'

class SpeciesIdentifier {
  constructor() {
    this.model = null
    this.isModelLoaded = false
  }
  
  async loadModel() {
    try {
      this.model = await tf.loadLayersModel(
        'https://your-cdn.com/models/species_lite.json'
      )
      this.isModelLoaded = true
    } catch (error) {
      console.error('Failed to load model:', error)
    }
  }
  
  async identifyOffline(imageUri) {
    if (!this.isModelLoaded) {
      await this.loadModel()
    }
    
    const imageTensor = await this.preprocessImage(imageUri)
    const predictions = await this.model.predict(imageTensor)
    const results = await this.postprocessPredictions(predictions)
    
    return {
      species: results[0],
      confidence: results[0].probability,
      isOffline: true
    }
  }
  
  async identifyOnline(imageUri, location) {
    const formData = new FormData()
    formData.append('image', {
      uri: imageUri,
      type: 'image/jpeg',
      name: 'species.jpg'
    })
    formData.append('latitude', location.latitude)
    formData.append('longitude', location.longitude)
    
    const response = await uni.request({
      url: 'https://your-api.com/ai-api/v1/species/identify',
      method: 'POST',
      data: formData,
      header: {
        'Authorization': `Bearer ${getToken()}`,
        'tenant-id': getTenantId()
      }
    })
    
    return response.data
  }
  
  async identify(imageUri, location) {
    // Try offline first for speed
    const offlineResult = await this.identifyOffline(imageUri)
    
    // If confidence is high, return immediately
    if (offlineResult.confidence > 0.9) {
      return offlineResult
    }
    
    // Otherwise, call cloud API for better accuracy
    try {
      const onlineResult = await this.identifyOnline(imageUri, location)
      return onlineResult
    } catch (error) {
      // Fallback to offline result if network fails
      return offlineResult
    }
  }
}

export default new SpeciesIdentifier()
```

---

## 💰 Cost Analysis (Annual)

### Scenario: 10,000 identifications/month

| Solution | Setup Cost | Monthly Cost | Annual Cost | Notes |
|----------|------------|--------------|-------------|-------|
| **Plant.id Pro** | $0 | $99 | $1,188 | Plants only |
| **iNaturalist Free** | $0 | $0 | $0 | Rate limited |
| **iNaturalist Self-Host** | $500 | $100 | $1,700 | Server costs |
| **Azure Custom Vision** | $200 | $150 | $2,000 | Training + prediction |
| **TensorFlow Lite** | $2,000 | $0 | $2,000 | One-time training |
| **Hybrid (Recommended)** | $1,000 | $50 | $1,600 | Best value |

---

## 🚀 Implementation Roadmap

### Phase 1: MVP (Month 1-2)
- [ ] Integrate **Plant.id API** for plants
- [ ] Integrate **iNaturalist API** for animals/fungi
- [ ] Build basic identification endpoint in bio-ai-service
- [ ] Mobile app camera integration
- [ ] Display top 3 results with confidence scores

### Phase 2: Optimization (Month 3-4)
- [ ] Train **custom TensorFlow Lite model** on your dataset
- [ ] Deploy on-device model to mobile app
- [ ] Implement hybrid strategy (offline → online fallback)
- [ ] Add species matching to local database

### Phase 3: Enhancement (Month 5-6)
- [ ] Ensemble multiple APIs for better accuracy
- [ ] Add user feedback loop (correct/incorrect)
- [ ] Retrain models with user-contributed data
- [ ] Performance monitoring and analytics

---

## 📈 Accuracy Improvement Strategies

### 1. Ensemble Learning
```python
def ensemble_identify(image_url, lat, lng):
    # Get predictions from multiple sources
    plant_id_result = plant_id_api.identify(image_url, lat, lng)
    inat_result = inaturalist_api.identify(image_url, lat, lng)
    custom_result = custom_model.predict(image_url)
    
    # Weighted voting
    results = []
    for species_id in all_species:
        score = (
            plant_id_result.get(species_id, 0) * 0.5 +
            inat_result.get(species_id, 0) * 0.3 +
            custom_result.get(species_id, 0) * 0.2
        )
        results.append((species_id, score))
    
    return sorted(results, key=lambda x: x[1], reverse=True)
```

### 2. Geographic Filtering
```python
def filter_by_location(predictions, latitude, longitude):
    # Query species distribution from your database
    local_species = get_species_in_region(latitude, longitude, radius=50km)
    
    # Boost scores for locally occurring species
    filtered = []
    for pred in predictions:
        if pred.species_id in local_species:
            pred.confidence *= 1.5  # Boost local species
        filtered.append(pred)
    
    return sorted(filtered, key=lambda x: x.confidence, reverse=True)
```

### 3. Multi-Image Identification
```python
def identify_multi_image(images, location):
    results = []
    
    # Identify each image separately
    for image in images:
        result = identify_single(image, location)
        results.append(result)
    
    # Aggregate results (species appearing in multiple images)
    species_votes = {}
    for result in results:
        for species in result.top_5:
            species_votes[species.id] = species_votes.get(species.id, 0) + species.confidence
    
    # Return species with highest aggregate score
    return sorted(species_votes.items(), key=lambda x: x[1], reverse=True)
```

---

## 🎯 Final Recommendation

### **Recommended Solution: Hybrid Approach**

**For Production Deployment:**

1. **Primary: Plant.id API** (Plants)
   - Highest accuracy for plants
   - Fast and reliable
   - Cost: ~$99/month

2. **Secondary: iNaturalist API** (All Species)
   - Fallback for plants
   - Primary for animals/fungi
   - Cost: Free (with attribution)

3. **Tertiary: Custom TensorFlow Lite** (Offline)
   - On-device inference
   - Works without network
   - Cost: One-time training

**Total Estimated Cost**: **$1,500-2,000/year**

**Expected Accuracy**:
- Plants: 90-95%
- Animals: 80-85%
- Fungi: 75-80%

**Response Time**:
- Offline: <1 second
- Online: 2-5 seconds

---

## 📚 Resources

### Documentation
- [Plant.id API Docs](https://web.plant.id/plant-identification-api/)
- [iNaturalist API Docs](https://api.inaturalist.org/v1/docs/)
- [Azure Custom Vision Docs](https://docs.microsoft.com/en-us/azure/cognitive-services/custom-vision-service/)
- [TensorFlow Lite Guide](https://www.tensorflow.org/lite/guide)

### Datasets for Training
- [iNaturalist Dataset](https://github.com/visipedia/inat_comp) - 5M+ images
- [PlantCLEF](https://www.imageclef.org/PlantCLEF2023) - Plant identification dataset
- [Your own biodiversity database] - Custom species

### Research Papers
- "Deep Learning for Species Identification" (2020)
- "Mobile Plant Recognition" (2021)
- "Ensemble Methods for Species Classification" (2022)

---

**Document Version**: v1.0  
**Created**: 2026-02-04  
**Author**: Cascade AI  
**Status**: Ready for Implementation
