import { Button } from "./ui/button";
import { Badge } from "./ui/badge";
import { Card, CardContent } from "./ui/card";
import { ImageWithFallback } from "./figma/ImageWithFallback";
import { Separator } from "./ui/separator";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "./ui/dropdown-menu";
import { Input } from "./ui/input";
import {
  ArrowLeft,
  Image as ImageIcon,
  LogIn,
  UserCircle,
  LogOut,
  Leaf,
  ChevronDown,
  Search,
  X,
} from "lucide-react";
import { Swiper, SwiperSlide } from 'swiper/react';
import { Navigation, Pagination, Autoplay } from 'swiper/modules';
import 'swiper/css';
import 'swiper/css/navigation';
import 'swiper/css/pagination';

interface SpeciesDetailPageProps {
  species: {
    // 基本信息 (Basic Information)
    name: string; // 俗名 (Common Name)
    scientificName: string; // 科/亚科 (Family/Subfamily)
    genus?: string; // 属名 (Genus)
    alias?: string; // 别名 (Alias - for fungi)
    category: string; // 门类归档 (Category)
    status: "Common" | "Rare" | "Endangered" | "Protected"; // 濒危等级 (Endangered Level)
    protectionLevel?: string; // 保护级别 (Protection Level)
    
    // Taxonomy details
    kingdom?: string; // 界
    phylum?: string; // 门
    class?: string; // 纲
    order?: string; // 目
    family?: string; // 科
    
    // 详细特征 (Detailed Features)
    morphologicalCharacteristics?: string[]; // 形态特征
    habitatCharacteristics?: string; // 生境特征
    distribution?: string; // 分布
    uses?: string; // 用途
    description?: string; // 物种简介
    
    // 图片信息 (Image Information)
    image: string;
    additionalImages?: Array<{
      url: string;
      label: string;
      type: string;
    }>;
    
    // Legacy fields for backward compatibility
    characteristics?: string[];
    habitat?: string;
    population?: string;
    diet?: string;
    lifespan?: string;
    conservationStatus?: string;
    threats?: string[];
    funFacts?: string[];
  };
  onBack: () => void;
  onNavigate: (page: "home" | "species" | "news" | "about") => void;
  user: { name: string; email: string } | null;
  onAuthClick: () => void;
  onLogout: () => void;
  onSpeciesFilterChange?: (filter: "all" | "protected") => void;
  searchQuery?: string;
  onSearchChange?: (query: string) => void;
  websiteConfig?: {
    websiteName?: string;
    websiteLogo?: string;
  } | null;
}

const statusColors = {
  Common: "bg-green-100 text-green-800 border-green-200",
  Rare: "bg-blue-100 text-blue-800 border-blue-200",
  Endangered: "bg-red-100 text-red-800 border-red-200",
  Protected: "bg-amber-100 text-amber-800 border-amber-200",
};

const statusLabels = {
  Common: "常见",
  Rare: "稀有",
  Endangered: "濒危",
  Protected: "受保护",
};

// 植物保护级别映射
const plantProtectionLevelLabels: Record<string, string> = {
  "0": "国家一级保护野生植物",
  "1": "国家二级保护野生植物",
  "2": "地方重点保护/非保护植物",
  "3": "三有保护动物",
  "4": "非保护动物",
};

// 动物保护级别映射
const animalProtectionLevelLabels: Record<string, string> = {
  "0": "一级保护野生动物",
  "1": "二级保护野生动物",
  "2": "地方重点保护野生动物",
  "3": "三有保护动物",
  "4": "非保护动物",
};

// 真菌保护级别映射
const fungiProtectionLevelLabels: Record<string, string> = {
  "0": "国家一级保护",
  "1": "国家二级保护",
  "2": "地方重点保护/非保护",
  "3": "三有保护",
  "4": "非保护",
};

