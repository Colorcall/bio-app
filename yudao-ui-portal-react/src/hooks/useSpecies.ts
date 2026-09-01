/**
 * 物种数据 Hook
 * 
 * 封装物种数据的获取逻辑，提供统一的数据访问接口
 */

import { useState, useEffect } from "react";
import { Species, SpeciesData } from "../types";
import * as speciesService from "../services/speciesService";

/**
 * 获取所有物种数据
 */
export const useAllSpecies = () => {
  const [species, setSpecies] = useState<SpeciesData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchSpecies = async () => {
      try {
        setLoading(true);
        const data = await speciesService.getAllSpecies();
        setSpecies(data);
        setError(null);
      } catch (err) {
        setError(
          err instanceof Error ? err.message : "Failed to load species"
        );
      } finally {
        setLoading(false);
      }
    };

    fetchSpecies();
  }, []);

  return { species, loading, error };
};

/**
 * 根据分类获取物种
 */
export const useSpeciesByCategory = (category: keyof SpeciesData) => {
  const [species, setSpecies] = useState<Species[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchSpecies = async () => {
      try {
        setLoading(true);
        const data = await speciesService.getSpeciesByCategory(category);
        setSpecies(data);
        setError(null);
      } catch (err) {
        setError(
          err instanceof Error ? err.message : "Failed to load species"
        );
      } finally {
        setLoading(false);
      }
    };

    fetchSpecies();
  }, [category]);

  return { species, loading, error };
};

/**
 * 分页获取特定分类的物种
 */
export const useSpeciesPaginated = (
  category: keyof SpeciesData,
  page: number,
  pageSize: number = 6
) => {
  const [species, setSpecies] = useState<Species[]>([]);
  const [total, setTotal] = useState(0);
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchSpecies = async () => {
      try {
        setLoading(true);
        const data = await speciesService.getSpeciesPaginated(
          category,
          page,
          pageSize
        );
        setSpecies(data.species);
        setTotal(data.total);
        setHasMore(data.hasMore);
        setError(null);
      } catch (err) {
        setError(
          err instanceof Error ? err.message : "Failed to load species"
        );
      } finally {
        setLoading(false);
      }
    };

    fetchSpecies();
  }, [category, page, pageSize]);

  return { species, total, hasMore, loading, error };
};
