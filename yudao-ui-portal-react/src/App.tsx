import { useState, useEffect } from "react";
import { Button } from "./components/ui/button";
import {
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
} from "./components/ui/tabs";
import { Card, CardContent } from "./components/ui/card";
import {
  Pagination,
  PaginationContent,
  PaginationEllipsis,
  PaginationItem,
  PaginationLink,
} from "./components/ui/pagination";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "./components/ui/dropdown-menu";
import { SpeciesCard } from "./components/SpeciesCard";
import { StatCard } from "./components/StatCard";
import { NewsCard } from "./components/NewsCard";
import { AboutPage } from "./components/AboutPage";
import { NewsDetailPage } from "./components/NewsDetailPage";
import { SpeciesDetailPage } from "./components/SpeciesDetailPage";
import {
  Leaf,
  Trees,
  Bird,
  Rabbit,
  Bug,
  MapPin,
  Calendar,
  Users,
  Shield,
  Clock,
  Phone,
  ArrowRight,
  ArrowLeft,
  Info,
  LogIn,
  UserCircle,
  LogOut,
  ChevronsLeft,
  ChevronsRight,
  ChevronDown,
  Search,
  X,
  Sprout,
} from "lucide-react";
import { Input } from "./components/ui/input";
import { getSpeciesDetail } from "./services/speciesService";
import { useAllSpecies } from "./hooks/useSpecies";
import { useAllNews } from "./hooks/useNews";
import { useWebsiteConfig } from "./hooks/useWebsiteConfig";
import type { SpeciesData } from "./types/species";
import type { Species } from "./types";
import { initTenantId } from "./utils/tenant";
import { getCarouselImages, type CarouselImage } from "./services/websiteConfigService";

type Page =
  | "home"
  | "species"
  | "news"
  | "about"
  | "news-detail"
  | "species-detail";

