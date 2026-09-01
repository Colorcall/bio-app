/**
 * 网站配置 Hook
 * 用于加载和管理网站配置
 */

import { useState, useEffect } from 'react';
import { getWebsiteConfig, WebsiteConfig } from '../services/websiteConfigService';

export const useWebsiteConfig = () => {
  const [config, setConfig] = useState<WebsiteConfig | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<Error | null>(null);

  useEffect(() => {
    const fetchConfig = async () => {
      try {
        setLoading(true);
        const data = await getWebsiteConfig();
        setConfig(data);
        setLoading(false);
      } catch (err) {
        setError(err as Error);
        console.error('Failed to load website config:', err);
      } finally {
        setLoading(false);
      }
    };

    fetchConfig();
  }, []);

  return { config, loading, error };
};
