import { Button } from "./ui/button";
import { Badge } from "./ui/badge";
import { ImageWithFallback } from "./figma/ImageWithFallback";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "./ui/dropdown-menu";
import { Input } from "./ui/input";
import { ArrowLeft, Calendar, User, Share2, LogIn, UserCircle, LogOut, Leaf, ChevronDown, Search, X } from "lucide-react";

interface NewsArticle {
  id: string;
  title: string;
  date: string;
  category: string;
  author: string;
  image: string;
  content: string[];
}

interface NewsDetailPageProps {
  article: NewsArticle;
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

export function NewsDetailPage({ article, onBack, onNavigate, user, onAuthClick, onLogout, onSpeciesFilterChange, searchQuery = "", onSearchChange, websiteConfig }: NewsDetailPageProps) {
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
                onClick={() => onNavigate("home")}
                className="text-sm hover:text-[#637951] transition-colors text-gray-700"
              >
                首页
              </button>
              
              {/* Species Dropdown */}
              <DropdownMenu>
                <DropdownMenuTrigger className="text-sm hover:text-[#637951] transition-colors flex items-center gap-1 text-gray-700">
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
                className="text-sm hover:text-[#637951] transition-colors text-[#637951]"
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
                    placeholder="搜索新闻..."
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
            返回新闻列表
          </Button>
        </div>
      </div>

      {/* Article Content */}
      <article className="container mx-auto px-4 py-12 max-w-4xl">
        {/* Article Header */}
        <div className="mb-8">
          <div className="flex items-center gap-3 mb-4 flex-wrap">
            <Badge variant="secondary" className="text-sm">
              {article.category}
            </Badge>
            <div className="flex items-center gap-2 text-sm text-muted-foreground">
              <Calendar className="w-4 h-4" />
              <span>{article.date}</span>
            </div>
            <div className="flex items-center gap-2 text-sm text-muted-foreground">
              <User className="w-4 h-4" />
              <span>{article.author}</span>
            </div>
          </div>

          <h1 className="mb-6">{article.title}</h1>

          <div className="flex gap-2">
            <Button variant="outline" size="sm">
              <Share2 className="w-4 h-4 mr-2" />
              分享
            </Button>
          </div>
        </div>

        {/* Featured Image */}
        <div className="mb-8 rounded-lg overflow-hidden">
          <ImageWithFallback
            src={article.image}
            alt={article.title}
            className="w-full h-auto"
          />
        </div>

        {/* Article Body */}
        <div className="prose max-w-none">
          {Array.isArray(article.content) ? (
            article.content.map((paragraph, index) => (
              <p key={index} className="text-muted-foreground mb-4">
                {paragraph}
              </p>
            ))
          ) : (
            <div 
              className="text-muted-foreground" 
              dangerouslySetInnerHTML={{ __html: article.content }}
            />
          )}
        </div>
      </article>
    </div>
  );
}