export default function App() {
  const [currentPage, setCurrentPage] = useState<Page>("home");
  const [showOnlyRareProtected, setShowOnlyRareProtected] =
    useState(true); // 默认显示保护物种
  const [tenantReady, setTenantReady] = useState(false);

  // 初始化租户ID
  useEffect(() => {
    initTenantId().then(() => {
      setTenantReady(true);
    });
  }, []);

  // 使用hooks获取数据 - 始终加载大量数据以包含保护物种
  const { species: speciesData, loading: speciesLoading, error: speciesError } = useAllSpecies();
  const { news: newsArticles } = useAllNews();
  const { config: websiteConfig } = useWebsiteConfig();

  const [selectedNewsId, setSelectedNewsId] = useState<
    string | null
  >(null);
  const [selectedSpeciesId, setSelectedSpeciesId] = useState<
    string | null
  >(null);
  const [selectedSpeciesDetail, setSelectedSpeciesDetail] = useState<Species | null>(null);
  const [selectedSpeciesType, setSelectedSpeciesType] = useState<string>('plant');
  const [activeTab, setActiveTab] = useState("plants");
  const [currentImageIndex, setCurrentImageIndex] = useState(0);
  const [speciesCarouselIndex, setSpeciesCarouselIndex] = useState(0);
  const [user, setUser] = useState<{
    name: string;
    email: string;
  } | null>(null);
  const [speciesFilter, setSpeciesFilter] = useState<
    "all" | "protected"
  >("protected"); // 物种筛选：全部 或 仅保护
  const [selectedReserveInfo, setSelectedReserveInfo] =
    useState<"hours" | "location" | "contact">("hours");
  const [newsDetailSource, setNewsDetailSource] = useState<
    "home" | "news"
  >("home");
  const [speciesDetailSource, setSpeciesDetailSource] =
    useState<"home" | "species">("home");
  const [speciesDetailTab, setSpeciesDetailTab] =
    useState<string>("plants");
  const [newsCarouselIndex, setNewsCarouselIndex] = useState(0);
  const [newsCurrentPage, setNewsCurrentPage] = useState(1);
  const [speciesCurrentPage, setSpeciesCurrentPage] = useState<{
    birds: number;
    mammals: number;
    plants: number;
    insects: number;
    amphibians: number;
    fungi: number;
  }>({
    birds: 1,
    mammals: 1,
    plants: 1,
    insects: 1,
    amphibians: 1,
    fungi: 1,
  });

  const [searchQuery, setSearchQuery] = useState("");
  const [carouselImages, setCarouselImages] = useState<CarouselImage[]>([]);

  // 获取轮播图数据
  useEffect(() => {
    if (tenantReady) {
      getCarouselImages('banner').then(images => {
        setCarouselImages(images);
      });
    }
  }, [tenantReady]);

  // 提取图片URL用于Hero轮播
  const heroImages = carouselImages.length > 0
    ? carouselImages.map(img => img.imageUrl)
    : [
      "https://images.unsplash.com/photo-1649968689109-c18c862657cf",
      "https://images.unsplash.com/photo-1441974231531-c6227db76b6e",
      "https://images.unsplash.com/photo-1745741695280-6bd12c5e68a6",
      "https://images.unsplash.com/photo-1611259291814-9135de0b95ad?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxsYWtlJTIwbmF0dXJlJTIwcmVzZXJ2ZXxlbnwxfHx8fDE3NjE2MzU3NTl8MA&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral",
      "https://images.unsplash.com/photo-1725746740031-005b5c01d664?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxzdW5zZXQlMjBtZWFkb3d8ZW58MXx8fHwxNzYxNjM1NzU5fDA&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral",
    ];

  // 加载物种详情数据
  useEffect(() => {
    if (currentPage === 'species-detail' && selectedSpeciesId && speciesData) {
      // 从列表数据中找到物种，获取其ID
      const allSpecies = [
        ...(speciesData.birds || []),
        ...(speciesData.mammals || []),
        ...(speciesData.plants || []),
        ...(speciesData.insects || []),
        ...(speciesData.amphibians || []),
        ...(speciesData.fungi || []),
      ];
      const species = allSpecies.find((s: any) => s.name === selectedSpeciesId);

      if (species && species.id) {
        // 调用详情API获取完整数据
        getSpeciesDetail(species.id, selectedSpeciesType)
          .then(data => {
            console.log('详情API返回:', data);
            setSelectedSpeciesDetail(data);
          })
          .catch(error => {
            console.error('Failed to load species detail:', error);
            setSelectedSpeciesDetail(null);
          });
      }
    }
  }, [currentPage, selectedSpeciesId, speciesData, selectedSpeciesType]);

  useEffect(() => {
    const interval = setInterval(() => {
      setCurrentImageIndex(
        (prevIndex) => (prevIndex + 1) % heroImages.length,
      );
    }, 10000);

    return () => clearInterval(interval);
  }, [heroImages.length]);

  // 预加载下一张首页轮播图
  useEffect(() => {
    if (heroImages.length > 0) {
      const nextIndex = (currentImageIndex + 1) % heroImages.length;
      const img = new Image();
      img.src = heroImages[nextIndex];
    }
  }, [currentImageIndex, heroImages]);

  // 物种轮播自动切换（每12秒切换一次，每次显示2条，共10组=20条）
  useEffect(() => {
    const interval = setInterval(() => {
      setSpeciesCarouselIndex((prevIndex) => (prevIndex + 1) % 10);
    }, 12000);
    return () => clearInterval(interval);
  }, []);

  // 预加载下一组物种图片
  useEffect(() => {
    const currentTab = activeTab as keyof typeof speciesData;
    const species = speciesData?.[currentTab] || [];
    const nextIndex = (speciesCarouselIndex + 1) % 10;
    const nextSpecies = species.slice(nextIndex * 2, nextIndex * 2 + 2);
    nextSpecies.forEach((s: any) => {
      if (s?.image) {
        const img = new Image();
        img.src = s.image;
      }
    });
  }, [speciesCarouselIndex, activeTab, speciesData]);

  const handleNewsClick = (
    id: string,
    source: "home" | "news" = "home",
  ) => {
    setSelectedNewsId(id);
    setNewsDetailSource(source);
    setCurrentPage("news-detail");
    window.scrollTo(0, 0);
  };

  const handleSpeciesClick = (
    id: string,
    source: "home" | "species" = "home",
    tab?: string,
  ) => {
    setSelectedSpeciesId(id);
    setSpeciesDetailSource(source);
    if (tab) {
      setSpeciesDetailTab(tab);
      // 根据tab设置物种类型
      if (tab === 'birds' || tab === 'mammals' || tab === 'insects' || tab === 'amphibians') {
        setSelectedSpeciesType('animal');
      } else if (tab === 'plants') {
        setSelectedSpeciesType('plant');
      } else if (tab === 'fungi') {
        setSelectedSpeciesType('fungi');
      }
    }
    setCurrentPage("species-detail");
    window.scrollTo(0, 0);
  };

  const handleBackToHome = () => {
    setCurrentPage("home");
    setSelectedNewsId(null);
    setSelectedSpeciesId(null);
    window.scrollTo(0, 0);
  };

  const handleBackFromNewsDetail = () => {
    if (newsDetailSource === "news") {
      setCurrentPage("news");
    } else {
      setCurrentPage("home");
      // 如果从首页进入，滚动到新���区域
      setTimeout(() => {
        const newsSection =
          document.getElementById("news-section");
        if (newsSection) {
          newsSection.scrollIntoView({ behavior: "smooth" });
        }
      }, 100);
    }
    setSelectedNewsId(null);
  };

  const handleBackFromSpeciesDetail = () => {
    if (speciesDetailSource === "species") {
      setCurrentPage("species");
      // 恢复之前的标签页
      setTimeout(() => {
        setActiveTab(speciesDetailTab);
      }, 0);
    } else {
      setCurrentPage("home");
      // 如果从首页进入，滚动到物种区域
      setTimeout(() => {
        const speciesSection = document.getElementById(
          "species-section",
        );
        if (speciesSection) {
          speciesSection.scrollIntoView({ behavior: "smooth" });
        }
      }, 100);
    }
    setSelectedSpeciesId(null);
    setSelectedSpeciesDetail(null);
  };

  const handleAuthSuccess = (userData: {
    name: string;
    email: string;
  }) => {
    setUser(userData);
  };

  const handleLogout = () => {
    setUser(null);
  };

  // 处理物种筛选切换
  const handleSpeciesFilterChange = (
    filter: "all" | "protected",
  ) => {
    setSpeciesFilter(filter);
    setShowOnlyRareProtected(filter === "protected");
    setCurrentPage("species");

    // 重置所有分类的页码到第1页
    setSpeciesCurrentPage({
      birds: 1,
      mammals: 1,
      plants: 1,
      insects: 1,
      amphibians: 1,
      fungi: 1,
    });
  };

  // Filter species by rare/protected status
  const filterRareProtected = (speciesList: any[]) => {
    if (!showOnlyRareProtected) return speciesList;

    return speciesList.filter(
      (species) => {
        // 检查status字段
        const hasProtectedStatus =
          species.status === "Rare" ||
          species.status === "Endangered" ||
          species.status === "Protected";

        // 检查protectionLevel字段（驼峰格式）
        const hasProtectionLevel = species.protectionLevel && species.protectionLevel.trim() !== '';

        // 检查protection_level字段（下划线格式）
        const hasProtectionLevelSnake = species.protection_level && species.protection_level.trim() !== '';

        // 检查endangeredLevel字段（驼峰格式）
        const hasEndangeredLevel = species.endangeredLevel && species.endangeredLevel.trim() !== '';

        // 检查endangered_level字段（下划线格式）
        const hasEndangeredLevelSnake = species.endangered_level && species.endangered_level.trim() !== '';

        return hasProtectedStatus || hasProtectionLevel || hasProtectionLevelSnake || hasEndangeredLevel || hasEndangeredLevelSnake;
      }
    );
  };

  const filteredSpeciesData = speciesData ? {
    birds: filterRareProtected(speciesData.birds || []),
    mammals: filterRareProtected(speciesData.mammals || []),
    plants: filterRareProtected(speciesData.plants || []),
    insects: filterRareProtected(speciesData.insects || []),
    amphibians: filterRareProtected(speciesData.amphibians || []),
    fungi: filterRareProtected(speciesData.fungi || []),
  } : { birds: [], mammals: [], plants: [], insects: [], amphibians: [], fungi: [] };

  // Render different pages
  // Species Page
  if (currentPage === "species") {
    const itemsPerPage = 4; // 2列 × 2行

    // 为每个类别计算分页数据（支持搜索）
    const getPaginatedData = (
      category: keyof typeof filteredSpeciesData,
    ) => {
      let data = filteredSpeciesData[category];

      // 如果有搜索查询，进行过滤
      if (searchQuery) {
        data = data.filter(
          (species) =>
            (species.name || '')
              .toLowerCase()
              .includes(searchQuery.toLowerCase()) ||
            (species.scientificName || '')
              .toLowerCase()
              .includes(searchQuery.toLowerCase()) ||
            (species.description || '')
              .toLowerCase()
              .includes(searchQuery.toLowerCase()),
        );
      }

      const currentPage = speciesCurrentPage[category];
      const totalPages = Math.ceil(data.length / itemsPerPage);
      const startIndex = (currentPage - 1) * itemsPerPage;
      const endIndex = startIndex + itemsPerPage;
      const currentData = data.slice(startIndex, endIndex);

      return { currentData, totalPages, currentPage };
    };

    return (
      <div className="min-h-screen bg-background">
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
                  onClick={() => setCurrentPage("home")}
                  className={`text-sm hover:text-[#637951] transition-colors ${currentPage === "home" ? "text-[#637951]" : "text-gray-700"}`}
                >
                  首页
                </button>

                {/* Species Dropdown */}
                <DropdownMenu>
                  <DropdownMenuTrigger
                    className={`text-sm hover:text-[#637951] transition-colors flex items-center gap-1 ${currentPage === "species" || currentPage === "species-detail" ? "text-[#637951]" : "text-gray-700"}`}
                  >
                    物种
                    <ChevronDown className="w-3 h-3" />
                  </DropdownMenuTrigger>
                  <DropdownMenuContent>
                    <DropdownMenuItem
                      onClick={() =>
                        handleSpeciesFilterChange("protected")
                      }
                    >
                      保护物种
                    </DropdownMenuItem>
                    <DropdownMenuItem
                      onClick={() =>
                        handleSpeciesFilterChange("all")
                      }
                    >
                      全部物种
                    </DropdownMenuItem>
                  </DropdownMenuContent>
                </DropdownMenu>

                <button
                  onClick={() => setCurrentPage("news")}
                  className={`text-sm hover:text-[#637951] transition-colors ${currentPage === "news" ? "text-[#637951]" : "text-gray-700"}`}
                >
                  新闻
                </button>
                <button
                  onClick={() => setCurrentPage("about")}
                  className={`text-sm hover:text-[#637951] transition-colors ${currentPage === "about" ? "text-[#637951]" : "text-gray-700"}`}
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
                      onChange={(e) =>
                        setSearchQuery(e.target.value)
                      }
                      className="pl-9 pr-9 py-1.5 w-64 bg-white border-gray-300 text-sm focus:border-[#637951] focus:ring-[#637951]"
                    />
                    {searchQuery && (
                      <button
                        onClick={() => setSearchQuery("")}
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

        {/* Page Header */}
        <div className="bg-white border-b">
          <div className="container mx-auto px-4 py-8">
            <h1 className="mb-2">
              {speciesFilter === "protected"
                ? "珍稀和受保护物种"
                : "全部物种"}
            </h1>
            <p className="text-muted-foreground">
              探索我们保护区内令人难以置信的生命多样性
            </p>
          </div>
        </div>

        {/* Species Showcase */}
        <section className="py-16 min-h-screen">
          <div className="container mx-auto px-4">
            <div className="text-center mb-12">
              <p className="text-muted-foreground max-w-2xl mx-auto">
                从雄伟的鸟类到罕见的两栖动物，每个物种都在我们的生态系统中发挥着至关重要的作用。
              </p>
              <p className="text-muted-foreground max-w-2xl mx-auto">
                探索我们保护区内令人难以置信的生命多样性。从雄伟的鸟类到罕见的两栖动物，每个物种都在我们的生态系统中发挥着至关重要的作用。
              </p>
              <div className="mt-6">
                <Button
                  variant={
                    showOnlyRareProtected
                      ? "default"
                      : "outline"
                  }
                  className={
                    showOnlyRareProtected
                      ? "bg-[#637951] hover:bg-[#4d5d3e]"
                      : ""
                  }
                  onClick={() =>
                    setShowOnlyRareProtected(
                      !showOnlyRareProtected,
                    )
                  }
                >
                  <Shield className="w-4 h-4 mr-2" />
                  {showOnlyRareProtected
                    ? "显示珍稀和受保护物种"
                    : "仅显示珍稀和受保护物种"}
                </Button>
              </div>
            </div>

            {/* Search Results Info */}
            {searchQuery && (
              <div className="mb-6 p-4 bg-[#f5f3ef] rounded-lg">
                <p className="text-sm text-muted-foreground text-center">
                  为 "
                  <span className="text-[#637951] font-medium">
                    {searchQuery}
                  </span>
                  " 搜索物种
                  <button
                    onClick={() => setSearchQuery("")}
                    className="ml-2 text-[#637951] hover:underline"
                  >
                    清除搜索
                  </button>
                </p>
              </div>
            )}

            <Tabs
              defaultValue="plants"
              value={activeTab}
              onValueChange={setActiveTab}
              className="w-full"
            >
              <TabsList className="flex w-full max-w-4xl mx-auto mb-8">
                <TabsTrigger
                  value="plants"
                  className="flex items-center gap-2"
                >
                  <Leaf className="w-4 h-4" />
                  <span className="hidden sm:inline">植物</span>
                </TabsTrigger>
                <TabsTrigger
                  value="birds"
                  className="flex items-center gap-2"
                >
                  <Bird className="w-4 h-4" />
                  <span className="hidden sm:inline">鸟类</span>
                </TabsTrigger>
                <TabsTrigger
                  value="mammals"
                  className="flex items-center gap-2"
                >
                  <Rabbit className="w-4 h-4" />
                  <span className="hidden sm:inline">
                    哺乳动物
                  </span>
                </TabsTrigger>
                <TabsTrigger
                  value="insects"
                  className="flex items-center gap-2"
                >
                  <Bug className="w-4 h-4" />
                  <span className="hidden sm:inline">昆虫</span>
                </TabsTrigger>
                <TabsTrigger
                  value="amphibians"
                  className="flex items-center gap-2"
                >
                  <Trees className="w-4 h-4" />
                  <span className="hidden sm:inline">
                    两栖动物
                  </span>
                </TabsTrigger>
                <TabsTrigger
                  value="fungi"
                  className="flex items-center gap-2"
                >
                  <Leaf className="w-4 h-4" />
                  <span className="hidden sm:inline">
                    真菌
                  </span>
                </TabsTrigger>
              </TabsList>

              <TabsContent value="birds">
                {(() => {
                  const {
                    currentData,
                    totalPages,
                    currentPage,
                  } = getPaginatedData("birds");
                  return (
                    <>
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        {currentData.length > 0 ? (
                          currentData.map((species, idx) => (
                            <SpeciesCard
                              key={idx}
                              {...species}
                              onReadMore={(id) =>
                                handleSpeciesClick(
                                  id,
                                  "species",
                                  "birds",
                                )
                              }
                            />
                          ))
                        ) : (
                          <div className="col-span-full text-center py-12 text-muted-foreground">
                            {searchQuery ? (
                              <>
                                <p className="mb-4">
                                  未找到匹配 "{searchQuery}"
                                  的鸟类物种
                                </p>
                                <Button
                                  variant="outline"
                                  onClick={() =>
                                    setSearchQuery("")
                                  }
                                >
                                  清除搜索
                                </Button>
                              </>
                            ) : (
                              "没有珍稀或受保护的鸟类物种可显示"
                            )}
                          </div>
                        )}
                      </div>
                      {totalPages > 1 && (
                        <div className="mt-8 flex flex-wrap items-center justify-center gap-4">
                          <Pagination>
                            <PaginationContent>
                              <PaginationItem>
                                <Button
                                  variant="outline"
                                  size="sm"
                                  onClick={() =>
                                    setSpeciesCurrentPage({
                                      ...speciesCurrentPage,
                                      birds: 1,
                                    })
                                  }
                                  disabled={currentPage === 1}
                                  className="gap-1"
                                >
                                  <ChevronsLeft className="w-4 h-4" />
                                  <span className="hidden sm:inline">首页</span>
                                </Button>
                              </PaginationItem>
                              <PaginationItem>
                                <Button
                                  variant="outline"
                                  size="sm"
                                  onClick={() =>
                                    setSpeciesCurrentPage({
                                      ...speciesCurrentPage,
                                      birds: Math.max(1, currentPage - 1),
                                    })
                                  }
                                  disabled={currentPage === 1}
                                  className="gap-1"
                                >
                                  <ArrowLeft className="w-4 h-4" />
                                  <span className="hidden sm:inline">上一页</span>
                                </Button>
                              </PaginationItem>

                              {(() => {
                                const pages = [];
                                if (totalPages <= 5) {
                                  for (let i = 1; i <= totalPages; i++) {
                                    pages.push(
                                      <PaginationItem key={i}>
                                        <PaginationLink
                                          onClick={() =>
                                            setSpeciesCurrentPage({
                                              ...speciesCurrentPage,
                                              birds: i,
                                            })
                                          }
                                          isActive={i === currentPage}
                                          className="cursor-pointer"
                                        >
                                          {i}
                                        </PaginationLink>
                                      </PaginationItem>
                                    );
                                  }
                                } else {
                                  pages.push(
                                    <PaginationItem key={1}>
                                      <PaginationLink
                                        onClick={() =>
                                          setSpeciesCurrentPage({
                                            ...speciesCurrentPage,
                                            birds: 1,
                                          })
                                        }
                                        isActive={1 === currentPage}
                                        className="cursor-pointer"
                                      >
                                        1
                                      </PaginationLink>
                                    </PaginationItem>
                                  );

                                  if (currentPage > 3) {
                                    pages.push(
                                      <PaginationItem key="ellipsis-start">
                                        <PaginationEllipsis />
                                      </PaginationItem>
                                    );
                                  }

                                  const start = Math.max(2, currentPage - 1);
                                  const end = Math.min(totalPages - 1, currentPage + 1);

                                  for (let i = start; i <= end; i++) {
                                    pages.push(
                                      <PaginationItem key={i}>
                                        <PaginationLink
                                          onClick={() =>
                                            setSpeciesCurrentPage({
                                              ...speciesCurrentPage,
                                              birds: i,
                                            })
                                          }
                                          isActive={i === currentPage}
                                          className="cursor-pointer"
                                        >
                                          {i}
                                        </PaginationLink>
                                      </PaginationItem>
                                    );
                                  }

                                  if (currentPage < totalPages - 2) {
                                    pages.push(
                                      <PaginationItem key="ellipsis-end">
                                        <PaginationEllipsis />
                                      </PaginationItem>
                                    );
                                  }

                                  pages.push(
                                    <PaginationItem key={totalPages}>
                                      <PaginationLink
                                        onClick={() =>
                                          setSpeciesCurrentPage({
                                            ...speciesCurrentPage,
                                            birds: totalPages,
                                          })
                                        }
                                        isActive={totalPages === currentPage}
                                        className="cursor-pointer"
                                      >
                                        {totalPages}
                                      </PaginationLink>
                                    </PaginationItem>
                                  );
                                }
                                return pages;
                              })()}

                              <PaginationItem>
                                <Button
                                  variant="outline"
                                  size="sm"
                                  onClick={() =>
                                    setSpeciesCurrentPage({
                                      ...speciesCurrentPage,
                                      birds: Math.min(totalPages, currentPage + 1),
                                    })
                                  }
                                  disabled={currentPage === totalPages}
                                  className="gap-1"
                                >
                                  <span className="hidden sm:inline">下一页</span>
                                  <ArrowRight className="w-4 h-4" />
                                </Button>
                              </PaginationItem>
                              <PaginationItem>
                                <Button
                                  variant="outline"
                                  size="sm"
                                  onClick={() =>
                                    setSpeciesCurrentPage({
                                      ...speciesCurrentPage,
                                      birds: totalPages,
                                    })
                                  }
                                  disabled={currentPage === totalPages}
                                  className="gap-1"
                                >
                                  <span className="hidden sm:inline">尾页</span>
                                  <ChevronsRight className="w-4 h-4" />
                                </Button>
                              </PaginationItem>
                            </PaginationContent>
                          </Pagination>

                          <div className="flex items-center gap-2">
                            <span className="text-sm text-muted-foreground whitespace-nowrap">跳转到</span>
                            <Input
                              type="number"
                              min={1}
                              max={totalPages}
                              value={currentPage}
                              onChange={(e) => {
                                const page = parseInt(e.target.value);
                                if (page >= 1 && page <= totalPages) {
                                  setSpeciesCurrentPage({
                                    ...speciesCurrentPage,
                                    birds: page,
                                  });
                                }
                              }}
                              className="w-16 h-9"
                            />
                            <span className="text-sm text-muted-foreground whitespace-nowrap">/ {totalPages} 页</span>
                          </div>
                        </div>
                      )}
                    </>
                  );
                })()}
              </TabsContent>

              <TabsContent value="mammals">
                {(() => {
                  const {
                    currentData,
                    totalPages,
                    currentPage,
                  } = getPaginatedData("mammals");
                  return (
                    <>
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        {currentData.length > 0 ? (
                          currentData.map((species, idx) => (
                            <SpeciesCard
                              key={idx}
                              {...species}
                              onReadMore={(id) =>
                                handleSpeciesClick(
                                  id,
                                  "species",
                                  "mammals",
                                )
                              }
                            />
                          ))
                        ) : (
                          <div className="col-span-full text-center py-12 text-muted-foreground">
                            {searchQuery ? (
                              <>
                                <p className="mb-4">
                                  未找到匹配 "{searchQuery}"
                                  的哺乳动物物种
                                </p>
                                <Button
                                  variant="outline"
                                  onClick={() =>
                                    setSearchQuery("")
                                  }
                                >
                                  清除搜索
                                </Button>
                              </>
                            ) : (
                              "没有珍稀或受保护的哺乳动物物种可显示"
                            )}
                          </div>
                        )}
                      </div>
                      {totalPages > 1 && (
                        <div className="mt-8 flex flex-wrap items-center justify-center gap-4">
                          <Pagination>
                            <PaginationContent>
                              <PaginationItem>
                                <Button
                                  variant="outline"
                                  size="sm"
                                  onClick={() =>
                                    setSpeciesCurrentPage({
                                      ...speciesCurrentPage,
                                      mammals: 1,
                                    })
                                  }
                                  disabled={currentPage === 1}
                                  className="gap-1"
                                >
                                  <ChevronsLeft className="w-4 h-4" />
                                  <span className="hidden sm:inline">首页</span>
                                </Button>
                              </PaginationItem>
                              <PaginationItem>
                                <Button
                                  variant="outline"
                                  size="sm"
                                  onClick={() =>
                                    setSpeciesCurrentPage({
                                      ...speciesCurrentPage,
                                      mammals: Math.max(1, currentPage - 1),
                                    })
                                  }
                                  disabled={currentPage === 1}
                                  className="gap-1"
                                >
                                  <ArrowLeft className="w-4 h-4" />
                                  <span className="hidden sm:inline">上一页</span>
                                </Button>
                              </PaginationItem>

                              {(() => {
                                const pages = [];
                                if (totalPages <= 5) {
                                  for (let i = 1; i <= totalPages; i++) {
                                    pages.push(
                                      <PaginationItem key={i}>
                                        <PaginationLink
                                          onClick={() =>
                                            setSpeciesCurrentPage({
                                              ...speciesCurrentPage,
                                              mammals: i,
                                            })
                                          }
                                          isActive={i === currentPage}
                                          className="cursor-pointer"
                                        >
                                          {i}
                                        </PaginationLink>
                                      </PaginationItem>
                                    );
                                  }
                                } else {
                                  pages.push(
                                    <PaginationItem key={1}>
                                      <PaginationLink
                                        onClick={() =>
                                          setSpeciesCurrentPage({
                                            ...speciesCurrentPage,
                                            mammals: 1,
                                          })
                                        }
                                        isActive={1 === currentPage}
                                        className="cursor-pointer"
                                      >
                                        1
                                      </PaginationLink>
                                    </PaginationItem>
                                  );

                                  if (currentPage > 3) {
                                    pages.push(
                                      <PaginationItem key="ellipsis-start">
                                        <PaginationEllipsis />
                                      </PaginationItem>
                                    );
                                  }

                                  const start = Math.max(2, currentPage - 1);
                                  const end = Math.min(totalPages - 1, currentPage + 1);

                                  for (let i = start; i <= end; i++) {
                                    pages.push(
                                      <PaginationItem key={i}>
                                        <PaginationLink
                                          onClick={() =>
                                            setSpeciesCurrentPage({
                                              ...speciesCurrentPage,
                                              mammals: i,
                                            })
                                          }
                                          isActive={i === currentPage}
                                          className="cursor-pointer"
                                        >
                                          {i}
                                        </PaginationLink>
                                      </PaginationItem>
                                    );
                                  }

                                  if (currentPage < totalPages - 2) {
                                    pages.push(
                                      <PaginationItem key="ellipsis-end">
                                        <PaginationEllipsis />
                                      </PaginationItem>
                                    );
                                  }

                                  pages.push(
                                    <PaginationItem key={totalPages}>
                                      <PaginationLink
                                        onClick={() =>
                                          setSpeciesCurrentPage({
                                            ...speciesCurrentPage,
                                            mammals: totalPages,
                                          })
                                        }
                                        isActive={totalPages === currentPage}
                                        className="cursor-pointer"
                                      >
                                        {totalPages}
                                      </PaginationLink>
                                    </PaginationItem>
                                  );
                                }
                                return pages;
                              })()}

                              <PaginationItem>
                                <Button
                                  variant="outline"
                                  size="sm"
                                  onClick={() =>
                                    setSpeciesCurrentPage({
                                      ...speciesCurrentPage,
                                      mammals: Math.min(totalPages, currentPage + 1),
                                    })
                                  }
                                  disabled={currentPage === totalPages}
                                  className="gap-1"
                                >
                                  <span className="hidden sm:inline">下一页</span>
                                  <ArrowRight className="w-4 h-4" />
                                </Button>
                              </PaginationItem>
                              <PaginationItem>
                                <Button
                                  variant="outline"
                                  size="sm"
                                  onClick={() =>
                                    setSpeciesCurrentPage({
                                      ...speciesCurrentPage,
                                      mammals: totalPages,
                                    })
                                  }
                                  disabled={currentPage === totalPages}
                                  className="gap-1"
                                >
                                  <span className="hidden sm:inline">尾页</span>
                                  <ChevronsRight className="w-4 h-4" />
                                </Button>
                              </PaginationItem>
                            </PaginationContent>
                          </Pagination>

                          <div className="flex items-center gap-2">
                            <span className="text-sm text-muted-foreground whitespace-nowrap">跳转到</span>
                            <Input
                              type="number"
                              min={1}
                              max={totalPages}
                              value={currentPage}
                              onChange={(e) => {
                                const page = parseInt(e.target.value);
                                if (page >= 1 && page <= totalPages) {
                                  setSpeciesCurrentPage({
                                    ...speciesCurrentPage,
                                    mammals: page,
                                  });
                                }
                              }}
                              className="w-16 h-9"
                            />
                            <span className="text-sm text-muted-foreground whitespace-nowrap">/ {totalPages} 页</span>
                          </div>
                        </div>
                      )}
                    </>
                  );
                })()}
              </TabsContent>

              <TabsContent value="plants">
                {(() => {
                  const {
                    currentData,
                    totalPages,
                    currentPage,
                  } = getPaginatedData("plants");
                  return (
                    <>
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        {currentData.length > 0 ? (
                          currentData.map((species, idx) => (
                            <SpeciesCard
                              key={idx}
                              {...species}
                              onReadMore={(id) =>
                                handleSpeciesClick(
                                  id,
                                  "species",
                                  "plants",
                                )
                              }
                            />
                          ))
                        ) : (
                          <div className="col-span-full text-center py-12 text-muted-foreground">
                            {searchQuery ? (
                              <>
                                <p className="mb-4">
                                  未找到匹配 "{searchQuery}"
                                  的植物物种
                                </p>
                                <Button
                                  variant="outline"
                                  onClick={() =>
                                    setSearchQuery("")
                                  }
                                >
                                  清除搜索
                                </Button>
                              </>
                            ) : (
                              "没有珍稀或受保护的植物物种可显示"
                            )}
                          </div>
                        )}
                      </div>
                      {totalPages > 1 && (
                        <div className="mt-8 flex flex-wrap items-center justify-center gap-4">
                          <Pagination>
                            <PaginationContent>
                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, plants: 1 })} disabled={currentPage === 1} className="gap-1">
                                  <ChevronsLeft className="w-4 h-4" />
                                  <span className="hidden sm:inline">首页</span>
                                </Button>
                              </PaginationItem>
                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, plants: Math.max(1, currentPage - 1) })} disabled={currentPage === 1} className="gap-1">
                                  <ArrowLeft className="w-4 h-4" />
                                  <span className="hidden sm:inline">上一页</span>
                                </Button>
                              </PaginationItem>

                              {(() => {
                                const pages = [];
                                if (totalPages <= 5) {
                                  for (let i = 1; i <= totalPages; i++) {
                                    pages.push(<PaginationItem key={i}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, plants: i })} isActive={i === currentPage} className="cursor-pointer">{i}</PaginationLink></PaginationItem>);
                                  }
                                } else {
                                  pages.push(<PaginationItem key={1}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, plants: 1 })} isActive={1 === currentPage} className="cursor-pointer">1</PaginationLink></PaginationItem>);
                                  if (currentPage > 3) pages.push(<PaginationItem key="ellipsis-start"><PaginationEllipsis /></PaginationItem>);
                                  const start = Math.max(2, currentPage - 1);
                                  const end = Math.min(totalPages - 1, currentPage + 1);
                                  for (let i = start; i <= end; i++) {
                                    pages.push(<PaginationItem key={i}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, plants: i })} isActive={i === currentPage} className="cursor-pointer">{i}</PaginationLink></PaginationItem>);
                                  }
                                  if (currentPage < totalPages - 2) pages.push(<PaginationItem key="ellipsis-end"><PaginationEllipsis /></PaginationItem>);
                                  pages.push(<PaginationItem key={totalPages}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, plants: totalPages })} isActive={totalPages === currentPage} className="cursor-pointer">{totalPages}</PaginationLink></PaginationItem>);
                                }
                                return pages;
                              })()}

                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, plants: Math.min(totalPages, currentPage + 1) })} disabled={currentPage === totalPages} className="gap-1">
                                  <span className="hidden sm:inline">下一页</span>
                                  <ArrowRight className="w-4 h-4" />
                                </Button>
                              </PaginationItem>
                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, plants: totalPages })} disabled={currentPage === totalPages} className="gap-1">
                                  <span className="hidden sm:inline">尾页</span>
                                  <ChevronsRight className="w-4 h-4" />
                                </Button>
                              </PaginationItem>
                            </PaginationContent>
                          </Pagination>

                          <div className="flex items-center gap-2">
                            <span className="text-sm text-muted-foreground whitespace-nowrap">跳转到</span>
                            <Input type="number" min={1} max={totalPages} value={currentPage} onChange={(e) => { const page = parseInt(e.target.value); if (page >= 1 && page <= totalPages) setSpeciesCurrentPage({ ...speciesCurrentPage, plants: page }); }} className="w-16 h-9" />
                            <span className="text-sm text-muted-foreground whitespace-nowrap">/ {totalPages} 页</span>
                          </div>
                        </div>
                      )}
                    </>
                  );
                })()}
              </TabsContent>

              <TabsContent value="insects">
                {(() => {
                  const {
                    currentData,
                    totalPages,
                    currentPage,
                  } = getPaginatedData("insects");
                  return (
                    <>
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        {currentData.length > 0 ? (
                          currentData.map((species, idx) => (
                            <SpeciesCard
                              key={idx}
                              {...species}
                              onReadMore={(id) =>
                                handleSpeciesClick(
                                  id,
                                  "species",
                                  "insects",
                                )
                              }
                            />
                          ))
                        ) : (
                          <div className="col-span-full text-center py-12 text-muted-foreground">
                            {searchQuery ? (
                              <>
                                <p className="mb-4">
                                  未找到匹配 "{searchQuery}"
                                  的昆虫物种
                                </p>
                                <Button
                                  variant="outline"
                                  onClick={() =>
                                    setSearchQuery("")
                                  }
                                >
                                  清除搜索
                                </Button>
                              </>
                            ) : (
                              "没有珍稀或受保护的昆虫物种可显示"
                            )}
                          </div>
                        )}
                      </div>
                      {totalPages > 1 && (
                        <div className="mt-8 flex flex-wrap items-center justify-center gap-4">
                          <Pagination>
                            <PaginationContent>
                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, insects: 1 })} disabled={currentPage === 1} className="gap-1">
                                  <ChevronsLeft className="w-4 h-4" />
                                  <span className="hidden sm:inline">首页</span>
                                </Button>
                              </PaginationItem>
                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, insects: Math.max(1, currentPage - 1) })} disabled={currentPage === 1} className="gap-1">
                                  <ArrowLeft className="w-4 h-4" />
                                  <span className="hidden sm:inline">上一页</span>
                                </Button>
                              </PaginationItem>

                              {(() => {
                                const pages = [];
                                if (totalPages <= 5) {
                                  for (let i = 1; i <= totalPages; i++) {
                                    pages.push(<PaginationItem key={i}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, insects: i })} isActive={i === currentPage} className="cursor-pointer">{i}</PaginationLink></PaginationItem>);
                                  }
                                } else {
                                  pages.push(<PaginationItem key={1}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, insects: 1 })} isActive={1 === currentPage} className="cursor-pointer">1</PaginationLink></PaginationItem>);
                                  if (currentPage > 3) pages.push(<PaginationItem key="ellipsis-start"><PaginationEllipsis /></PaginationItem>);
                                  const start = Math.max(2, currentPage - 1);
                                  const end = Math.min(totalPages - 1, currentPage + 1);
                                  for (let i = start; i <= end; i++) {
                                    pages.push(<PaginationItem key={i}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, insects: i })} isActive={i === currentPage} className="cursor-pointer">{i}</PaginationLink></PaginationItem>);
                                  }
                                  if (currentPage < totalPages - 2) pages.push(<PaginationItem key="ellipsis-end"><PaginationEllipsis /></PaginationItem>);
                                  pages.push(<PaginationItem key={totalPages}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, insects: totalPages })} isActive={totalPages === currentPage} className="cursor-pointer">{totalPages}</PaginationLink></PaginationItem>);
                                }
                                return pages;
                              })()}

                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, insects: Math.min(totalPages, currentPage + 1) })} disabled={currentPage === totalPages} className="gap-1">
                                  <span className="hidden sm:inline">下一页</span>
                                  <ArrowRight className="w-4 h-4" />
                                </Button>
                              </PaginationItem>
                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, insects: totalPages })} disabled={currentPage === totalPages} className="gap-1">
                                  <span className="hidden sm:inline">尾页</span>
                                  <ChevronsRight className="w-4 h-4" />
                                </Button>
                              </PaginationItem>
                            </PaginationContent>
                          </Pagination>

                          <div className="flex items-center gap-2">
                            <span className="text-sm text-muted-foreground whitespace-nowrap">跳转到</span>
                            <Input type="number" min={1} max={totalPages} value={currentPage} onChange={(e) => { const page = parseInt(e.target.value); if (page >= 1 && page <= totalPages) setSpeciesCurrentPage({ ...speciesCurrentPage, insects: page }); }} className="w-16 h-9" />
                            <span className="text-sm text-muted-foreground whitespace-nowrap">/ {totalPages} 页</span>
                          </div>
                        </div>
                      )}
                    </>
                  );
                })()}
              </TabsContent>

              <TabsContent value="amphibians">
                {(() => {
                  const {
                    currentData,
                    totalPages,
                    currentPage,
                  } = getPaginatedData("amphibians");
                  return (
                    <>
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        {currentData.length > 0 ? (
                          currentData.map((species, idx) => (
                            <SpeciesCard
                              key={idx}
                              {...species}
                              onReadMore={(id) =>
                                handleSpeciesClick(
                                  id,
                                  "species",
                                  "amphibians",
                                )
                              }
                            />
                          ))
                        ) : (
                          <div className="col-span-full text-center py-12 text-muted-foreground">
                            {searchQuery ? (
                              <>
                                <p className="mb-4">
                                  未找到匹配 "{searchQuery}"
                                  的两栖动物物种
                                </p>
                                <Button
                                  variant="outline"
                                  onClick={() =>
                                    setSearchQuery("")
                                  }
                                >
                                  清除搜索
                                </Button>
                              </>
                            ) : (
                              "没有珍稀或受保护的两栖动物物种可显示"
                            )}
                          </div>
                        )}
                      </div>
                      {totalPages > 1 && (
                        <div className="mt-8 flex flex-wrap items-center justify-center gap-4">
                          <Pagination>
                            <PaginationContent>
                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, amphibians: 1 })} disabled={currentPage === 1} className="gap-1">
                                  <ChevronsLeft className="w-4 h-4" />
                                  <span className="hidden sm:inline">首页</span>
                                </Button>
                              </PaginationItem>
                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, amphibians: Math.max(1, currentPage - 1) })} disabled={currentPage === 1} className="gap-1">
                                  <ArrowLeft className="w-4 h-4" />
                                  <span className="hidden sm:inline">上一页</span>
                                </Button>
                              </PaginationItem>

                              {(() => {
                                const pages = [];
                                if (totalPages <= 5) {
                                  for (let i = 1; i <= totalPages; i++) {
                                    pages.push(<PaginationItem key={i}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, amphibians: i })} isActive={i === currentPage} className="cursor-pointer">{i}</PaginationLink></PaginationItem>);
                                  }
                                } else {
                                  pages.push(<PaginationItem key={1}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, amphibians: 1 })} isActive={1 === currentPage} className="cursor-pointer">1</PaginationLink></PaginationItem>);
                                  if (currentPage > 3) pages.push(<PaginationItem key="ellipsis-start"><PaginationEllipsis /></PaginationItem>);
                                  const start = Math.max(2, currentPage - 1);
                                  const end = Math.min(totalPages - 1, currentPage + 1);
                                  for (let i = start; i <= end; i++) {
                                    pages.push(<PaginationItem key={i}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, amphibians: i })} isActive={i === currentPage} className="cursor-pointer">{i}</PaginationLink></PaginationItem>);
                                  }
                                  if (currentPage < totalPages - 2) pages.push(<PaginationItem key="ellipsis-end"><PaginationEllipsis /></PaginationItem>);
                                  pages.push(<PaginationItem key={totalPages}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, amphibians: totalPages })} isActive={totalPages === currentPage} className="cursor-pointer">{totalPages}</PaginationLink></PaginationItem>);
                                }
                                return pages;
                              })()}

                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, amphibians: Math.min(totalPages, currentPage + 1) })} disabled={currentPage === totalPages} className="gap-1">
                                  <span className="hidden sm:inline">下一页</span>
                                  <ArrowRight className="w-4 h-4" />
                                </Button>
                              </PaginationItem>
                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, amphibians: totalPages })} disabled={currentPage === totalPages} className="gap-1">
                                  <span className="hidden sm:inline">尾页</span>
                                  <ChevronsRight className="w-4 h-4" />
                                </Button>
                              </PaginationItem>
                            </PaginationContent>
                          </Pagination>

                          <div className="flex items-center gap-2">
                            <span className="text-sm text-muted-foreground whitespace-nowrap">跳转到</span>
                            <Input type="number" min={1} max={totalPages} value={currentPage} onChange={(e) => { const page = parseInt(e.target.value); if (page >= 1 && page <= totalPages) setSpeciesCurrentPage({ ...speciesCurrentPage, amphibians: page }); }} className="w-16 h-9" />
                            <span className="text-sm text-muted-foreground whitespace-nowrap">/ {totalPages} 页</span>
                          </div>
                        </div>
                      )}
                    </>
                  );
                })()}
              </TabsContent>

              <TabsContent value="fungi">
                {(() => {
                  const {
                    currentData,
                    totalPages,
                    currentPage,
                  } = getPaginatedData("fungi");
                  return (
                    <>
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        {currentData.length > 0 ? (
                          currentData.map((species, idx) => (
                            <SpeciesCard
                              key={idx}
                              {...species}
                              onReadMore={(id) =>
                                handleSpeciesClick(
                                  id,
                                  "species",
                                  "fungi",
                                )
                              }
                            />
                          ))
                        ) : (
                          <div className="col-span-full text-center py-12 text-muted-foreground">
                            {searchQuery ? (
                              <>
                                <p className="mb-4">
                                  未找到匹配 "{searchQuery}"
                                  的真菌物种
                                </p>
                                <Button
                                  variant="outline"
                                  onClick={() =>
                                    setSearchQuery("")
                                  }
                                >
                                  清除搜索
                                </Button>
                              </>
                            ) : (
                              "没有珍稀或受保护的真菌物种可显示"
                            )}
                          </div>
                        )}
                      </div>
                      {totalPages > 1 && (
                        <div className="mt-8 flex flex-wrap items-center justify-center gap-4">
                          <Pagination>
                            <PaginationContent>
                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, fungi: 1 })} disabled={currentPage === 1} className="gap-1">
                                  <ChevronsLeft className="w-4 h-4" />
                                  <span className="hidden sm:inline">首页</span>
                                </Button>
                              </PaginationItem>
                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, fungi: Math.max(1, currentPage - 1) })} disabled={currentPage === 1} className="gap-1">
                                  <ArrowLeft className="w-4 h-4" />
                                  <span className="hidden sm:inline">上一页</span>
                                </Button>
                              </PaginationItem>

                              {(() => {
                                const pages = [];
                                if (totalPages <= 5) {
                                  for (let i = 1; i <= totalPages; i++) {
                                    pages.push(<PaginationItem key={i}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, fungi: i })} isActive={i === currentPage} className="cursor-pointer">{i}</PaginationLink></PaginationItem>);
                                  }
                                } else {
                                  pages.push(<PaginationItem key={1}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, fungi: 1 })} isActive={1 === currentPage} className="cursor-pointer">1</PaginationLink></PaginationItem>);
                                  if (currentPage > 3) pages.push(<PaginationItem key="ellipsis-start"><PaginationEllipsis /></PaginationItem>);
                                  const start = Math.max(2, currentPage - 1);
                                  const end = Math.min(totalPages - 1, currentPage + 1);
                                  for (let i = start; i <= end; i++) {
                                    pages.push(<PaginationItem key={i}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, fungi: i })} isActive={i === currentPage} className="cursor-pointer">{i}</PaginationLink></PaginationItem>);
                                  }
                                  if (currentPage < totalPages - 2) pages.push(<PaginationItem key="ellipsis-end"><PaginationEllipsis /></PaginationItem>);
                                  pages.push(<PaginationItem key={totalPages}><PaginationLink onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, fungi: totalPages })} isActive={totalPages === currentPage} className="cursor-pointer">{totalPages}</PaginationLink></PaginationItem>);
                                }
                                return pages;
                              })()}

                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, fungi: Math.min(totalPages, currentPage + 1) })} disabled={currentPage === totalPages} className="gap-1">
                                  <span className="hidden sm:inline">下一页</span>
                                  <ArrowRight className="w-4 h-4" />
                                </Button>
                              </PaginationItem>
                              <PaginationItem>
                                <Button variant="outline" size="sm" onClick={() => setSpeciesCurrentPage({ ...speciesCurrentPage, fungi: totalPages })} disabled={currentPage === totalPages} className="gap-1">
                                  <span className="hidden sm:inline">尾页</span>
                                  <ChevronsRight className="w-4 h-4" />
                                </Button>
                              </PaginationItem>
                            </PaginationContent>
                          </Pagination>

                          <div className="flex items-center gap-2">
                            <span className="text-sm text-muted-foreground whitespace-nowrap">跳转到</span>
                            <Input type="number" min={1} max={totalPages} value={currentPage} onChange={(e) => { const page = parseInt(e.target.value); if (page >= 1 && page <= totalPages) setSpeciesCurrentPage({ ...speciesCurrentPage, fungi: page }); }} className="w-16 h-9" />
                            <span className="text-sm text-muted-foreground whitespace-nowrap">/ {totalPages} 页</span>
                          </div>
                        </div>
                      )}
                    </>
                  );
                })()}
              </TabsContent>
            </Tabs>
          </div>
        </section>

        {/* Conservation Section */}
        <section className="py-16 bg-gray-50">
          <div className="container mx-auto px-4">
            <div className="max-w-5xl mx-auto">
              <div className="text-center mb-12">
                <h2 className="mb-4 text-3xl">保护工作</h2>
                <p className="text-muted-foreground max-w-2xl mx-auto text-lg">
                  我们致力于通过研究、栖息地恢复和社区参与来保护生物多样性。
                </p>
              </div>

              <div className="grid md:grid-cols-3 gap-6">
                <div className="p-6 border rounded-lg bg-white">
                  <div className="w-12 h-12 rounded-full bg-[#f5f3ef] flex items-center justify-center mb-4">
                    <Shield className="w-6 h-6 text-[#637951]" />
                  </div>
                  <h3 className="mb-2">栖息地保护</h3>
                  <p className="text-muted-foreground">
                    维护和恢复关键生态系统，以支持本地物种种群和生物多样性。
                  </p>
                </div>

                <div className="p-6 border rounded-lg bg-white">
                  <div className="w-12 h-12 rounded-full bg-blue-100 flex items-center justify-center mb-4">
                    <Leaf className="w-6 h-6 text-blue-600" />
                  </div>
                  <h3 className="mb-2">物种监测</h3>
                  <p className="text-muted-foreground">
                    定期调查和研究以追踪种群健康状况并制定保护策略。
                  </p>
                </div>

                <div className="p-6 border rounded-lg bg-white">
                  <div className="w-12 h-12 rounded-full bg-purple-100 flex items-center justify-center mb-4">
                    <Users className="w-6 h-6 text-purple-600" />
                  </div>
                  <h3 className="mb-2">社区教育</h3>
                  <p className="text-muted-foreground">
                    通过教育项目和志愿者机会吸引访客和当地社区参与。
                  </p>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Footer */}
        <footer className="py-12 bg-[#637951] text-white/80">
          <div className="container mx-auto px-4">
            <div className="grid md:grid-cols-4 gap-8 mb-8">
              <div>
                <div className="flex items-center gap-2 mb-4">
                  <Leaf className="w-6 h-6 text-[#EEDC96]" />
                  <span className="text-white">{websiteConfig?.websiteName || '荒野保护区'}</span>
                </div>
                <p className="text-sm">
                  {websiteConfig?.footerIntro || '致力于保护生物多样性，为后代激发保护意识。'}
                </p>
              </div>
              <div>
                <h4 className="text-[#EEDC96] mb-4">
                  快速链接
                </h4>
                <ul className="space-y-2 text-sm">
                  <li>
                    <button
                      onClick={() => setCurrentPage("about")}
                      className="hover:text-[#7BC5E3] transition-colors"
                    >
                      关于我们
                    </button>
                  </li>
                  <li>
                    <a
                      href="#"
                      className="hover:text-[#7BC5E3] transition-colors"
                    >
                      研究项目
                    </a>
                  </li>
                  <li>
                    <a
                      href="#"
                      className="hover:text-[#7BC5E3] transition-colors"
                    >
                      出版物
                    </a>
                  </li>
                </ul>
              </div>
              <div>
                <h4 className="text-[#EEDC96] mb-4">参观</h4>
                <ul className="space-y-2 text-sm">
                  <li>
                    <a
                      href="#"
                      className="hover:text-[#7BC5E3] transition-colors"
                    >
                      计划您的行程
                    </a>
                  </li>
                  <li>
                    <a
                      href="#"
                      className="hover:text-[#7BC5E3] transition-colors"
                    >
                      教育项目
                    </a>
                  </li>
                  <li>
                    <a
                      href="#"
                      className="hover:text-[#7BC5E3] transition-colors"
                    >
                      志愿者
                    </a>
                  </li>
                </ul>
              </div>
              <div>
                <h4 className="text-[#EEDC96] mb-4">
                  联系方式
                </h4>
                <ul className="space-y-2 text-sm">
                  <li>{websiteConfig?.contactEmail || 'info@wildernessreserve.org'}</li>
                  <li>{websiteConfig?.contactPhone || '(555) 123-4567'}</li>
                  <li>{websiteConfig?.openHours || '每日开放：上午8点 - 下午6点'}</li>
                </ul>
              </div>
            </div>
            <div className="pt-8 border-t border-white/20 text-center text-sm">
              <p>
                {websiteConfig?.copyrightText || '© 2025 荒野生物多样性保护区。保留所有权利。'}
              </p>
            </div>
          </div>
        </footer>
      </div>
    );
  }

  // News Page
  if (currentPage === "news") {
    const itemsPerPage = 6; // 2列 × 3行

    // 如果有搜索查询，进行过滤
    const filteredNews = searchQuery
      ? newsArticles.filter(
        (news) =>
          news.title
            .toLowerCase()
            .includes(searchQuery.toLowerCase()) ||
          news.excerpt
            .toLowerCase()
            .includes(searchQuery.toLowerCase()) ||
          news.category
            .toLowerCase()
            .includes(searchQuery.toLowerCase()) ||
          news.author
            .toLowerCase()
            .includes(searchQuery.toLowerCase()),
      )
      : newsArticles;

    const totalPages = Math.ceil(
      filteredNews.length / itemsPerPage,
    );
    const startIndex = (newsCurrentPage - 1) * itemsPerPage;
    const endIndex = startIndex + itemsPerPage;
    const currentNews = filteredNews.slice(
      startIndex,
      endIndex,
    );

    return (
      <div className="min-h-screen bg-background">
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
                  onClick={() => setCurrentPage("home")}
                  className={`text-sm hover:text-[#637951] transition-colors ${currentPage === "home" ? "text-[#637951]" : "text-gray-700"}`}
                >
                  首页
                </button>

                {/* Species Dropdown */}
                <DropdownMenu>
                  <DropdownMenuTrigger
                    className={`text-sm hover:text-[#637951] transition-colors flex items-center gap-1 ${currentPage === "species" || currentPage === "species-detail" ? "text-[#637951]" : "text-gray-700"}`}
                  >
                    物种
                    <ChevronDown className="w-3 h-3" />
                  </DropdownMenuTrigger>
                  <DropdownMenuContent>
                    <DropdownMenuItem
                      onClick={() =>
                        handleSpeciesFilterChange("protected")
                      }
                    >
                      保护物种
                    </DropdownMenuItem>
                    <DropdownMenuItem
                      onClick={() =>
                        handleSpeciesFilterChange("all")
                      }
                    >
                      全部物种
                    </DropdownMenuItem>
                  </DropdownMenuContent>
                </DropdownMenu>

                <button
                  onClick={() => setCurrentPage("news")}
                  className={`text-sm hover:text-[#637951] transition-colors ${currentPage === "news" ? "text-[#637951]" : "text-gray-700"}`}
                >
                  新闻
                </button>
                <button
                  onClick={() => setCurrentPage("about")}
                  className={`text-sm hover:text-[#637951] transition-colors ${currentPage === "about" ? "text-[#637951]" : "text-gray-700"}`}
                >
                  关于
                </button>

                {/* Search Section */}
                <div className="ml-4 pl-4 border-l border-gray-300 flex items-center gap-2">
                  <div className="relative">
                    <Search className="w-4 h-4 absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-500" />
                    <Input
                      type="text"
                      placeholder="搜索新闻..."
                      value={searchQuery}
                      onChange={(e) =>
                        setSearchQuery(e.target.value)
                      }
                      className="pl-9 pr-9 py-1.5 w-64 bg-white border-gray-300 text-sm focus:border-[#637951] focus:ring-[#637951]"
                    />
                    {searchQuery && (
                      <button
                        onClick={() => setSearchQuery("")}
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

        {/* Page Header */}
        <div className="bg-white border-b">
          <div className="container mx-auto px-4 py-8">
            <h1 className="mb-2">最新新闻与更新</h1>
            <p className="text-muted-foreground">
              了解保护区的保护工作、研究成果和活动信息
            </p>
          </div>
        </div>

        {/* News Section */}
        <section className="py-16 min-h-screen">
          <div className="container mx-auto px-4">
            {/* Search Results Info */}
            {searchQuery && (
              <div className="mb-6 p-4 bg-[#f5f3ef] rounded-lg">
                <p className="text-sm text-muted-foreground">
                  为 "
                  <span className="text-[#637951] font-medium">
                    {searchQuery}
                  </span>
                  " 找到{" "}
                  <span className="font-medium">
                    {filteredNews.length}
                  </span>{" "}
                  条新闻
                  {filteredNews.length === 0 && (
                    <button
                      onClick={() => setSearchQuery("")}
                      className="ml-2 text-[#637951] hover:underline"
                    >
                      清除搜索
                    </button>
                  )}
                </p>
              </div>
            )}

            {/* News Grid - 2 columns */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-6 mb-12">
              {currentNews.length > 0 ? (
                currentNews.map((article) => (
                  <NewsCard
                    key={article.id}
                    id={article.id}
                    title={article.title}
                    date={article.date}
                    category={article.category}
                    excerpt={article.excerpt}
                    image={article.image}
                    onReadMore={(id) =>
                      handleNewsClick(id, "news")
                    }
                  />
                ))
              ) : (
                <div className="col-span-full text-center py-12">
                  <p className="text-muted-foreground text-lg">
                    未找到匹配的新闻
                  </p>
                  <Button
                    variant="outline"
                    onClick={() => setSearchQuery("")}
                    className="mt-4"
                  >
                    清除搜索
                  </Button>
                </div>
              )}
            </div>

            {/* Pagination */}
            {totalPages > 1 && (
              <div className="flex flex-wrap items-center justify-center gap-4">
                <Pagination>
                  <PaginationContent>
                    <PaginationItem>
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => setNewsCurrentPage(1)}
                        disabled={newsCurrentPage === 1}
                        className="gap-1"
                      >
                        <ChevronsLeft className="w-4 h-4" />
                        <span className="hidden sm:inline">
                          首页
                        </span>
                      </Button>
                    </PaginationItem>

                    <PaginationItem>
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() =>
                          setNewsCurrentPage(
                            Math.max(1, newsCurrentPage - 1),
                          )
                        }
                        disabled={newsCurrentPage === 1}
                        className="gap-1"
                      >
                        <ArrowLeft className="w-4 h-4" />
                        <span className="hidden sm:inline">
                          上一页
                        </span>
                      </Button>
                    </PaginationItem>

                    {/* Page Numbers with Ellipsis */}
                    {(() => {
                      const pages = [];
                      const showEllipsisStart =
                        newsCurrentPage > 3;
                      const showEllipsisEnd =
                        newsCurrentPage < totalPages - 2;

                      if (totalPages <= 7) {
                        // Show all pages if total is 7 or less
                        for (let i = 1; i <= totalPages; i++) {
                          pages.push(
                            <PaginationItem key={i}>
                              <PaginationLink
                                onClick={() =>
                                  setNewsCurrentPage(i)
                                }
                                isActive={i === newsCurrentPage}
                                className="cursor-pointer"
                              >
                                {i}
                              </PaginationLink>
                            </PaginationItem>,
                          );
                        }
                      } else {
                        // Always show first page
                        pages.push(
                          <PaginationItem key={1}>
                            <PaginationLink
                              onClick={() =>
                                setNewsCurrentPage(1)
                              }
                              isActive={1 === newsCurrentPage}
                              className="cursor-pointer"
                            >
                              1
                            </PaginationLink>
                          </PaginationItem>,
                        );

                        if (showEllipsisStart) {
                          pages.push(
                            <PaginationItem key="ellipsis-start">
                              <PaginationEllipsis />
                            </PaginationItem>,
                          );
                        }

                        // Show pages around current page
                        const start = Math.max(
                          2,
                          newsCurrentPage - 1,
                        );
                        const end = Math.min(
                          totalPages - 1,
                          newsCurrentPage + 1,
                        );

                        for (let i = start; i <= end; i++) {
                          pages.push(
                            <PaginationItem key={i}>
                              <PaginationLink
                                onClick={() =>
                                  setNewsCurrentPage(i)
                                }
                                isActive={i === newsCurrentPage}
                                className="cursor-pointer"
                              >
                                {i}
                              </PaginationLink>
                            </PaginationItem>,
                          );
                        }

                        if (showEllipsisEnd) {
                          pages.push(
                            <PaginationItem key="ellipsis-end">
                              <PaginationEllipsis />
                            </PaginationItem>,
                          );
                        }

                        // Always show last page
                        pages.push(
                          <PaginationItem key={totalPages}>
                            <PaginationLink
                              onClick={() =>
                                setNewsCurrentPage(totalPages)
                              }
                              isActive={
                                totalPages === newsCurrentPage
                              }
                              className="cursor-pointer"
                            >
                              {totalPages}
                            </PaginationLink>
                          </PaginationItem>,
                        );
                      }

                      return pages;
                    })()}

                    <PaginationItem>
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() =>
                          setNewsCurrentPage(
                            Math.min(
                              totalPages,
                              newsCurrentPage + 1,
                            ),
                          )
                        }
                        disabled={
                          newsCurrentPage === totalPages
                        }
                        className="gap-1"
                      >
                        <span className="hidden sm:inline">
                          下一页
                        </span>
                        <ArrowRight className="w-4 h-4" />
                      </Button>
                    </PaginationItem>

                    <PaginationItem>
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() =>
                          setNewsCurrentPage(totalPages)
                        }
                        disabled={
                          newsCurrentPage === totalPages
                        }
                        className="gap-1"
                      >
                        <span className="hidden sm:inline">
                          尾页
                        </span>
                        <ChevronsRight className="w-4 h-4" />
                      </Button>
                    </PaginationItem>
                  </PaginationContent>
                </Pagination>

                {/* Jump to Page */}
                <div className="flex items-center gap-2">
                  <span className="text-sm text-muted-foreground whitespace-nowrap">
                    跳转到
                  </span>
                  <Input
                    type="number"
                    min={1}
                    max={totalPages}
                    value={newsCurrentPage}
                    onChange={(e) => {
                      const page = parseInt(e.target.value);
                      if (page >= 1 && page <= totalPages) {
                        setNewsCurrentPage(page);
                      }
                    }}
                    className="w-16 h-9"
                  />
                  <span className="text-sm text-muted-foreground whitespace-nowrap">
                    / {totalPages} 页
                  </span>
                </div>
              </div>
            )}
          </div>
        </section>

        {/* Footer */}
        <footer className="py-12 bg-[#637951] text-white/80">
          <div className="container mx-auto px-4">
            <div className="grid md:grid-cols-4 gap-8 mb-8">
              <div>
                <div className="flex items-center gap-2 mb-4">
                  <Leaf className="w-6 h-6 text-[#EEDC96]" />
                  <span className="text-white">{websiteConfig?.websiteName || '荒野保护区'}</span>
                </div>
                <p className="text-sm">
                  {websiteConfig?.footerIntro || '致力于保护生物多样性，为后代激发保护意识。'}
                </p>
              </div>
              <div>
                <h4 className="text-[#EEDC96] mb-4">
                  快速链接
                </h4>
                <ul className="space-y-2 text-sm">
                  <li>
                    <button
                      onClick={() => setCurrentPage("about")}
                      className="hover:text-[#7BC5E3] transition-colors"
                    >
                      关于我们
                    </button>
                  </li>
                  <li>
                    <a
                      href="#"
                      className="hover:text-[#7BC5E3] transition-colors"
                    >
                      研究项目
                    </a>
                  </li>
                  <li>
                    <a
                      href="#"
                      className="hover:text-[#7BC5E3] transition-colors"
                    >
                      出版物
                    </a>
                  </li>
                </ul>
              </div>
              <div>
                <h4 className="text-[#EEDC96] mb-4">参观</h4>
                <ul className="space-y-2 text-sm">
                  <li>
                    <a
                      href="#"
                      className="hover:text-[#7BC5E3] transition-colors"
                    >
                      计划您的行程
                    </a>
                  </li>
                  <li>
                    <a
                      href="#"
                      className="hover:text-[#7BC5E3] transition-colors"
                    >
                      教育项目
                    </a>
                  </li>
                  <li>
                    <a
                      href="#"
                      className="hover:text-[#7BC5E3] transition-colors"
                    >
                      志愿者
                    </a>
                  </li>
                </ul>
              </div>
              <div>
                <h4 className="text-[#EEDC96] mb-4">
                  联系方式
                </h4>
                <ul className="space-y-2 text-sm">
                  <li>{websiteConfig?.contactEmail || 'info@wildernessreserve.org'}</li>
                  <li>{websiteConfig?.contactPhone || '(555) 123-4567'}</li>
                  <li>{websiteConfig?.openHours || '每日开放：上午8点 - 下午6点'}</li>
                </ul>
              </div>
            </div>
            <div className="pt-8 border-t border-white/20 text-center text-sm">
              <p>
                {websiteConfig?.copyrightText || '© 2025 荒野生物多样性保护区。保留所有权利。'}
              </p>
            </div>
          </div>
        </footer>
      </div>
    );
  }

  // About page
  if (currentPage === "about") {
    return (
      <AboutPage
        onBack={handleBackToHome}
        onNavigate={(page) => setCurrentPage(page)}
        user={user}
        onAuthClick={() => setAuthDialogOpen(true)}
        onLogout={() => setUser(null)}
        onSpeciesFilterChange={handleSpeciesFilterChange}
        searchQuery={searchQuery}
        onSearchChange={setSearchQuery}
      />
    );
  }

  if (currentPage === "news-detail" && selectedNewsId) {
    console.log('Debug - selectedNewsId:', selectedNewsId, 'type:', typeof selectedNewsId);
    console.log('Debug - newsArticles count:', newsArticles.length);
    console.log('Debug - newsArticles ids:', newsArticles.map(a => `${a.id}(${typeof a.id})`));

    const article = newsArticles.find(
      (a) => {
        const match = a.id === parseInt(selectedNewsId) || a.id === Number(selectedNewsId) || a.id.toString() === selectedNewsId;
        console.log(`Debug - comparing article.id ${a.id}(${typeof a.id}) with selectedNewsId ${selectedNewsId}: ${match}`);
        return match;
      }
    );

    console.log('Debug - found article:', article ? article.title : 'NOT FOUND');

    if (article) {
      return (
        <NewsDetailPage
          article={article}
          onBack={handleBackFromNewsDetail}
          onNavigate={(page) => setCurrentPage(page)}
          user={user}
          onAuthClick={() => setAuthDialogOpen(true)}
          onLogout={() => setUser(null)}
          onSpeciesFilterChange={handleSpeciesFilterChange}
          searchQuery={searchQuery}
          onSearchChange={setSearchQuery}
          websiteConfig={websiteConfig}
        />
      );
    } else {
      // 找不到文章，返回首页
      console.error('News article not found, redirecting to home');
      setCurrentPage("home");
      return null;
    }
  }

  if (currentPage === "species-detail" && selectedSpeciesDetail) {
    // 使用API获取的详情数据
    const species = selectedSpeciesDetail;
    // 转换数据格式以适配SpeciesDetailPage
    const detailPageSpecies = {
      ...species,
      // 转换形态特征为数组
      morphologicalCharacteristics: species.morphology
        ? species.morphology.split(/[。；;]/).filter((s: string) => s.trim())
        : [],
      // 字段名映射
      class: species.clazz,
      order: species.orderName,
      distribution: species.distributionDescription,
      habitatCharacteristics: species.habitat,
      // additionalImages已经由API返回
      additionalImages: species.additionalImages || [],
    };

    return (
      <SpeciesDetailPage
        species={detailPageSpecies}
        onBack={handleBackFromSpeciesDetail}
        onNavigate={(page) => setCurrentPage(page)}
        user={user}
        onAuthClick={() => setAuthDialogOpen(true)}
        onLogout={() => setUser(null)}
        searchQuery={searchQuery}
        onSearchChange={setSearchQuery}
        onSpeciesFilterChange={setSpeciesFilter}
        websiteConfig={websiteConfig}
      />
    );
  }

  // 加载状态
  if (speciesLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-background">
        <div className="text-center">
          <div className="text-2xl font-bold mb-4">加载中...</div>
          <div className="text-muted-foreground">正在加载物种数据</div>
        </div>
      </div>
    );
  }

  // Home Page
  return (
    <div className="min-h-screen bg-background">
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
                onClick={() => setCurrentPage("home")}
                className={`text-sm hover:text-[#637951] transition-colors ${currentPage === "home" ? "text-[#637951]" : "text-gray-700"}`}
              >
                首页
              </button>

              {/* Species Dropdown */}
              <DropdownMenu>
                <DropdownMenuTrigger
                  className={`text-sm hover:text-[#637951] transition-colors flex items-center gap-1 ${currentPage === "species" || currentPage === "species-detail" ? "text-[#637951]" : "text-gray-700"}`}
                >
                  物种
                  <ChevronDown className="w-3 h-3" />
                </DropdownMenuTrigger>
                <DropdownMenuContent>
                  <DropdownMenuItem
                    onClick={() =>
                      handleSpeciesFilterChange("protected")
                    }
                  >
                    保护物种
                  </DropdownMenuItem>
                  <DropdownMenuItem
                    onClick={() =>
                      handleSpeciesFilterChange("all")
                    }
                  >
                    全部物种
                  </DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>

              <button
                onClick={() => setCurrentPage("news")}
                className={`text-sm hover:text-[#637951] transition-colors ${currentPage === "news" ? "text-[#637951]" : "text-gray-700"}`}
              >
                新闻
              </button>
              <button
                onClick={() => setCurrentPage("about")}
                className={`text-sm hover:text-[#637951] transition-colors ${currentPage === "about" ? "text-[#637951]" : "text-gray-700"}`}
              >
                关于
              </button>

              {/* Search Section */}
              <div className="ml-4 pl-4 border-l border-gray-300 flex items-center gap-2">
                <div className="relative">
                  <Search className="w-4 h-4 absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-500" />
                  <Input
                    type="text"
                    placeholder="全局搜索物种、新闻..."
                    value={searchQuery}
                    onChange={(e) =>
                      setSearchQuery(e.target.value)
                    }
                    className="pl-9 pr-9 py-1.5 w-64 bg-white border-gray-300 text-sm focus:border-[#637951] focus:ring-[#637951]"
                  />
                  {searchQuery && (
                    <button
                      onClick={() => setSearchQuery("")}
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

      {/* Hero Section */}
      <section
        id="home"
        className="relative h-[600px] bg-cover bg-center flex items-center overflow-hidden"
      >
        {/* Background Images with Fade Effect */}
        {heroImages.map((image, index) => (
          <div
            key={index}
            className="absolute inset-0 bg-cover bg-center transition-opacity duration-1000"
            style={{
              backgroundImage: `linear-gradient(rgba(0,0,0,0.4), rgba(0,0,0,0.4)), url('${image}')`,
              opacity: currentImageIndex === index ? 1 : 0,
              zIndex: currentImageIndex === index ? 1 : 0,
            }}
          />
        ))}

        {/* Content */}
        <div className="container mx-auto px-4 text-white relative z-10">
          <h1 className="text-white mb-4 max-w-3xl text-5xl">
            {websiteConfig?.bannerTitle || '保护自然多样性，珍爱每一个物种'}
          </h1>
          <p className="text-white/90 mb-8 max-w-2xl text-xl">
            {websiteConfig?.bannerSubtitle || '探索我们受保护荒野区域的丰富生物多样性，这里是数百种植物、动物和昆虫的家园。'}
          </p>
          <div className="flex gap-4">
            <Button
              size="lg"
              className="bg-[#637951] hover:bg-[#4d5d3e]"
              onClick={() => setCurrentPage("species")}
            >
              探索物种
            </Button>
            <Button
              size="lg"
              variant="outline"
              className="bg-white text-black border-white hover:bg-white/90"
              onClick={() => setCurrentPage("about")}
            >
              关于保护区
            </Button>
          </div>
        </div>

        {/* Slideshow Indicators */}
        <div className="absolute bottom-8 left-1/2 transform -translate-x-1/2 flex gap-2 z-10">
          {heroImages.map((_, index) => (
            <button
              key={index}
              onClick={() => setCurrentImageIndex(index)}
              className={`w-2 h-2 rounded-full transition-all duration-300 ${currentImageIndex === index
                ? "bg-white w-8"
                : "bg-white/50 hover:bg-white/75"
                }`}
              aria-label={`跳转到第 ${index + 1} 张幻灯片`}
            />
          ))}
        </div>
      </section>

      {/* Reserve Information Section - Redesigned */}
      <section className="py-16 bg-white">
        <div className="container mx-auto px-4">
          <div className="max-w-7xl mx-auto">
            <div className="grid md:grid-cols-5 gap-8">
              {/* Left Column - 40% */}
              <div className="md:col-span-2">
                <h2 className="mb-4 text-3xl">保护区信息</h2>
                <p className="text-muted-foreground mb-8 text-lg">
                  {websiteConfig?.reserveIntro || '荒野生物多样性保护区成立于1985年，是一个致力于保护本地物种及其栖息地的自然保护区。'}
                </p>

                {/* Menu List */}
                <div className="space-y-2">
                  <button
                    onClick={() =>
                      setSelectedReserveInfo("hours")
                    }
                    className={`w-full text-left px-4 py-3 rounded-lg transition-all relative ${selectedReserveInfo === "hours"
                      ? "bg-[#f5f3ef]"
                      : "hover:bg-[#fafaf9]"
                      }`}
                  >
                    {selectedReserveInfo === "hours" && (
                      <div className="absolute left-0 top-0 bottom-0 w-1 bg-[#637951] rounded-l-lg" />
                    )}
                    <div className="flex items-center gap-3 ml-2">
                      <Clock
                        className={`w-5 h-5 ${selectedReserveInfo === "hours" ? "text-[#637951]" : "text-gray-600"}`}
                      />
                      <span
                        className={
                          selectedReserveInfo === "hours"
                            ? "text-[#637951]"
                            : ""
                        }
                      >
                        开放时间
                      </span>
                    </div>
                  </button>

                  <button
                    onClick={() =>
                      setSelectedReserveInfo("location")
                    }
                    className={`w-full text-left px-4 py-3 rounded-lg transition-all relative ${selectedReserveInfo === "location"
                      ? "bg-[#f5f3ef]"
                      : "hover:bg-[#fafaf9]"
                      }`}
                  >
                    {selectedReserveInfo === "location" && (
                      <div className="absolute left-0 top-0 bottom-0 w-1 bg-[#637951] rounded-l-lg" />
                    )}
                    <div className="flex items-center gap-3 ml-2">
                      <MapPin
                        className={`w-5 h-5 ${selectedReserveInfo === "location" ? "text-[#637951]" : "text-gray-600"}`}
                      />
                      <span
                        className={
                          selectedReserveInfo === "location"
                            ? "text-[#637951]"
                            : ""
                        }
                      >
                        地理位置
                      </span>
                    </div>
                  </button>

                  <button
                    onClick={() =>
                      setSelectedReserveInfo("contact")
                    }
                    className={`w-full text-left px-4 py-3 rounded-lg transition-all relative ${selectedReserveInfo === "contact"
                      ? "bg-[#f5f3ef]"
                      : "hover:bg-[#fafaf9]"
                      }`}
                  >
                    {selectedReserveInfo === "contact" && (
                      <div className="absolute left-0 top-0 bottom-0 w-1 bg-[#637951] rounded-l-lg" />
                    )}
                    <div className="flex items-center gap-3 ml-2">
                      <Phone
                        className={`w-5 h-5 ${selectedReserveInfo === "contact" ? "text-[#637951]" : "text-gray-600"}`}
                      />
                      <span
                        className={
                          selectedReserveInfo === "contact"
                            ? "text-[#637951]"
                            : ""
                        }
                      >
                        联系方式
                      </span>
                    </div>
                  </button>
                </div>

                {/* More Info Button */}
                <div className="mt-6">
                  <Button
                    size="lg"
                    className="w-full bg-[#637951] hover:bg-[#4d5d3e]"
                    onClick={() => setCurrentPage("about")}
                  >
                    <Info className="w-4 h-4 mr-2" />
                    查看完整保护区信息
                  </Button>
                </div>
              </div>

              {/* Right Column - 60% */}
              <div className="md:col-span-3">
                <div className="relative h-[400px] rounded-2xl overflow-hidden">
                  {/* Background Image */}
                  <div
                    className="absolute inset-0 bg-cover bg-center"
                    style={{
                      backgroundImage: `url('${websiteConfig?.reserveInfoBackgroundImage || 'https://images.unsplash.com/photo-1649968689109-c18c862657cf?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxmb3Jlc3QlMjBuYXR1cmUlMjByZXNlcnZlfGVufDF8fHx8MTc2NDQzNTkxNnww&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral'}')`,
                    }}
                  >
                    <div className="absolute inset-0 bg-gradient-to-t from-black/60 via-black/30 to-transparent" />
                  </div>

                  {/* Content Overlay */}
                  <div className="absolute inset-0 flex items-end p-8">
                    {selectedReserveInfo === "hours" && (
                      <div className="bg-white/95 backdrop-blur-sm rounded-xl p-6 w-full max-w-md">
                        <div className="flex items-center gap-3 mb-4">
                          <div className="p-2 rounded-lg bg-[#f5f3ef]">
                            <Clock className="w-6 h-6 text-[#637951]" />
                          </div>
                          <h3>开放时间</h3>
                        </div>
                        <div className="space-y-3">
                          <div>
                            <p className="text-muted-foreground" style={{ whiteSpace: 'pre-line' }}>
                              {websiteConfig?.openHours || '每日：上午 8:00 - 下午 6:00\n最后入园时间：下午 5:00'}
                            </p>
                          </div>
                        </div>
                      </div>
                    )}

                    {selectedReserveInfo === "location" && (
                      <div className="bg-white/95 backdrop-blur-sm rounded-xl p-6 w-full max-w-md">
                        <div className="flex items-center gap-3 mb-4">
                          <div className="p-2 rounded-lg bg-blue-100">
                            <MapPin className="w-6 h-6 text-blue-600" />
                          </div>
                          <h3>地理位置</h3>
                        </div>
                        <div className="space-y-3">
                          <div>
                            <p className="text-muted-foreground" style={{ whiteSpace: 'pre-line' }}>
                              {websiteConfig?.reserveAddress || '荒野保护区，生态保护中心\n123 Nature Way, Wilderness County'}
                            </p>
                          </div>
                        </div>
                      </div>
                    )}

                    {selectedReserveInfo === "contact" && (
                      <div className="bg-white/95 backdrop-blur-sm rounded-xl p-6 w-full max-w-md">
                        <div className="flex items-center gap-3 mb-4">
                          <div className="p-2 rounded-lg bg-purple-100">
                            <Phone className="w-6 h-6 text-purple-600" />
                          </div>
                          <h3>联系方式</h3>
                        </div>
                        <div className="space-y-3">
                          <div>
                            <p className="text-sm text-muted-foreground mb-1">
                              电话
                            </p>
                            <p>{websiteConfig?.contactPhone || '(555) 123-4567'}</p>
                          </div>
                          <div>
                            <p className="text-sm text-muted-foreground mb-1">
                              电子邮件
                            </p>
                            <p>{websiteConfig?.contactEmail || 'info@wildernessreserve.org'}</p>
                          </div>
                        </div>
                      </div>
                    )}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Stats Section */}
      <section className="py-16 bg-gray-50">
        <div className="container mx-auto px-4">
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
            {/* 图标映射 */}
            {(() => {
              const iconMap: { [key: string]: any } = {
                leaf: Leaf,
                trees: Trees,
                users: Users,
                shield: Shield,
                bird: Bird,
                rabbit: Rabbit,
                bug: Bug,
                "map-pin": MapPin,
                calendar: Calendar,
                sprout: Sprout,
              };

              const getIcon = (iconName?: string) => {
                return iconName ? iconMap[iconName.toLowerCase()] || Leaf : Leaf;
              };

              return (
                <>
                  <StatCard
                    title={websiteConfig?.statCard1Title || "物种总数"}
                    value=""
                    description={websiteConfig?.statCard1Description || "450+ 在保护区记录在册"}
                    icon={getIcon(websiteConfig?.statCard1Icon)}
                    iconColor={websiteConfig?.statCard1IconColor || "bg-[#637951] text-white"}
                    imageUrl={websiteConfig?.statCard1Image || "https://images.unsplash.com/photo-1721010403716-b96bbbad0e42?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHx3aWxkbGlmZSUyMGJpb2RpdmVyc2l0eSUyMG5hdHVyZXxlbnwxfHx8fDE3NjQ1ODcyMzJ8MA&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral"}
                  />
                  <StatCard
                    title={websiteConfig?.statCard2Title || "保护面积"}
                    value=""
                    description={websiteConfig?.statCard2Description || "2,500英亩 受保护的荒野"}
                    icon={getIcon(websiteConfig?.statCard2Icon)}
                    iconColor={websiteConfig?.statCard2IconColor || "bg-[#7BC5E3] text-[#1a3a1f]"}
                    imageUrl={websiteConfig?.statCard2Image || "https://images.unsplash.com/photo-1585644013005-a8028ecd0bb6?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxmb3Jlc3QlMjBsYW5kc2NhcGUlMjBhZXJpYWx8ZW58MXx8fHwxNzY0NTg3MjMyfDA&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral"}
                  />
                  <StatCard
                    title={websiteConfig?.statCard3Title || "年访客量"}
                    value=""
                    description={websiteConfig?.statCard3Description || "15,000+ 欢迎自然爱好者"}
                    icon={getIcon(websiteConfig?.statCard3Icon)}
                    iconColor={websiteConfig?.statCard3IconColor || "bg-[#EEDC96] text-[#3d4a35]"}
                    imageUrl={websiteConfig?.statCard3Image || "https://images.unsplash.com/photo-1728932827680-6ff5c5e30f38?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxuYXR1cmUlMjBjb25zZXJ2YXRpb24lMjByZXNlcnZlfGVufDF8fHx8MTc2NDU4NzIzM3ww&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral"}
                  />
                  <StatCard
                    title={websiteConfig?.statCard4Title || "保护项目"}
                    value=""
                    description={websiteConfig?.statCard4Description || "12个活跃 正在进行的研究计划"}
                    icon={getIcon(websiteConfig?.statCard4Icon)}
                    iconColor={websiteConfig?.statCard4IconColor || "bg-[#637951] text-white"}
                    imageUrl={websiteConfig?.statCard4Image || "https://images.unsplash.com/photo-1555237627-74a0c63888fc?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHx3aWxkbGlmZSUyMGNvbnNlcnZhdGlvbiUyMHByb2plY3R8ZW58MXx8fHwxNzY0NjAyODIyfDA&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral"}
                  />
                </>
              );
            })()}
          </div>
        </div>
      </section>

      {/* News Section */}
      <section id="news-section" className="py-16">
        <div className="container mx-auto px-4">
          <div className="text-center mb-12">
            <h2 className="mb-4 text-3xl">最新新闻与更新</h2>
            <p className="text-muted-foreground max-w-2xl mx-auto text-lg">
              了解保护区的保护工作、研究成果和活动信息
            </p>
          </div>

          {/* News Carousel */}
          <div className="relative px-12">
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
              {newsArticles
                .slice(newsCarouselIndex, newsCarouselIndex + 4)
                .map((article) => (
                  <NewsCard
                    key={article.id}
                    id={article.id}
                    title={article.title}
                    date={article.date}
                    category={article.category}
                    excerpt={article.excerpt}
                    image={article.image}
                    onReadMore={(id) =>
                      handleNewsClick(id, "home")
                    }
                  />
                ))}
            </div>

            {/* Navigation Arrows */}
            {newsArticles.length > 4 && (
              <>
                <Button
                  variant="outline"
                  size="icon"
                  className="absolute left-0 top-1/2 -translate-y-1/2 bg-white shadow-lg hover:bg-gray-100 disabled:opacity-50 z-10"
                  onClick={() =>
                    setNewsCarouselIndex(
                      Math.max(0, newsCarouselIndex - 4),
                    )
                  }
                  disabled={newsCarouselIndex === 0}
                >
                  <ArrowLeft className="w-4 h-4" />
                </Button>
                <Button
                  variant="outline"
                  size="icon"
                  className="absolute right-0 top-1/2 -translate-y-1/2 bg-white shadow-lg hover:bg-gray-100 disabled:opacity-50 z-10"
                  onClick={() =>
                    setNewsCarouselIndex(
                      Math.min(
                        newsArticles.length - 4,
                        newsCarouselIndex + 4,
                      ),
                    )
                  }
                  disabled={
                    newsCarouselIndex >= newsArticles.length - 4
                  }
                >
                  <ArrowRight className="w-4 h-4" />
                </Button>
              </>
            )}
          </div>

          <div className="text-center mt-12">
            <Button
              size="lg"
              variant="outline"
              onClick={() => setCurrentPage("news")}
            >
              查看所有新闻
              <ArrowRight className="w-4 h-4 ml-2" />
            </Button>
          </div>
        </div>
      </section>

      {/* Search Results Section */}
      {searchQuery && (
        <section className="py-16 bg-white">
          <div className="container mx-auto px-4">
            <div className="mb-8">
              <h2 className="mb-2 text-3xl">搜索结果</h2>
              <p className="text-muted-foreground text-lg">
                为 "{searchQuery}" 找到以下结果
              </p>
            </div>

            {/* Species Search Results */}
            {(() => {
              // 检查speciesData是否已加载
              if (!speciesData) {
                return (
                  <div className="text-center py-12">
                    <p className="text-muted-foreground text-lg">
                      正在加载数据...
                    </p>
                  </div>
                );
              }

              const allSpecies = [
                ...(speciesData.birds || []),
                ...(speciesData.mammals || []),
                ...(speciesData.plants || []),
                ...(speciesData.insects || []),
                ...(speciesData.amphibians || []),
              ];
              const filteredSpecies = allSpecies.filter(
                (species) =>
                  (species.name || '')
                    .toLowerCase()
                    .includes(searchQuery.toLowerCase()) ||
                  (species.scientificName || '')
                    .toLowerCase()
                    .includes(searchQuery.toLowerCase()) ||
                  (species.description || '')
                    .toLowerCase()
                    .includes(searchQuery.toLowerCase()),
              );

              const filteredNews = newsArticles.filter(
                (news) =>
                  (news.title || '')
                    .toLowerCase()
                    .includes(searchQuery.toLowerCase()) ||
                  (news.excerpt || '')
                    .toLowerCase()
                    .includes(searchQuery.toLowerCase()) ||
                  (news.category || '')
                    .toLowerCase()
                    .includes(searchQuery.toLowerCase()),
              );

              if (
                filteredSpecies.length === 0 &&
                filteredNews.length === 0
              ) {
                return (
                  <div className="text-center py-12">
                    <p className="text-muted-foreground text-lg">
                      未找到相关结果
                    </p>
                  </div>
                );
              }

              return (
                <>
                  {filteredSpecies.length > 0 && (
                    <div className="mb-12">
                      <h3 className="mb-6 text-xl">
                        物种 ({filteredSpecies.length})
                      </h3>
                      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
                        {filteredSpecies
                          .slice(0, 6)
                          .map((species, idx) => (
                            <SpeciesCard
                              key={idx}
                              {...species}
                              onReadMore={(id) => {
                                const category =
                                  speciesData.birds.find(
                                    (s) => s.id === id,
                                  )
                                    ? "birds"
                                    : speciesData.mammals.find(
                                      (s) => s.id === id,
                                    )
                                      ? "mammals"
                                      : speciesData.plants.find(
                                        (s) => s.id === id,
                                      )
                                        ? "plants"
                                        : speciesData.insects.find(
                                          (s) =>
                                            s.id === id,
                                        )
                                          ? "insects"
                                          : "amphibians";
                                handleSpeciesClick(
                                  id,
                                  "home",
                                  category,
                                );
                              }}
                            />
                          ))}
                      </div>
                      {filteredSpecies.length > 6 && (
                        <div className="text-center mt-6">
                          <Button
                            variant="outline"
                            onClick={() =>
                              setCurrentPage("species")
                            }
                          >
                            查看所有{filteredSpecies.length}
                            个物种结果
                          </Button>
                        </div>
                      )}
                    </div>
                  )}

                  {filteredNews.length > 0 && (
                    <div>
                      <h3 className="mb-6 text-xl">
                        新闻 ({filteredNews.length})
                      </h3>
                      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
                        {filteredNews
                          .slice(0, 6)
                          .map((news) => (
                            <NewsCard
                              key={news.id}
                              id={news.id}
                              title={news.title}
                              date={news.date}
                              category={news.category}
                              excerpt={news.excerpt}
                              image={news.image}
                              onReadMore={(id) =>
                                handleNewsClick(id, "home")
                              }
                            />
                          ))}
                      </div>
                      {filteredNews.length > 6 && (
                        <div className="text-center mt-6">
                          <Button
                            variant="outline"
                            onClick={() =>
                              setCurrentPage("news")
                            }
                          >
                            查看所有{filteredNews.length}
                            个新闻结果
                          </Button>
                        </div>
                      )}
                    </div>
                  )}
                </>
              );
            })()}
          </div>
        </section>
      )}

      {/* Featured Species Section */}
      <section
        id="species-section"
        className="py-16 bg-gray-50"
      >
        <div className="container mx-auto px-4">
          <div className="text-center mb-12">
            <h2 className="mb-4 text-3xl">保护和珍稀物种</h2>
            <p className="text-muted-foreground max-w-2xl mx-auto text-lg">
              探索我们保护区内的珍稀和受保护物种。每个物种都在生态系统中扮演着独特而重要的角色。
            </p>
          </div>

          <Tabs
            defaultValue="plants"
            value={activeTab}
            onValueChange={setActiveTab}
            className="w-full"
          >
            <TabsList className="flex w-full max-w-4xl mx-auto mb-8">
              <TabsTrigger
                value="plants"
                className="flex items-center gap-2"
              >
                <Leaf className="w-4 h-4" />
                <span className="hidden sm:inline">植物</span>
              </TabsTrigger>
              <TabsTrigger
                value="birds"
                className="flex items-center gap-2"
              >
                <Bird className="w-4 h-4" />
                <span className="hidden sm:inline">鸟类</span>
              </TabsTrigger>
              <TabsTrigger
                value="mammals"
                className="flex items-center gap-2"
              >
                <Rabbit className="w-4 h-4" />
                <span className="hidden sm:inline">
                  哺乳动物
                </span>
              </TabsTrigger>
              <TabsTrigger
                value="insects"
                className="flex items-center gap-2"
              >
                <Bug className="w-4 h-4" />
                <span className="hidden sm:inline">昆虫</span>
              </TabsTrigger>
              <TabsTrigger
                value="amphibians"
                className="flex items-center gap-2"
              >
                <Trees className="w-4 h-4" />
                <span className="hidden sm:inline">
                  两栖动物
                </span>
              </TabsTrigger>
              <TabsTrigger
                value="fungi"
                className="flex items-center gap-2"
              >
                <Leaf className="w-4 h-4" />
                <span className="hidden sm:inline">
                  真菌
                </span>
              </TabsTrigger>
            </TabsList>

            <TabsContent value="plants">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-6 transition-opacity duration-500">
                {(speciesData?.plants || [])
                  .slice(speciesCarouselIndex * 2, speciesCarouselIndex * 2 + 2)
                  .map((species, idx) => (
                    <SpeciesCard
                      key={`plants-${speciesCarouselIndex}-${idx}`}
                      {...species}
                      onReadMore={(id) =>
                        handleSpeciesClick(id, "home", "plants")
                      }
                    />
                  ))}
              </div>
            </TabsContent>

            <TabsContent value="birds">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-6 transition-opacity duration-500">
                {(speciesData?.birds || [])
                  .slice(speciesCarouselIndex * 2, speciesCarouselIndex * 2 + 2)
                  .map((species, idx) => (
                    <SpeciesCard
                      key={`birds-${speciesCarouselIndex}-${idx}`}
                      {...species}
                      onReadMore={(id) =>
                        handleSpeciesClick(id, "home", "birds")
                      }
                    />
                  ))}
              </div>
            </TabsContent>

            <TabsContent value="mammals">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-6 transition-opacity duration-500">
                {(speciesData?.mammals || [])
                  .slice(speciesCarouselIndex * 2, speciesCarouselIndex * 2 + 2)
                  .map((species, idx) => (
                    <SpeciesCard
                      key={`mammals-${speciesCarouselIndex}-${idx}`}
                      {...species}
                      onReadMore={(id) =>
                        handleSpeciesClick(
                          id,
                          "home",
                          "mammals",
                        )
                      }
                    />
                  ))}
              </div>
            </TabsContent>


            <TabsContent value="insects">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-6 transition-opacity duration-500">
                {(speciesData?.insects || [])
                  .slice(speciesCarouselIndex * 2, speciesCarouselIndex * 2 + 2)
                  .map((species, idx) => (
                    <SpeciesCard
                      key={`insects-${speciesCarouselIndex}-${idx}`}
                      {...species}
                      onReadMore={(id) =>
                        handleSpeciesClick(
                          id,
                          "home",
                          "insects",
                        )
                      }
                    />
                  ))}
              </div>
            </TabsContent>

            <TabsContent value="amphibians">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-6 transition-opacity duration-500">
                {(speciesData?.amphibians || [])
                  .slice(speciesCarouselIndex * 2, speciesCarouselIndex * 2 + 2)
                  .map((species, idx) => (
                    <SpeciesCard
                      key={`amphibians-${speciesCarouselIndex}-${idx}`}
                      {...species}
                      onReadMore={(id) =>
                        handleSpeciesClick(
                          id,
                          "home",
                          "amphibians",
                        )
                      }
                    />
                  ))}
              </div>
            </TabsContent>

            <TabsContent value="fungi">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-6 transition-opacity duration-500">
                {(speciesData?.fungi || [])
                  .slice(speciesCarouselIndex * 2, speciesCarouselIndex * 2 + 2)
                  .map((species, idx) => (
                    <SpeciesCard
                      key={`fungi-${speciesCarouselIndex}-${idx}`}
                      {...species}
                      onReadMore={(id) =>
                        handleSpeciesClick(
                          id,
                          "home",
                          "fungi",
                        )
                      }
                    />
                  ))}
              </div>
            </TabsContent>
          </Tabs>

          <div className="text-center mt-12">
            <Button
              size="lg"
              className="bg-[#637951] hover:bg-[#4d5d3e]"
              onClick={() => setCurrentPage("species")}
            >
              查看所有物种
              <ArrowRight className="w-4 h-4 ml-2" />
            </Button>
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer className="py-12 bg-[#637951] text-white/80">
        <div className="container mx-auto px-4">
          <div className="grid md:grid-cols-4 gap-8 mb-8">
            <div>
              <div className="flex items-center gap-2 mb-4">
                <Leaf className="w-6 h-6 text-[#EEDC96]" />
                <span className="text-white">{websiteConfig?.websiteName || '荒野保护区'}</span>
              </div>
              <p className="text-sm">
                {websiteConfig?.footerIntro || '致力于保护生物多样性，为后代激发保护意识。'}
              </p>
            </div>
            <div>
              <h4 className="text-[#EEDC96] mb-4">快速链接</h4>
              <ul className="space-y-2 text-sm">
                <li>
                  <button
                    onClick={() => setCurrentPage("about")}
                    className="hover:text-[#7BC5E3] transition-colors"
                  >
                    关于我们
                  </button>
                </li>
                <li>
                  <a
                    href="#"
                    className="hover:text-[#7BC5E3] transition-colors"
                  >
                    研究项目
                  </a>
                </li>
                <li>
                  <a
                    href="#"
                    className="hover:text-[#7BC5E3] transition-colors"
                  >
                    出版物
                  </a>
                </li>
              </ul>
            </div>
            <div>
              <h4 className="text-[#EEDC96] mb-4">参观</h4>
              <ul className="space-y-2 text-sm">
                <li>
                  <a
                    href="#"
                    className="hover:text-[#7BC5E3] transition-colors"
                  >
                    计划您的行程
                  </a>
                </li>
                <li>
                  <a
                    href="#"
                    className="hover:text-[#7BC5E3] transition-colors"
                  >
                    教育项目
                  </a>
                </li>
                <li>
                  <a
                    href="#"
                    className="hover:text-[#7BC5E3] transition-colors"
                  >
                    志愿者
                  </a>
                </li>
              </ul>
            </div>
            <div>
              <h4 className="text-[#EEDC96] mb-4">联系方式</h4>
              <ul className="space-y-2 text-sm">
                <li>{websiteConfig?.contactEmail || 'info@wildernessreserve.org'}</li>
                <li>{websiteConfig?.contactPhone || '(555) 123-4567'}</li>
                <li>{websiteConfig?.openHours || '每日开放：上午8点 - 下午6点'}</li>
              </ul>
            </div>
          </div>
          <div className="pt-8 border-t border-white/20 text-center text-sm">
            <p>{websiteConfig?.copyrightText || '© 2025 荒野生物多样性保护区。保留所有权利。'}</p>
          </div>
        </div>
      </footer>
    </div>
  );
}