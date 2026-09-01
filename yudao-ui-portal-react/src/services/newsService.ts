/**
 * 新闻数据服务层
 * 
 * 对接后端新闻管理API
 */

import { NEWS_API_BASE_URL, USE_MOCK_DATA, API_BASE_URL, API_ENDPOINTS, getImageUrl } from './config';
import { newsArticles } from "../data/newsData";
import type { NewsArticle } from "../types";
import { request, requestJSON } from '../utils/request';

// 后端API响应格式
interface ApiResponse<T> {
  code: number;
  data: T;
  msg: string;
}

/**
 * 格式化时间戳为日期字符串
 */
const formatDate = (timestamp: number): string => {
  const date = new Date(timestamp);
  return date.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' });
};

/**
 * 转换后端数据为前端格式
 */
const transformNewsArticle = (backendNews: any): NewsArticle => {
  return {
    ...backendNews,
    date: formatDate(backendNews.publishDate || backendNews.createTime),
    excerpt: backendNews.summary,
    image: getImageUrl(backendNews.coverImage),
  };
};

/**
 * 获取所有新闻列表（已发布）
 */
export const getAllNews = async (): Promise<NewsArticle[]> => {
  if (USE_MOCK_DATA) {
    // 模拟网络延迟
    await new Promise((resolve) => setTimeout(resolve, 100));
    return newsArticles;
  }

  try {
    const response = await request(`${NEWS_API_BASE_URL}/news/portal/list`, {
      method: 'GET',
    });
    
    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }
    
    const result: ApiResponse<NewsArticle[]> = await response.json();
    
    if (result.code !== 0) {
      throw new Error(result.msg || '获取新闻列表失败');
    }
    
    // 转换数据并按发布时间倒序排序（最新的在前）
    const newsList = (result.data || []).map(transformNewsArticle);
    return newsList.sort((a, b) => b.publishDate - a.publishDate);
  } catch (error) {
    console.error('Failed to fetch news:', error);
    throw error;
  }
};

/**
 * 根据ID获取新闻详情（并增加浏览量）
 */
export const getNewsById = async (id: string): Promise<NewsArticle | null> => {
  if (USE_MOCK_DATA) {
    await new Promise((resolve) => setTimeout(resolve, 100));
    return newsArticles.find((news) => news.id === parseInt(id)) || null;
  }

  try {
    const response = await request(`${NEWS_API_BASE_URL}/news/portal/get/${id}`, {
      method: 'GET',
    });
    
    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }
    
    const result: ApiResponse<NewsArticle> = await response.json();
    
    if (result.code !== 0 || !result.data) {
      return null;
    }
    
    return transformNewsArticle(result.data);
  } catch (error) {
    console.error('Failed to fetch news detail:', error);
    return null;
  }
};

/**
 * 根据分类筛选新闻
 */
export const getNewsByCategory = async (
  category: string
): Promise<NewsArticle[]> => {
  if (USE_MOCK_DATA) {
    await new Promise((resolve) => setTimeout(resolve, 100));
    return newsArticles.filter((news) => news.category === category);
  }

  try {
    const response = await request(
      `${NEWS_API_BASE_URL}/news/portal/by-category?category=${encodeURIComponent(category)}`,
      {
        method: 'GET',
      }
    );
    
    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }
    
    const result: ApiResponse<NewsArticle[]> = await response.json();
    
    if (result.code !== 0) {
      throw new Error(result.msg || '获取分类新闻失败');
    }
    
    // 转换数据并按发布时间倒序排序（最新的在前）
    const newsList = (result.data || []).map(transformNewsArticle);
    return newsList.sort((a, b) => b.publishDate - a.publishDate);
  } catch (error) {
    console.error('Failed to fetch news by category:', error);
    throw error;
  }
};

/**
 * 搜索新闻（前端实现）
 */
export const searchNews = async (query: string): Promise<NewsArticle[]> => {
  // 获取所有新闻并在前端搜索
  const allNews = await getAllNews();
  
  if (!query || query.trim() === '') {
    return allNews;
  }
  
  const lowerQuery = query.toLowerCase();
  return allNews.filter(
    (news) =>
      news.title.toLowerCase().includes(lowerQuery) ||
      (news.summary && news.summary.toLowerCase().includes(lowerQuery)) ||
      (news.content && news.content.toLowerCase().includes(lowerQuery)) ||
      (news.category && news.category.toLowerCase().includes(lowerQuery))
  );
};

/**
 * 获取最新新闻（首页展示用）
 */
export const getLatestNews = async (limit: number = 6): Promise<NewsArticle[]> => {
  if (USE_MOCK_DATA) {
    await new Promise((resolve) => setTimeout(resolve, 100));
    return newsArticles.slice(0, limit);
  }

  try {
    const response = await request(
      `${NEWS_API_BASE_URL}/news/portal/latest?limit=${limit}`,
      {
        method: 'GET',
      }
    );
    
    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }
    
    const result: ApiResponse<NewsArticle[]> = await response.json();
    
    if (result.code !== 0) {
      throw new Error(result.msg || '获取最新新闻失败');
    }
    
    // 转换数据并按发布时间倒序排序（最新的在前）
    const newsList = (result.data || []).map(transformNewsArticle);
    return newsList.sort((a, b) => b.publishDate - a.publishDate);
  } catch (error) {
    console.error('Failed to fetch latest news:', error);
    throw error;
  }
};

/**
 * 分页获取新闻（保留兼容性）
 */
export const getNewsPaginated = async (
  page: number,
  pageSize: number = 6
): Promise<{ news: NewsArticle[]; total: number; hasMore: boolean }> => {
  if (USE_MOCK_DATA) {
    await new Promise((resolve) => setTimeout(resolve, 100));
    const start = (page - 1) * pageSize;
    const end = start + pageSize;
    const paginatedNews = newsArticles.slice(start, end);

    return {
      news: paginatedNews,
      total: newsArticles.length,
      hasMore: end < newsArticles.length,
    };
  }

  // 使用getAllNews并在前端分页
  const allNews = await getAllNews();
  const start = (page - 1) * pageSize;
  const end = start + pageSize;
  const paginatedNews = allNews.slice(start, end);
  
  return {
    news: paginatedNews,
    total: allNews.length,
    hasMore: end < allNews.length,
  };
};