// 濒危等级映射（三种类型通用）
const endangeredLevelLabels: Record<string, string> = {
  "0": "灭绝 (EX)",
  "1": "野生灭绝 (EW)",
  "2": "极危 (CR)",
  "3": "濒危 (EN)",
  "4": "易危 (VU)",
  "5": "近危 (NT)",
  "6": "无危 (LC)",
};

// 根据物种类型获取保护级别中文描述
const getProtectionLevelLabel = (level: string | undefined, category: string): string => {
  if (!level) return "";
  const categoryLower = category?.toLowerCase() || "";
  if (categoryLower === "plants" || categoryLower === "plant") {
    return plantProtectionLevelLabels[level] || level;
  } else if (categoryLower === "fungi") {
    return fungiProtectionLevelLabels[level] || level;
  } else {
    // 动物（包括birds, mammals, insects, amphibians等）
    return animalProtectionLevelLabels[level] || level;
  }
};

// 获取濒危级别中文描述
const getEndangeredLevelLabel = (level: string | undefined): string => {
  if (!level) return "";
  return endangeredLevelLabels[level] || level;
};

export function SpeciesDetailPage({ species, onBack, onNavigate, user, onAuthClick, onLogout, onSpeciesFilterChange, searchQuery, onSearchChange, websiteConfig }: SpeciesDetailPageProps) {
  const morphologicalChars = species.morphologicalCharacteristics || species.characteristics || [];
  const descriptionText = species.description || morphologicalChars.join('; ');
  
  // 调试日志
  console.log('=== SpeciesDetailPage 调试 ===');
  console.log('species对象:', species);
  console.log('additionalImages:', species.additionalImages);
  console.log('additionalImages存在?', !!species.additionalImages);
  console.log('additionalImages长度:', species.additionalImages?.length);

  return (
    <div className="min-h-screen bg-gray-50">
      {/* Navigation */}
      <nav className="border-b border-[#637951]/20 bg-[#E7E5DF] backdrop-blur-sm sticky top-0 z-50 shadow-sm">
        <div className="container mx-auto px-4 py-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              {websiteConfig?.websiteLogo ? (
                <img src={websiteConfig.websiteLogo} alt="Logo" className="w-8 h-8 object-contain" />
              ) : (
                <Leaf className="w-8 h-8 text-[#637951]" />
              )}
              <span className="text-[#637951]">
                {websiteConfig?.websiteName || '荒野生物多样性保护区'}
              </span>
            </div>
            <div className="flex items-center gap-6">
              <button
                onClick={() => onNavigate("home")}
                className="text-sm hover:text-[#637951] transition-colors text-gray-700"
              >
                首页
              </button>
              
              {/* Species Dropdown */}
              <DropdownMenu>
                <DropdownMenuTrigger className="text-sm hover:text-[#637951] transition-colors flex items-center gap-1 text-[#637951]">
                  物种
                  <ChevronDown className="w-3 h-3" />
                </DropdownMenuTrigger>
                <DropdownMenuContent>
                  <DropdownMenuItem onClick={() => {
                    onSpeciesFilterChange?.("protected");
                    onNavigate("species");
                  }}>
                    保护物种
                  </DropdownMenuItem>
                  <DropdownMenuItem onClick={() => {
                    onSpeciesFilterChange?.("all");
                    onNavigate("species");
                  }}>
                    全部物种
                  </DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>
              
              <button
                onClick={() => onNavigate("news")}
                className="text-sm hover:text-[#637951] transition-colors text-gray-700"
              >
                新闻
              </button>
              <button
                onClick={() => onNavigate("about")}
                className="text-sm hover:text-[#637951] transition-colors text-gray-700"
              >
                关于
              </button>
              
              {/* Search Section */}
              <div className="ml-4 pl-4 border-l border-gray-300 flex items-center gap-2">
                <div className="relative">
                  <Search className="w-4 h-4 absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-500" />
                  <Input
                    type="text"
                    placeholder="搜索物种..."
                    value={searchQuery}
                    onChange={(e) => onSearchChange?.(e.target.value)}
                    className="pl-9 pr-9 py-1.5 w-64 bg-white border-gray-300 text-sm focus:border-[#637951] focus:ring-[#637951]"
                  />
                  {searchQuery && (
                    <button
                      onClick={() => onSearchChange?.("")}
                      className="absolute right-3 top-1/2 transform -translate-y-1/2 text-gray-400 hover:text-gray-600"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  )}
                </div>
              </div>
            </div>
          </div>
        </div>
      </nav>

      {/* Page Header with Back Button */}
      <div className="bg-white border-b">
        <div className="container mx-auto px-4 py-4">
          <Button variant="ghost" onClick={onBack} className="-ml-2">
            <ArrowLeft className="w-4 h-4 mr-2" />
            返回物种列表
          </Button>
        </div>
      </div>

      {/* Main Content */}
      <div className="container mx-auto px-4 py-8 max-w-6xl">
        <div className="bg-white rounded-lg shadow-sm p-8 md:p-12">
          {/* Header */}
          <div className="mb-8">
            <p className="text-blue-600 text-sm tracking-wider mb-4">物种档案</p>
            
            <div className="flex justify-between items-start mb-4">
              <div>
                <h1 className="mb-2 text-4xl">{species.name}</h1>
                <p className="text-muted-foreground italic text-xl">{species.scientificName}</p>
              </div>
              {(species.protectionLevel || species.endangeredLevel) && (
                <div className="text-right space-y-2">
                  {species.protectionLevel && (
                    <div>
                      <p className="text-sm text-muted-foreground mb-1">保护级别</p>
                      <Badge variant="outline" className="bg-red-50 text-red-700 border-red-200">
                        {getProtectionLevelLabel(species.protectionLevel, species.category)}
                      </Badge>
                    </div>
                  )}
                  {species.endangeredLevel && (
                    <div>
                      <p className="text-sm text-muted-foreground mb-1">濒危级别</p>
                      <Badge variant="outline" className="bg-orange-50 text-orange-700 border-orange-200">
                        {getEndangeredLevelLabel(species.endangeredLevel)}
                      </Badge>
                    </div>
                  )}
                </div>
              )}
            </div>

            {/* Taxonomy Badges */}
            <div className="flex flex-wrap gap-3 mt-6">
              {species.phylum && (
                <div className="flex items-center gap-2 text-sm">
                  <span className="text-muted-foreground">门</span>
                  <span className="px-3 py-1 bg-gray-100 rounded">{species.phylum}</span>
                </div>
              )}
              {species.class && (
                <div className="flex items-center gap-2 text-sm">
                  <span className="text-muted-foreground">纲</span>
                  <span className="px-3 py-1 bg-gray-100 rounded">{species.class}</span>
                </div>
              )}
              {species.order && (
                <div className="flex items-center gap-2 text-sm">
                  <span className="text-muted-foreground">目</span>
                  <span className="px-3 py-1 bg-gray-100 rounded">{species.order}</span>
                </div>
              )}
              {species.family && (
                <div className="flex items-center gap-2 text-sm">
                  <span className="text-muted-foreground">科</span>
                  <span className="px-3 py-1 bg-gray-100 rounded">{species.family}</span>
                </div>
              )}
              {species.genus && (
                <div className="flex items-center gap-2 text-sm">
                  <span className="text-muted-foreground">属</span>
                  <span className="px-3 py-1 bg-gray-100 rounded italic">{species.genus}</span>
                </div>
              )}
            </div>

          </div>

          <Separator className="my-8" />

          {/* Main Image */}
          <div className="mb-8">
            <div className="aspect-video bg-gray-100 rounded-lg overflow-hidden flex items-center justify-center">
              {species.image ? (
                <ImageWithFallback
                  src={species.image}
                  alt={species.name}
                  className="w-full h-full object-cover"
                />
              ) : (
                <div className="text-center text-gray-400">
                  <ImageIcon className="w-16 h-16 mx-auto mb-2 opacity-50" />
                  <p>暂无图片</p>
                </div>
              )}
            </div>
          </div>


          {/* Basic Information - 基本信息 */}
          <div className="mb-10">
            <h2 className="text-xl font-semibold mb-4 pb-2 border-b-2 border-gray-200">基本信息</h2>
            <div className="grid grid-cols-2 md:grid-cols-5 gap-6">
              <div>
                <p className="text-sm text-muted-foreground mb-2">门</p>
                <p>{species.phylum || '暂无'}</p>
              </div>
              <div>
                <p className="text-sm text-muted-foreground mb-2">纲</p>
                <p>{species.class || '暂无'}</p>
              </div>
              <div>
                <p className="text-sm text-muted-foreground mb-2">目</p>
                <p>{species.order || '暂无'}</p>
              </div>
              <div>
                <p className="text-sm text-muted-foreground mb-2">科</p>
                <p>{species.family || '暂无'}</p>
              </div>
              <div>
                <p className="text-sm text-muted-foreground mb-2">属</p>
                <p className="italic">{species.genus || '暂无'}</p>
              </div>
            </div>
          </div>

          {/* Habitat Characteristics - 生境特征 */}
          {(species.habitatCharacteristics || species.habitat) && (
            <div className="mb-10">
              <h2 className="text-xl font-semibold mb-4 pb-2 border-b-2 border-gray-200">生境特征</h2>
              <p className="text-muted-foreground leading-relaxed">
                {species.habitatCharacteristics || species.habitat}
              </p>
            </div>
          )}

          {/* Morphological Characteristics - 形态特征 */}
          {morphologicalChars.length > 0 && (
            <div className="mb-10">
              <h2 className="text-xl font-semibold mb-4 pb-2 border-b-2 border-gray-200">形态特征</h2>
              <p className="text-muted-foreground leading-relaxed">
                {Array.isArray(morphologicalChars) ? morphologicalChars.join('；') : morphologicalChars}
              </p>
            </div>
          )}

          {/* Distribution - 分布 */}
          {species.distribution && (
            <div className="mb-10">
              <h2 className="text-xl font-semibold mb-4 pb-2 border-b-2 border-gray-200">分布</h2>
              <p className="text-muted-foreground leading-relaxed">
                {species.distribution}
              </p>
            </div>
          )}

          {/* Image Gallery - 图片集轮播 */}
          {species.additionalImages && species.additionalImages.length > 0 && (
            <div className="mb-10">
              <h2 className="text-xl font-semibold mb-4 pb-2 border-b-2 border-gray-200">图片集</h2>
              <div className="relative px-12 pb-16">
                <Swiper
                  modules={[Navigation, Pagination, Autoplay]}
                  spaceBetween={30}
                  slidesPerView={1}
                  navigation={true}
                  pagination={{ clickable: true }}
                  autoplay={{ delay: 4000, disableOnInteraction: false }}
                  loop={species.additionalImages.length > 1}
                  className="species-swiper rounded-xl"
                  breakpoints={{
                    640: { slidesPerView: 1 },
                    768: { slidesPerView: 2 },
                    1024: { slidesPerView: 2 },
                  }}
                >
                  {species.additionalImages.map((img, index) => (
                    <SwiperSlide key={index}>
                      <div className="space-y-3">
                        <div className="aspect-square rounded-lg overflow-hidden bg-gray-100 shadow-md">
                          <ImageWithFallback
                            src={img.url}
                            alt={`${species.name} - ${img.label}`}
                            className="w-full h-full object-cover"
                          />
                        </div>
                        <div className="text-center">
                          <span className="inline-block px-4 py-1.5 bg-[#637951] text-white rounded-full text-sm font-medium">
                            {img.label}
                          </span>
                        </div>
                      </div>
                    </SwiperSlide>
                  ))}
                </Swiper>
              </div>
            </div>
          )}

        </div>
      </div>
    </div>
  );
}