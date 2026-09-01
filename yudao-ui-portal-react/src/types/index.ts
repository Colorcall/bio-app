export type Page =
  | "home"
  | "species"
  | "news"
  | "about"
  | "news-detail"
  | "species-detail";

export interface NewsArticle {
  id: number;
  title: string;
  summary: string; // 摘要（对应后端的summary）
  content: string; // HTML内容（对应后端的content）
  coverImage: string; // 封面图（对应后端的coverImage）
  author: string;
  publishDate: number; // 时间戳（对应后端的publishDate）
  status: number; // 状态：0-草稿 1-已发布 2-已下架
  viewCount: number;
  category: string;
  tags: string; // JSON数组字符串
  sort: number;
  createTime: number; // 时间戳
  updateTime: number; // 时间戳
  
  // 前端兼容字段
  date?: string; // 格式化后的日期
  excerpt?: string; // summary的别名
  image?: string; // coverImage的别名
}

export type SpeciesStatus = "Common" | "Rare" | "Endangered" | "Protected";

export interface Species {
  name: string;
  scientificName: string;
  image: string;
  status: SpeciesStatus;
  protectionLevel?: string;      // 保护级别（如"国家一级保护植物"）
  endangeredLevel?: string;       // 濒危级别（如"易危 (VU)"）
  habitat: string;
  population: string;
  category: string;
  description: string;
  characteristics: string[];
  diet: string;
  lifespan: string;
  conservationStatus: string;
  threats?: string[];
  funFacts?: string[];
  additionalImages?: Array<{
    url: string;
    label: string;
    type: string;
  }>;
}

export interface SpeciesData {
  birds: Species[];
  mammals: Species[];
  plants: Species[];
  insects: Species[];
  amphibians: Species[];
  fungi: Species[];
}

export interface AppState {
  currentPage: Page;
  selectedNewsId: string | null;
  selectedSpeciesId: string | null;
  activeTab: string;
  currentImageIndex: number;
  user: { name: string; email: string } | null;
  speciesFilter: "all" | "protected";
  showOnlyRareProtected: boolean;
  selectedReserveInfo: "hours" | "location" | "contact";
  newsDetailSource: "home" | "news";
  speciesDetailSource: "home" | "species";
  speciesDetailTab: string;
  newsCarouselIndex: number;
  newsCurrentPage: number;
  speciesCurrentPage: {
    birds: number;
    mammals: number;
    plants: number;
    insects: number;
    amphibians: number;
    fungi: number;
  };
  searchQuery: string;
}
