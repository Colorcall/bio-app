/**
 * 物种数据服务层
 * 
 * 对接Portal API获取真实物种数据
 */

import { Species, SpeciesData } from "../types";
import { API_BASE_URL, API_ENDPOINTS, getImageUrl } from "./config";
import { requestJSON } from "../utils/request";

/**
 * 转换后端物种数据为前端格式
 * 处理图片URL（支持逗号分隔的多图）
 */
const transformSpecies = (backendSpecies: any): Species => {
  let mainImage = backendSpecies.image || '';
  let additionalImages = backendSpecies.additionalImages || [];

  // 处理逗号分隔的图片字符串
  let allImages: string[] = [];

  if (mainImage && typeof mainImage === 'string') {
    if (mainImage.includes(',')) {
      // 如果是CSV格式，分割并取第一张作为主图
      allImages = mainImage.split(',').map((img: string) => img.trim()).filter(Boolean);
      mainImage = allImages[0] || '';
    } else {
      allImages = [mainImage];
    }
  }

  // 规范化主图URL
  mainImage = getImageUrl(mainImage);

  // 如果没有额外的图片数据，但主图字段包含多张图片，自动生成相册数据
  if ((!additionalImages || additionalImages.length === 0) && allImages.length > 1) {
    additionalImages = allImages.map((img: string, index: number) => ({
      url: getImageUrl(img),
      label: index === 0 ? '外观' : '细节',
      type: 'image'
    }));
  } else if (additionalImages && additionalImages.length > 0) {
    // 规范化现有相册图片的URL
    additionalImages = additionalImages.map((img: any) => ({
      ...img,
      url: getImageUrl(img.url)
    }));
  }

  return {
    ...backendSpecies,
    image: mainImage,
    additionalImages: additionalImages
  };
};

/**
 * 获取推荐物种（首页展示）
 */
export const getFeaturedSpecies = async (limit: number = 6): Promise<Species[]> => {
  const url = `${API_BASE_URL}${API_ENDPOINTS.species.featured}?limit=${limit}`;
  const data = await requestJSON<{ list: Species[]; total: number }>(url);
  return (data.list || []).map(transformSpecies);
};

/**
 * 根据分类获取物种列表（分页）
 */
export const getSpeciesByCategory = async (
  category: keyof SpeciesData,
  pageNo: number = 1,
  pageSize: number = 20
): Promise<{ list: Species[]; total: number }> => {
  const url = `${API_BASE_URL}${API_ENDPOINTS.species.byCategory}?category=${category}&pageNo=${pageNo}&pageSize=${pageSize}`;
  const data = await requestJSON<{ list: Species[]; total: number }>(url);
  return {
    list: (data.list || []).map(transformSpecies),
    total: data.total
  };
};

/**
 * 获取物种详情
 */
export const getSpeciesDetail = async (
  id: number,
  type: string
): Promise<Species> => {
  const url = `${API_BASE_URL}${API_ENDPOINTS.species.detail(id, type)}`;
  const data = await requestJSON<Species>(url);
  return transformSpecies(data);
};

/**
 * 分页查询物种（支持type和关键词筛选）
 */
export const getSpeciesPage = async (params: {
  pageNo: number;
  pageSize: number;
  type?: "animal" | "plant" | "fungi";
  keyword?: string;
  protectedOnly?: boolean;
}): Promise<{ list: Species[]; total: number }> => {
  const queryParams = new URLSearchParams({
    pageNo: params.pageNo.toString(),
    pageSize: params.pageSize.toString(),
  });

  if (params.type) queryParams.append("type", params.type);
  if (params.keyword) queryParams.append("keyword", params.keyword);
  if (params.protectedOnly) queryParams.append("protectedOnly", "true");

  const url = `${API_BASE_URL}${API_ENDPOINTS.species.page}?${queryParams}`;
  const data = await requestJSON<{ list: Species[]; total: number }>(url);
  return {
    list: (data.list || []).map(transformSpecies),
    total: data.total
  };
};

/**
 * 搜索物种（通过关键词）
 */
export const searchSpecies = async (
  keyword: string,
  pageNo: number = 1,
  pageSize: number = 20
): Promise<{ list: Species[]; total: number }> => {
  return getSpeciesPage({
    pageNo,
    pageSize,
    keyword,
  });
};

/**
 * 获取所有物种数据（所有分类的全部数据）
 * 加载数据库中的所有数据以确保包含所有保护物种
 */
export const getAllSpecies = async (): Promise<SpeciesData> => {
  const categories: (keyof SpeciesData)[] = [
    "birds",
    "mammals",
    "plants",
    "insects",
    "amphibians",
    "fungi",
  ];

  // 为每个category加载所有数据（分页请求，因为后端限制pageSize<=100）
  const categoryDataPromises = categories.map(async (category) => {
    const pageSize = 100;
    const allData: any[] = [];

    // 第一次请求获取总数
    const firstPage = await getSpeciesByCategory(category, 1, pageSize).catch(() => ({ list: [], total: 0 }));
    allData.push(...firstPage.list);

    const total = firstPage.total || 0;
    const totalPages = Math.ceil(total / pageSize);

    // 如果有多页，并发请求剩余页
    if (totalPages > 1) {
      const remainingPages = [];
      for (let page = 2; page <= totalPages; page++) {
        remainingPages.push(
          getSpeciesByCategory(category, page, pageSize).catch(() => ({ list: [], total: 0 }))
        );
      }
      const remainingResults = await Promise.all(remainingPages);
      remainingResults.forEach(result => allData.push(...result.list));
    }

    return allData;
  });

  const results = await Promise.all(categoryDataPromises);

  const speciesData: SpeciesData = {
    birds: results[0],
    mammals: results[1],
    plants: results[2],
    insects: results[3],
    amphibians: results[4],
    fungi: results[5],
  };

  return speciesData;
};

/**
 * 筛选珍稀/受保护物种
 */
export const filterRareProtected = (speciesList: Species[]): Species[] => {
  return speciesList.filter(
    (species) =>
      species.status === "Rare" ||
      species.status === "Endangered" ||
      species.status === "Protected"
  );
};
