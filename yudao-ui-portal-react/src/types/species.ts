// 简化的物种类型定义 - 对应Bio模块字段
export type SpeciesStatus = "Common" | "Rare" | "Endangered" | "Protected";

export interface Species {
  // Bio模块直接字段
  id: number;                        // animal_id 或 plant_id
  name: string;                      // chinese_name 中文名
  scientificName: string;            // species_name_latin 学名
  alias?: string;                    // alias 别名
  image: string;                     // appearance_image_url / image_url
  status: SpeciesStatus;             // 根据 protection_level 和 endangered_level 转换
  category: string;                  // 从分类表获取：鸟类/哺乳动物/植物等
  
  // 详细信息
  morphology?: string;               // morphology 形态描述
  habitat?: string;                  // habitat 栖息地
  distributionDescription?: string;  // distribution_description 分布描述
  usageInfo?: string;                // usage_info 用途信息
  protectionLevel?: string;          // protection_level 保护等级
  endangeredLevel?: string;          // endangered_level 濒危等级
  notes?: string;                    // notes 备注
  
  // 生物分类信息
  kingdom?: string;                  // 界
  phylum?: string;                   // 门
  clazz?: string;                    // 纲
  orderName?: string;                // 目
  family?: string;                   // 科
  genus?: string;                    // 属
  
  // 图片（可选，根据物种类型不同）
  additionalImages?: {
    [key: string]: string;           // 动物：head, body, habitat等；植物：leaf, flower, fruit等
  };
}

export interface SpeciesData {
  birds: Species[];
  mammals: Species[];
  plants: Species[];
  insects: Species[];
  amphibians: Species[];
  fungi: Species[];  // 真菌
}

// API响应类型
export interface SpeciesListResponse {
  code: number;
  data: {
    list: Species[];
    total: number;
  };
  msg: string;
}

export interface SpeciesDetailResponse {
  code: number;
  data: Species;
  msg: string;
}
