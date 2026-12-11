export interface FormField {
  key: string;
  label: string;
  type: 'input' | 'number' | 'date' | 'time' | 'select' | 'radio' | 'location' | 'image' | 'textarea' | 'audio';
  placeholder?: string;
  options?: Array<string | { label: string; value: string | number | boolean }>;
  source?: 'nests' | 'epidemicStations';
  required?: boolean;
}

export interface AnimalFormConfig {
  baseFields: FormField[];
  methodSubTables: Record<string, {
    title: string;
    fields: FormField[];
  }>;
}

export const animalFormConfigs: Record<string, AnimalFormConfig> = {
  // 1. 鸟类监测表单结构
  bird: {
    baseFields: [
      { key: 'reportId', label: '观测报告ID', type: 'input', placeholder: '请输入编号', required: true },
      { key: 'eventDate', label: '日期', type: 'date', required: true },
      { key: 'observer', label: '观测/记录者', type: 'input', placeholder: '请输入姓名', required: true },
      { key: 'observationGoal', label: '观测目标', type: 'input', placeholder: '请输入观测目标' },
      { key: 'locationName', label: '地点名称', type: 'input', placeholder: '请输入地点名称' },
      { key: 'altitude', label: '海拔(m)', type: 'number', placeholder: '请输入海拔' },
      { key: 'longitude', label: '经度', type: 'input', placeholder: '请输入经度' },
      { key: 'latitude', label: '纬度', type: 'input', placeholder: '请输入纬度' },
      { key: 'location', label: '快捷定位', type: 'location' },
      { key: 'weather', label: '天气', type: 'input', placeholder: '请输入天气' },
      { key: 'temperature', label: '温度(℃)', type: 'number', placeholder: '请输入温度' },
      { key: 'notes', label: '备注', type: 'textarea', placeholder: '请输入备注' },
      { key: 'attachmentUrls', label: '现场附件', type: 'image' }
    ],
    methodSubTables: {
      'point_transect': { // 对应: 样点/样线/分区
        title: '观测细节明细',
        fields: [
          { key: 'sampleCode', label: '样方/线/点编号', type: 'input', placeholder: '请输入编号', required: true },
          { key: 'habitatType', label: '生境类型', type: 'select', options: ['林地', '草地', '灌丛', '湿地', '农田', '居民地', '水体', '其他'] },
          { key: 'disturbanceType', label: '人为干扰类型', type: 'select', options: ['无明显干扰', '道路交通', '旅游活动', '放牧/采集', '建设施工', '噪声/光照', '其他'] },
          { key: 'disturbanceIntensity', label: '人为干扰强度', type: 'select', options: ['强', '较强', '中', '弱', '无明显干扰'] },
          { key: 'startTime', label: '开始时间', type: 'time' },
          { key: 'endTime', label: '结束时间', type: 'time' },
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'latinName', label: '拉丁名', type: 'input', placeholder: '请输入拉丁名' },
          { key: 'scientificName', label: '种名', type: 'input', placeholder: '请输入种名' },
          { key: 'familyName', label: '科', type: 'input', placeholder: '请输入科' },
          { key: 'orderName', label: '目', type: 'input', placeholder: '请输入目' },
          { key: 'protectionLevel', label: '保护级别', type: 'input', placeholder: '请输入保护级别' },
          { key: 'countAdult', label: '数量（成体）', type: 'input', placeholder: '请输入成体数量' },
          { key: 'countJuvenile', label: '数量（幼体）', type: 'input', placeholder: '请输入幼体数量' },
          { key: 'distanceMeasure', label: '距离信息', type: 'input', placeholder: '请输入距离信息' },
          { key: 'behaviorType', label: '行为类型', type: 'select', options: ['觅食', '休息', '移动', '繁殖/求偶', '警戒', '打斗', '其他'] }
        ]
      },
      'measurement': { // 对应: 鸟体测量
        title: '鸟体测量明细',
        fields: [
          { key: 'collectionCode', label: '采集编号', type: 'input', placeholder: '请输入采集编号', required: true },
          { key: 'collectionMethod', label: '采集方式', type: 'input', placeholder: '请输入采集方式' },
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'latinName', label: '拉丁名', type: 'input', placeholder: '请输入拉丁名' },
          { key: 'scientificName', label: '种名', type: 'input', placeholder: '请输入种名', required: true },
          { key: 'familyName', label: '科', type: 'input', placeholder: '请输入科' },
          { key: 'orderName', label: '目', type: 'input', placeholder: '请输入目' },
          { key: 'sex', label: '性别', type: 'radio', options: ['雄', '雌', '不明'] },
          { key: 'ageClass', label: '成幼', type: 'input', placeholder: '请输入成幼' },
          { key: 'weightG', label: '体重 (g)', type: 'input', placeholder: '请输入体重' },
          { key: 'totalLengthCm', label: '全长 (cm)', type: 'input', placeholder: '请输入全长' },
          { key: 'tailLengthCm', label: '尾长 (cm)', type: 'input', placeholder: '请输入尾长' },
          { key: 'wingLengthCm', label: '翅长 (cm)', type: 'input', placeholder: '请输入翅长' },
          { key: 'tarsusLengthCm', label: '跗跖长 (cm)', type: 'input', placeholder: '请输入跗跖长' },
          { key: 'billLengthCm', label: '喙长 (cm)', type: 'input', placeholder: '请输入喙长' },
          { key: 'irisColor', label: '虹膜颜色', type: 'input', placeholder: '请输入虹膜颜色' }
        ]
      },
      'camera': { // 对应: 红外相机
        title: '相机记录明细',
        fields: [
          { key: 'samplePointCode', label: '样点编号', type: 'input', placeholder: '请输入样点编号', required: true },
          { key: 'cameraCode', label: '相机编号', type: 'input', placeholder: '请输入相机编号', required: true },
          { key: 'setupDate', label: '安放日期', type: 'date' },
          { key: 'retrievalDate', label: '回收日期', type: 'date' },
          { key: 'cameraStatus', label: '相机工作状态', type: 'radio', options: ['正常', '电量不足', '故障', '未知'] },
          { key: 'mediaSequence', label: '照片/视频序号', type: 'image' },
          { key: 'captureDate', label: '拍摄日期', type: 'date' },
          { key: 'captureTime', label: '拍摄时间', type: 'time' },
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'latinName', label: '拉丁名', type: 'input', placeholder: '请输入拉丁名' },
          { key: 'scientificName', label: '种名', type: 'input', placeholder: '请输入种名' },
          { key: 'familyName', label: '科', type: 'input', placeholder: '请输入科' },
          { key: 'orderName', label: '目', type: 'input', placeholder: '请输入目' },
          { key: 'count', label: '数量', type: 'number', placeholder: '请输入数量' },
          { key: 'behaviorType', label: '行为类型', type: 'select', options: ['觅食', '休息', '移动', '繁殖/求偶', '警戒', '打斗', '其他'] }
        ]
      },
      'acoustic': { // 对应: 声纹记录
        title: '声纹记录明细',
        fields: [
          { key: 'recordingCode', label: '录音编号', type: 'input', placeholder: '请输入录音编号', required: true },
          { key: 'recordingUrl', label: '录音文件', type: 'audio' },
          { key: 'recordingDurationSec', label: '录音时长(秒)', type: 'number', placeholder: '请输入时长' },
          { key: 'recordDate', label: '录音日期', type: 'date' },
          { key: 'recordTime', label: '录音时间', type: 'time' },
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'latinName', label: '拉丁名', type: 'input', placeholder: '请输入拉丁名' },
          { key: 'scientificName', label: '种名', type: 'input', placeholder: '请输入种名' },
          { key: 'familyName', label: '科', type: 'input', placeholder: '请输入科' },
          { key: 'orderName', label: '目', type: 'input', placeholder: '请输入目' },
          { key: 'behaviorType', label: '行为类型', type: 'select', options: ['鸣叫', '求偶', '警戒', '领域宣示', '群体联络', '其他'] },
          { key: 'count', label: '数量', type: 'number', placeholder: '请输入数量' },
          { key: 'deviceModel', label: '设备型号', type: 'input', placeholder: '请输入设备型号' },
          { key: 'notes', label: '备注', type: 'input', placeholder: '请输入备注' }
        ]
      }
    }
  },

  // 2. 兽类监测表单结构
  mammal: {
    baseFields: [
      { key: 'recordCode', label: '调查活动编号', type: 'input', placeholder: '请输入编号', required: true },
      { key: 'surveyDate', label: '调查日期', type: 'date', required: true },
      { key: 'noteTaker', label: '记录人', type: 'input', placeholder: '请输入记录人姓名', required: true },
      { key: 'surveyLocation', label: '调查地点', type: 'input', placeholder: '请输入调查地点' },
      { key: 'sampleLinenumber', label: '样线编号', type: 'input', placeholder: '请输入样线编号' },
      { key: 'monitoringArea', label: '监测区域/栅格', type: 'input', placeholder: '请输入区域信息' },
      { key: 'longitudeLatitudeStartingPointSpline', label: '样线起点经纬度', type: 'input', placeholder: '请输入起点经纬度' },
      { key: 'longitudeLatitudeSampleLineStop', label: '样线终点经纬度', type: 'input', placeholder: '请输入终点经纬度' },
      { key: 'location', label: '快捷定位', type: 'location' },
      { key: 'habitat', label: '栖息生境', type: 'input', placeholder: '请输入栖息生境' },
      { key: 'weather', label: '天气', type: 'input', placeholder: '请输入天气' },
      { key: 'notes', label: '备注', type: 'textarea', placeholder: '请输入备注' },
      { key: 'attachmentUrls', label: '现场附件', type: 'image' }
    ],
    methodSubTables: {
      'transect': { // 对应: 样线调查
        title: '物种明细',
        fields: [
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'speciesName', label: '物种名', type: 'input', placeholder: '请输入物种名', required: true },
          { key: 'individualCount', label: '数量', type: 'number', placeholder: '请输入数量' },
          { key: 'coordinateElevationStartPointSpline', label: '样线起点海拔', type: 'input', placeholder: '请输入起点海拔' },
          { key: 'coordinateElevationEndPointSpline', label: '样线终点海拔', type: 'input', placeholder: '请输入终点海拔' },
          { key: 'lengthAlongSample', label: '沿样线长度/m', type: 'input', placeholder: '请输入沿样线长度' },
          { key: 'traceType', label: '痕迹类型', type: 'select', options: ['粪便', '足迹链', '巢穴', '实体', '食迹', '卧迹', '毛发', '叫声', '其他'] },
          { key: 'traceCount', label: '痕迹数量', type: 'number', placeholder: '请输入痕迹数量' },
          { key: 'slope', label: '坡度', type: 'input', placeholder: '请输入坡度' },
          { key: 'slopeOrientation', label: '坡向', type: 'input', placeholder: '请输入坡向' },
          { key: 'slopePosition', label: '坡位', type: 'input', placeholder: '请输入坡位' },
          { key: 'dominantTreeSpecies', label: '优势树种', type: 'input', placeholder: '请输入优势树种' },
          { key: 'forestAge', label: '森林年龄', type: 'input', placeholder: '请输入森林年龄' },
          { key: 'perspective', label: '透视度', type: 'input', placeholder: '请输入透视度' },
          { key: 'remarks', label: '备注', type: 'input', placeholder: '请输入备注' },
          { key: 'remarkMedia', label: '备注附件', type: 'image' }
        ]
      },
      'camera': { // 对应: 红外相机
        title: '红外相机记录明细',
        fields: [
          { key: 'cameraCode', label: '相机编号', type: 'input', placeholder: '请输入相机编号', required: true },
          { key: 'fileName', label: '文件名', type: 'input', placeholder: '请输入文件名' },
          { key: 'fileType', label: '文件类型', type: 'select', options: ['图片', '视频'] },
          { key: 'shootTime', label: '拍摄时间', type: 'date' },
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'chineseName', label: '中文名', type: 'input', placeholder: '请输入中文名' },
          { key: 'scientificName', label: '学名', type: 'input', placeholder: '请输入学名' },
          { key: 'count', label: '数量', type: 'number', placeholder: '请输入数量' },
          { key: 'behaviorType', label: '行为类型', type: 'select', options: ['觅食', '休息', '移动', '繁殖/求偶', '警戒', '打斗', '其他'] },
          { key: 'isEffective', label: '是否有效', type: 'radio', options: ['是', '否'] },
          { key: 'notes', label: '备注', type: 'input', placeholder: '请输入备注' },
          { key: 'attachmentUrls', label: '附件', type: 'image' }
        ]
      }
    }
  },

  // 3. 鱼类监测表单结构
  fish: {
    baseFields: [
      { key: 'surveyCode', label: '调查活动编号', type: 'input', placeholder: '请输入编号', required: true },
      { key: 'surveyType', label: '调查类型', type: 'select', options: ['渔获物', '早期资源', '声呐', '标记重捕'] },
      { key: 'waterBody', label: '水体名称', type: 'input', placeholder: '请输入水体名称' },
      { key: 'sectionName', label: '断面/样点名称', type: 'input', placeholder: '请输入断面/样点名称' },
      { key: 'surveyDate', label: '日期', type: 'date', required: true },
      { key: 'timeStart', label: '开始时间', type: 'time' },
      { key: 'observers', label: '观测人员', type: 'input', placeholder: '请输入观测人员' },
      { key: 'gpsLon', label: '经度', type: 'input', placeholder: '请输入经度' },
      { key: 'gpsLat', label: '纬度', type: 'input', placeholder: '请输入纬度' },
      { key: 'location', label: '快捷定位', type: 'location' },
      { key: 'altitudeM', label: '海拔(m)', type: 'number', placeholder: '请输入海拔' },
      { key: 'weather', label: '天气', type: 'input', placeholder: '请输入天气' },
      { key: 'waterTempC', label: '水温(℃)', type: 'number', placeholder: '请输入水温' },
      { key: 'phValue', label: 'pH值', type: 'number', placeholder: '请输入 pH' },
      { key: 'doValue', label: '溶氧量(mg/L)', type: 'number', placeholder: '请输入溶氧量' },
      { key: 'transparencyCm', label: '透明度(cm)', type: 'number', placeholder: '请输入透明度' },
      { key: 'conductivityUsCm', label: '电导率(µs/cm)', type: 'number', placeholder: '请输入电导率' },
      { key: 'substrateType', label: '底质类型', type: 'input', placeholder: '请输入底质类型' },
      { key: 'habitatDesc', label: '生境/干扰描述', type: 'textarea', placeholder: '请输入描述' },
      { key: 'remark', label: '备注', type: 'textarea', placeholder: '请输入备注' },
      { key: 'attachmentUrls', label: '现场附件', type: 'image' }
    ],
    methodSubTables: {
      'adult_catch': {
        title: '渔获物与生物学测量（表A）',
        fields: [
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'chineseName', label: '中文名', type: 'input', placeholder: '请输入中文名' },
          { key: 'scientificName', label: '学名', type: 'input', placeholder: '请输入学名' },
          { key: 'gearMethod', label: '渔具渔法', type: 'input', placeholder: '请输入渔具渔法' },
          { key: 'count', label: '数量(尾)', type: 'number', placeholder: '请输入数量' },
          { key: 'weightTotalG', label: '总重量(g)', type: 'number', placeholder: '请输入总重量' },
          { key: 'specimenNo', label: '标本号', type: 'input', placeholder: '请输入标本号' },
          { key: 'lengthTotalMm', label: '全长(mm)', type: 'number', placeholder: '请输入全长' },
          { key: 'lengthBodyMm', label: '体长(mm)', type: 'number', placeholder: '请输入体长' },
          { key: 'weightBodyG', label: '个体体重(g)', type: 'number', placeholder: '请输入个体体重' },
          { key: 'sex', label: '性别', type: 'radio', options: ['雄', '雌', '不明'] },
          { key: 'maturityStage', label: '性腺成熟度', type: 'select', options: ['I', 'II', 'III', 'IV', 'V', 'VI'] },
          { key: 'intestineFullness', label: '肠管充塞度(0-5)', type: 'number', placeholder: '请输入充塞度' },
          { key: 'photoFile', label: '标本照片', type: 'image' },
          { key: 'dnaSampleCode', label: '分子材料编号', type: 'input', placeholder: '请输入分子材料编号' },
          { key: 'remark', label: '备注', type: 'input', placeholder: '请输入备注' },
          { key: 'remarkMedia', label: '备注附件', type: 'image' }
        ]
      },
      'early_resource': {
        title: '早期资源明细（表B）',
        fields: [
          { key: 'sectionPosition', label: '采样位点', type: 'input', placeholder: '请输入采样位点' },
          { key: 'waterLayer', label: '水层', type: 'input', placeholder: '请输入水层' },
          { key: 'waterDepthM', label: '水深(m)', type: 'number', placeholder: '请输入水深' },
          { key: 'flowVelocityMS', label: '网口流速(m/s)', type: 'number', placeholder: '请输入流速' },
          { key: 'netAngleDeg', label: '网口倾角(°)', type: 'number', placeholder: '请输入倾角' },
          { key: 'durationMin', label: '采样持续(min)', type: 'number', placeholder: '请输入采样时长' },
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'chineseName', label: '中文名', type: 'input', placeholder: '请输入中文名' },
          { key: 'scientificName', label: '学名', type: 'input', placeholder: '请输入学名' },
          { key: 'eggCount', label: '鱼卵数', type: 'number', placeholder: '请输入鱼卵数' },
          { key: 'larvaCount', label: '仔鱼数', type: 'number', placeholder: '请输入仔鱼数' },
          { key: 'juvenileCount', label: '稚鱼数', type: 'number', placeholder: '请输入稚鱼数' },
          { key: 'devStage', label: '发育期', type: 'input', placeholder: '请输入发育期描述' },
          { key: 'remark', label: '备注', type: 'input', placeholder: '请输入备注' },
          { key: 'remarkMedia', label: '备注附件', type: 'image' }
        ]
      },
      'sonar': {
        title: '声呐探测明细（表C）',
        fields: [
          { key: 'timePoint', label: '探测时间点', type: 'time' },
          { key: 'lonEnd', label: '终点经度', type: 'input', placeholder: '请输入终点经度' },
          { key: 'latEnd', label: '终点纬度', type: 'input', placeholder: '请输入终点纬度' },
          { key: 'waterDepthM', label: '水深(m)', type: 'number', placeholder: '请输入水深' },
          { key: 'detectWidthM', label: '探测宽度(m)', type: 'number', placeholder: '请输入探测宽度' },
          { key: 'fishCountEcho', label: '信号/尾数', type: 'number', placeholder: '请输入信号数' },
          { key: 'remark', label: '备注', type: 'input', placeholder: '请输入备注' },
          { key: 'remarkMedia', label: '备注附件', type: 'image' }
        ]
      },
      'mark_recap': {
        title: '标记重捕明细（表D）',
        fields: [
          { key: 'tagCode', label: '标记号/牌号', type: 'input', placeholder: '请输入标记号', required: true },
          { key: 'actionType', label: '类型', type: 'radio', options: ['放流', '回捕'] },
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'chineseName', label: '中文名', type: 'input', placeholder: '请输入中文名' },
          { key: 'scientificName', label: '学名', type: 'input', placeholder: '请输入学名' },
          { key: 'releaseCount', label: '放流数量', type: 'number', placeholder: '请输入放流数量' },
          { key: 'releaseTime', label: '放流时间', type: 'date' },
          { key: 'captureTotalCount', label: '捕捞总数', type: 'number', placeholder: '请输入捕捞总数' },
          { key: 'captureTime', label: '捕捞时间', type: 'date' },
          { key: 'recaptureMarkedCount', label: '重捕标记数量', type: 'number', placeholder: '请输入重捕数量' },
          { key: 'notes', label: '备注', type: 'input', placeholder: '请输入备注' },
          { key: 'remarkMedia', label: '备注附件', type: 'image' }
        ]
      }
    }
  },

  // 4. 两栖动物监测表单结构
  amphibian: {
    baseFields: [
      { key: 'surveyCode', label: '调查活动编号', type: 'input', placeholder: '请输入编号', required: true },
      { key: 'surveyType', label: '调查类型', type: 'select', options: ['样线法', '样方法', '栅栏陷阱', '标记重捕', '红外相机'] },
      { key: 'siteName', label: '观测样地名称', type: 'input', placeholder: '请输入样地名称' },
      { key: 'sampleCode', label: '样线/样方/陷阱编号', type: 'input', placeholder: '请输入编号' },
      { key: 'surveyDate', label: '日期', type: 'date', required: true },
      { key: 'startTime', label: '开始时间', type: 'time' },
      { key: 'endTime', label: '结束时间', type: 'time' },
      { key: 'observers', label: '观测人员', type: 'input', placeholder: '请输入观测人员' },
      { key: 'recorder', label: '记录人员', type: 'input', placeholder: '请输入记录人员' },
      { key: 'gpsStartLon', label: '起点经度', type: 'input', placeholder: '请输入起点经度' },
      { key: 'gpsStartLat', label: '起点纬度', type: 'input', placeholder: '请输入起点纬度' },
      { key: 'location', label: '快捷定位(起点)', type: 'location' },
      { key: 'gpsEndLon', label: '终点经度', type: 'input', placeholder: '请输入终点经度(样线法)' },
      { key: 'gpsEndLat', label: '终点纬度', type: 'input', placeholder: '请输入终点纬度(样线法)' },
      { key: 'altitudeM', label: '海拔(m)', type: 'number', placeholder: '请输入海拔' },
      { key: 'weather', label: '天气', type: 'input', placeholder: '请输入天气' },
      { key: 'airTempC', label: '气温(℃)', type: 'number', placeholder: '请输入气温' },
      { key: 'humidityPercent', label: '湿度(%)', type: 'number', placeholder: '请输入湿度' },
      { key: 'waterTempC', label: '水温(℃)', type: 'number', placeholder: '请输入水温' },
      { key: 'waterPh', label: 'pH值', type: 'number', placeholder: '请输入 pH' },
      { key: 'waterDepthCm', label: '水深(cm)', type: 'number', placeholder: '请输入水深' },
      { key: 'habitatType', label: '生境类型', type: 'input', placeholder: '请输入生境类型' },
      { key: 'shoreVegType', label: '岸边植被类型', type: 'input', placeholder: '请输入岸边植被类型' },
      { key: 'disturbance', label: '人为干扰', type: 'textarea', placeholder: '请输入干扰类型和程度' },
      { key: 'remark', label: '备注', type: 'textarea', placeholder: '请输入备注' },
      { key: 'attachmentUrls', label: '现场附件', type: 'image' }
    ],
    methodSubTables: {
      'general': {
        title: '常规观测明细（表A）',
        fields: [
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'speciesCn', label: '中文名', type: 'input', placeholder: '请输入中文名', required: true },
          { key: 'speciesSci', label: '学名', type: 'input', placeholder: '请输入学名' },
          { key: 'countAdult', label: '成体数量', type: 'number', placeholder: '请输入成体数量' },
          { key: 'countSubadult', label: '亚成体数量', type: 'number', placeholder: '请输入亚成体数量' },
          { key: 'countLarva', label: '幼体数量', type: 'number', placeholder: '请输入幼体数量' },
          { key: 'countTadpole', label: '蝌蚪数量', type: 'number', placeholder: '请输入蝌蚪数量' },
          { key: 'countEgg', label: '卵数量', type: 'number', placeholder: '请输入卵数量' },
          { key: 'sex', label: '性别', type: 'radio', options: ['雄', '雌', '不明'] },
          { key: 'bodyLengthCm', label: '体长(cm)', type: 'number', placeholder: '请输入体长' },
          { key: 'bodyWeightG', label: '体重(g)', type: 'number', placeholder: '请输入体重' },
          { key: 'microHabitat', label: '具体生境', type: 'input', placeholder: '请输入具体生境' },
          { key: 'behaviorType', label: '行为类型', type: 'select', options: ['觅食', '休息', '移动', '繁殖/求偶', '警戒', '其他'] },
          { key: 'notes', label: '备注', type: 'input', placeholder: '请输入备注' },
          { key: 'remarkMedia', label: '备注附件', type: 'image' }
        ]
      },
      'mark_recap': {
        title: '标记重捕明细（表B）',
        fields: [
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'speciesCn', label: '中文名', type: 'input', placeholder: '请输入中文名' },
          { key: 'speciesSci', label: '学名', type: 'input', placeholder: '请输入学名' },
          { key: 'sex', label: '性别', type: 'radio', options: ['雄', '雌', '不明'] },
          { key: 'markId', label: '标记号', type: 'input', placeholder: '请输入标记号', required: true },
          { key: 'captureType', label: '类型', type: 'radio', options: ['初捕', '重捕'] },
          { key: 'recaptureTime', label: '重捕时间', type: 'time' },
          { key: 'recapMarkId', label: '重捕-标记号', type: 'input', placeholder: '请输入重捕标记号' },
          { key: 'habitatDetail', label: '捕获生境', type: 'input', placeholder: '请输入捕获生境' },
          { key: 'notes', label: '备注', type: 'input', placeholder: '请输入备注' },
          { key: 'remarkMedia', label: '备注附件', type: 'image' }
        ]
      },
      'camera': {
        title: '红外相机明细（表C）',
        fields: [
          { key: 'cameraCode', label: '相机号', type: 'input', placeholder: '请输入相机号', required: true },
          { key: 'fileName', label: '文件名', type: 'input', placeholder: '请输入文件名' },
          { key: 'fileType', label: '文件类型', type: 'select', options: ['图片', '视频'] },
          { key: 'shootTime', label: '拍摄时间', type: 'date' },
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'chineseName', label: '中文名', type: 'input', placeholder: '请输入中文名' },
          { key: 'scientificName', label: '学名', type: 'input', placeholder: '请输入学名' },
          { key: 'count', label: '数量', type: 'number', placeholder: '请输入数量' },
          { key: 'isEffective', label: '是否有效', type: 'radio', options: ['是', '否'] },
          { key: 'notes', label: '备注', type: 'input', placeholder: '请输入备注' },
          { key: 'remarkMedia', label: '备注附件', type: 'image' },
          { key: 'attachmentUrls', label: '附件URL', type: 'image' }
        ]
      }
    }
  },

  // 5. 爬行动物监测表单结构
  reptile: {
    baseFields: [
      { key: 'surveyCode', label: '调查活动编号', type: 'input', placeholder: '请输入编号', required: true },
      { key: 'surveyType', label: '调查类型', type: 'select', options: ['样线法', '样方法', '标记重捕', '红外相机'] },
      { key: 'siteName', label: '观测样地名称', type: 'input', placeholder: '请输入样地名称' },
      { key: 'sampleCode', label: '样线/样方/陷阱编号', type: 'input', placeholder: '请输入编号' },
      { key: 'surveyDate', label: '日期', type: 'date', required: true },
      { key: 'startTime', label: '开始时间', type: 'time' },
      { key: 'endTime', label: '结束时间', type: 'time' },
      { key: 'observers', label: '观测人员', type: 'input', placeholder: '请输入观测人员' },
      { key: 'recorder', label: '记录人员', type: 'input', placeholder: '请输入记录人员' },
      { key: 'gpsStartLon', label: '起点经度', type: 'input', placeholder: '请输入起点经度' },
      { key: 'gpsStartLat', label: '起点纬度', type: 'input', placeholder: '请输入起点纬度' },
      { key: 'location', label: '快捷定位(起点)', type: 'location' },
      { key: 'gpsEndLon', label: '终点经度', type: 'input', placeholder: '请输入终点经度' },
      { key: 'gpsEndLat', label: '终点纬度', type: 'input', placeholder: '请输入终点纬度' },
      { key: 'transectLengthM', label: '样线长度(m)', type: 'number', placeholder: '请输入样线长度' },
      { key: 'transectWidthM', label: '样线宽度(m)', type: 'number', placeholder: '请输入样线宽度' },
      { key: 'altitudeM', label: '海拔(m)', type: 'number', placeholder: '请输入海拔' },
      { key: 'weather', label: '天气', type: 'input', placeholder: '请输入天气' },
      { key: 'airTempC', label: '气温(℃)', type: 'number', placeholder: '请输入气温' },
      { key: 'windLevel', label: '风力', type: 'input', placeholder: '请输入风力' },
      { key: 'disturbance', label: '人为干扰', type: 'textarea', placeholder: '请输入干扰类型和程度' },
      { key: 'waterTempC', label: '水温(℃)', type: 'number', placeholder: '请输入水温' },
      { key: 'waterPh', label: 'pH值', type: 'number', placeholder: '请输入 pH' },
      { key: 'waterDepthM', label: '水深(m)', type: 'number', placeholder: '请输入水深' },
      { key: 'shoreVeg', label: '岸边植被类型', type: 'input', placeholder: '请输入岸边植被' },
      { key: 'remark', label: '备注', type: 'textarea', placeholder: '请输入备注' },
      { key: 'attachmentUrls', label: '现场附件', type: 'image' }
    ],
    methodSubTables: {
      'general': {
        title: '常规观测明细（表A）',
        fields: [
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'speciesCn', label: '中文名', type: 'input', placeholder: '请输入中文名', required: true },
          { key: 'speciesSci', label: '学名', type: 'input', placeholder: '请输入学名' },
          { key: 'countFemale', label: '雌性数量', type: 'number', placeholder: '请输入雌性数量' },
          { key: 'countMale', label: '雄性数量', type: 'number', placeholder: '请输入雄性数量' },
          { key: 'countJuv', label: '幼体数量', type: 'number', placeholder: '请输入幼体数量' },
          { key: 'habitatType', label: '生境类型', type: 'input', placeholder: '请输入生境类型' },
          { key: 'behaviorType', label: '行为类型', type: 'select', options: ['觅食', '休息', '移动', '繁殖/求偶', '警戒', '其他'] },
          { key: 'notes', label: '备注', type: 'input', placeholder: '请输入备注' },
          { key: 'remarkMedia', label: '备注附件', type: 'image' }
        ]
      },
      'recapture': {
        title: '标记重捕明细（表B）',
        fields: [
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'speciesCn', label: '中文名', type: 'input', placeholder: '请输入中文名' },
          { key: 'speciesSci', label: '学名', type: 'input', placeholder: '请输入学名' },
          { key: 'sex', label: '性别', type: 'radio', options: ['雄', '雌', '不明'] },
          { key: 'markId', label: '标记号', type: 'input', placeholder: '请输入标记号', required: true },
          { key: 'habitatType', label: '生境类型', type: 'input', placeholder: '请输入生境类型' },
          { key: 'isRecapture', label: '是否重捕', type: 'radio', options: [{ label: '是', value: true }, { label: '否', value: false }] },
          { key: 'recapTime', label: '重捕时间', type: 'time' },
          { key: 'recapMarkId', label: '重捕-标记号', type: 'input', placeholder: '请输入重捕标记号' },
          { key: 'recapHabitat', label: '重捕-生境', type: 'input', placeholder: '请输入重捕生境' },
          { key: 'notes', label: '备注', type: 'input', placeholder: '请输入备注' },
          { key: 'remarkMedia', label: '备注附件', type: 'image' }
        ]
      },
      'camera': {
        title: '红外相机明细（表C）',
        fields: [
          { key: 'cameraCode', label: '相机号', type: 'input', placeholder: '请输入相机号', required: true },
          { key: 'fileName', label: '文件名', type: 'input', placeholder: '请输入文件名' },
          { key: 'fileType', label: '文件类型', type: 'select', options: ['图片', '视频'] },
          { key: 'shootTime', label: '拍摄时间', type: 'date' },
          { key: 'animalId', label: 'animal_ID', type: 'input', placeholder: '请输入animal_ID' },
          { key: 'chineseName', label: '中文名', type: 'input', placeholder: '请输入中文名' },
          { key: 'scientificName', label: '学名', type: 'input', placeholder: '请输入学名' },
          { key: 'count', label: '数量', type: 'number', placeholder: '请输入数量' },
          { key: 'behaviorType', label: '行为类型', type: 'select', options: ['觅食', '休息', '移动', '警戒', '其他'] },
          { key: 'isEffective', label: '是否有效', type: 'radio', options: ['是', '否'] },
          { key: 'notes', label: '备注', type: 'input', placeholder: '请输入备注' },
          { key: 'remarkMedia', label: '备注附件', type: 'image' },
          { key: 'attachmentUrls', label: '附件URL', type: 'image' }
        ]
      }
    }
  },

  // 6. 鸟巢监测：对应后端“鸟巢档案”和“单巢监测记录”
  nest: {
    baseFields: [],
    methodSubTables: {
      archive: {
        title: '鸟巢档案',
        fields: [
          { key: 'nestCode', label: '巢编号', type: 'input', placeholder: '如 ZJ-001', required: true },
          { key: 'location', label: '地点/监测点', type: 'input', placeholder: '请输入地点', required: true },
          { key: 'nestType', label: '巢类型', type: 'select', options: [{ label: '人工巢', value: '1' }, { label: '自然巢', value: '2' }] },
          { key: 'longitude', label: '经度', type: 'input', placeholder: '请输入经度' },
          { key: 'latitude', label: '纬度', type: 'input', placeholder: '请输入纬度' },
          { key: 'locationPicker', label: '快捷定位', type: 'location' },
          { key: 'supportType', label: '依托物', type: 'select', options: [
            { label: '电线杆', value: '1' }, { label: '树木', value: '2' }, { label: '铁塔', value: '3' },
            { label: '人工招引架', value: '4' }, { label: '建筑物', value: '5' }
          ] },
          { key: 'height', label: '巢距地高度（m）', type: 'number', placeholder: '请输入高度' },
          { key: 'installDate', label: '人工巢搭建日期', type: 'date' },
          { key: 'status', label: '巢况', type: 'select', options: [
            { label: '完好', value: '1' }, { label: '损毁', value: '2' }, { label: '废弃', value: '3' }
          ] },
          { key: 'firstFoundYear', label: '首次发现年度', type: 'number', placeholder: '如 2026' },
          { key: 'notes', label: '备注', type: 'textarea', placeholder: '请输入现场情况' },
          { key: 'attachmentUrls', label: '巢址照片', type: 'image' }
        ]
      },
      observation: {
        title: '单巢监测记录',
        fields: [
          { key: 'nestId', label: '所属鸟巢', type: 'select', source: 'nests', options: [], required: true },
          { key: 'monitorYear', label: '监测年度', type: 'number', placeholder: '如 2026', required: true },
          { key: 'monitorDate', label: '监测日期', type: 'date' },
          { key: 'season', label: '季节', type: 'select', options: [
            { label: '繁殖季', value: 'breeding' }, { label: '冬季', value: 'winter' }
          ] },
          { key: 'isOccupied', label: '是否营巢（占用）', type: 'select', options: [
            { label: '是', value: true }, { label: '否', value: false }
          ] },
          { key: 'species', label: '繁殖鸟种', type: 'input', placeholder: '请输入物种名称' },
          { key: 'eggCount', label: '产卵数', type: 'number', placeholder: '请输入数量' },
          { key: 'chickCount', label: '幼鸟/孵化数', type: 'number', placeholder: '请输入数量' },
          { key: 'fledgeCount', label: '出飞数', type: 'number', placeholder: '请输入数量' },
          { key: 'breedingResult', label: '繁殖结果', type: 'select', options: [
            { label: '成功', value: '1' }, { label: '失败', value: '2' }, { label: '未繁殖', value: '3' }
          ] },
          { key: 'observer', label: '监测人', type: 'input', placeholder: '请输入姓名' },
          { key: 'notes', label: '备注', type: 'textarea', placeholder: '请输入现场情况' },
          { key: 'attachmentUrls', label: '现场附件', type: 'image' }
        ]
      }
    }
  },

  // 7. 疫源疫病监测：监测站由管理端维护，App 采集巡护监测记录
  epidemic: {
    baseFields: [],
    methodSubTables: {
      record: {
        title: '疫源疫病监测记录',
        fields: [
          { key: 'stationId', label: '监测站', type: 'select', source: 'epidemicStations', options: [], required: true },
          { key: 'monitorDate', label: '监测日期', type: 'date', required: true },
          { key: 'speciesName', label: '物种名称', type: 'input', placeholder: '请输入观察到的物种' },
          { key: 'populationCount', label: '种群数量', type: 'number', placeholder: '请输入数量' },
          { key: 'longitude', label: '经度', type: 'input', placeholder: '请输入经度' },
          { key: 'latitude', label: '纬度', type: 'input', placeholder: '请输入纬度' },
          { key: 'locationPicker', label: '快捷定位', type: 'location' },
          { key: 'ecoFeatures', label: '生态特征', type: 'textarea', placeholder: '请输入栖息、生境或异常情况' },
          { key: 'monitorUser', label: '监测人', type: 'input', placeholder: '请输入姓名' },
          { key: 'patrolRoute', label: '巡护路线（观测点）', type: 'input', placeholder: '请输入路线或观测点' },
          { key: 'notes', label: '备注', type: 'textarea', placeholder: '请输入补充信息' },
          { key: 'attachmentUrls', label: '现场附件', type: 'image' }
        ]
      }
    }
  }
};
