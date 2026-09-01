/**
 * 网站配置服务
 * 获取后台配置的网站信息
 */

import { NEWS_API_BASE_URL } from './config';
import { getTenantId } from '../utils/tenant';

export interface CarouselImage {
  imageUrl: string;
  title?: string;
  subtitle?: string;
}

export interface WebsiteConfig {
  id?: number;
  websiteName: string;
  websiteLogo?: string;
  websiteDescription?: string;
  bannerTitle?: string;
  bannerSubtitle?: string;
  reserveIntro?: string;
  reserveAddress?: string;
  reserveInfoBackgroundImage?: string;
  aboutContent?: string;
  aboutSubtitle?: string;
  aboutPageHeroImage?: string;
  mission?: string;
  vision?: string;
  coreValues?: string;
  establishmentYear?: string;
  footerIntro?: string;
  contactEmail?: string;
  contactPhone?: string;
  openHours?: string;
  copyrightText?: string;
  
  // 首页统计卡片配置
  statCard1Title?: string;
  statCard1Description?: string;
  statCard1Icon?: string;
  statCard1IconColor?: string;
  statCard1Image?: string;
  
  statCard2Title?: string;
  statCard2Description?: string;
  statCard2Icon?: string;
  statCard2IconColor?: string;
  statCard2Image?: string;
  
  statCard3Title?: string;
  statCard3Description?: string;
  statCard3Icon?: string;
  statCard3IconColor?: string;
  statCard3Image?: string;
  
  statCard4Title?: string;
  statCard4Description?: string;
  statCard4Icon?: string;
  statCard4IconColor?: string;
  statCard4Image?: string;
}

export interface CarouselImage {
  id: number;
  type: string;
  description?: string;
  imageUrl: string;
  linkUrl?: string;
  status: number;
  sort: number;
}

// 默认配置（当API失败时使用）
const DEFAULT_CONFIG: WebsiteConfig = {
  websiteName: '荒野生物多样性保护区',
  websiteLogo: '',
  websiteDescription: '致力于生物多样性保护与研究',
  bannerTitle: '保护自然多样性，珍爱每一个物种',
  bannerSubtitle: '探索我们受保护荒野区域的丰富生物多样性，这里是数百种植物、动物和昆虫的家园。',
  reserveIntro: '荒野生物多样性保护区成立于1985年，是一个致力于保护本地物种及其栖息地的自然保护区。',
  reserveAddress: '荒野保护区，生态保护中心\n123 Nature Way, Wilderness County',
  aboutContent: '荒野国家级自然保护区致力于保护和维护我们地区独特的生物多样性。我们的保护区覆盖5,000多公顷的原始栖息地，为2,847多种物种提供庇护所。',
  aboutSubtitle: '国家级自然保护区 - 信息与访客指南',
  mission: '紧跟“保护优先、科学管理、合理利用、持续发展”的原则，致力于打造国一流的湿地生态保护区。',
  vision: '测试我们的使命是通过科学研究、栖息地保护和公众教育来保护生物多样性。我们的愿景是创建一个人与自然和谐共存的世界。',
  coreValues: '保护、科学卓越、环境管理、公众教育和社区参与。',
  establishmentYear: '1985',
  footerIntro: '致力于保护生物多样性，为后代激发保护意识。',
  contactEmail: 'info@wildernessreserve.org',
  contactPhone: '(555) 123-4567',
  openHours: '每日开放：上午8点 - 下午6点',
  copyrightText: ' 2025 荒野生物多样性保护区。保留所有权利。'
};

/**
 * 获取网站配置
 */
export const getWebsiteConfig = async (): Promise<WebsiteConfig> => {
  try {
    const tenantId = getTenantId(); // 动态获取租户ID
    const response = await fetch(`${NEWS_API_BASE_URL}/website-config/portal/get`, {
      method: 'GET',
      headers: {
        'Content-Type': 'application/json',
        'tenant-id': tenantId,
      },
    });

    if (!response.ok) {
      return DEFAULT_CONFIG;
    }

    const result = await response.json();
    
    if (result.code === 0 && result.data) {
      return result.data;
    }

    return DEFAULT_CONFIG;
  } catch (error) {
    console.error('Error fetching website config:', error);
    return DEFAULT_CONFIG;
  }
};

/**
 * 获取轮播图列表
 */
export const getCarouselImages = async (type: string = 'banner'): Promise<CarouselImage[]> => {
  try {
    const tenantId = getTenantId();
    const response = await fetch(`${NEWS_API_BASE_URL}/carousel/portal/list?type=${type}`, {
      method: 'GET',
      headers: {
        'Content-Type': 'application/json',
        'tenant-id': tenantId,
      },
    });

    if (!response.ok) {
      return [];
    }

    const result = await response.json();
    
    if (result.code === 0 && result.data) {
      return result.data;
    }

    return [];
  } catch (error) {
    console.error('Error fetching carousel images:', error);
    return [];
  }
};
