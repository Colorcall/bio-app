/**
 * 新闻数据 Hook
 * 
 * 封装新闻数据的获取逻辑，提供统一的数据访问接口
 */

import { useState, useEffect } from "react";
import { NewsArticle } from "../types";
import * as newsService from "../services/newsService";

/**
 * 获取所有新闻
 */
export const useAllNews = () => {
  const [news, setNews] = useState<NewsArticle[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchNews = async () => {
      try {
        setLoading(true);
        const data = await newsService.getAllNews();
        setNews(data);
        setError(null);
      } catch (err) {
        setError(err instanceof Error ? err.message : "Failed to load news");
      } finally {
        setLoading(false);
      }
    };

    fetchNews();
  }, []);

  return { news, loading, error };
};

/**
 * 获取单个新闻详情
 */
export const useNewsById = (id: string | null) => {
  const [news, setNews] = useState<NewsArticle | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!id) {
      setNews(null);
      setLoading(false);
      return;
    }

    const fetchNews = async () => {
      try {
        setLoading(true);
        const data = await newsService.getNewsById(id);
        setNews(data);
        setError(null);
      } catch (err) {
        setError(
          err instanceof Error ? err.message : "Failed to load news detail"
        );
      } finally {
        setLoading(false);
      }
    };

    fetchNews();
  }, [id]);

  return { news, loading, error };
};

/**
 * 分页获取新闻
 */
export const useNewsPaginated = (page: number, pageSize: number = 6) => {
  const [news, setNews] = useState<NewsArticle[]>([]);
  const [total, setTotal] = useState(0);
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchNews = async () => {
      try {
        setLoading(true);
        const data = await newsService.getNewsPaginated(page, pageSize);
        setNews(data.news);
        setTotal(data.total);
        setHasMore(data.hasMore);
        setError(null);
      } catch (err) {
        setError(err instanceof Error ? err.message : "Failed to load news");
      } finally {
        setLoading(false);
      }
    };

    fetchNews();
  }, [page, pageSize]);

  return { news, total, hasMore, loading, error };
};
