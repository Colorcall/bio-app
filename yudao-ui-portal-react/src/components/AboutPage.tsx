import { Button } from "./ui/button";
import { Card, CardContent } from "./ui/card";
import { ImageWithFallback } from "./figma/ImageWithFallback";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "./ui/tabs";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "./ui/dropdown-menu";
import {
  ArrowLeft,
  MapPin,
  Clock,
  Phone,
  Mail,
  Calendar,
  Users,
  Leaf,
  Trees,
  Award,
  Shield,
  Target,
  Eye,
  Heart,
  LogIn,
  UserCircle,
  LogOut,
  ChevronDown,
  Search,
  X,
} from "lucide-react";
import { Input } from "./ui/input";
import { useWebsiteConfig } from "../hooks/useWebsiteConfig";

interface AboutPageProps {
  onBack: () => void;
  onNavigate: (page: "home" | "species" | "news" | "about") => void;
  user: { name: string; email: string } | null;
  onAuthClick: () => void;
  onLogout: () => void;
  onSpeciesFilterChange?: (filter: "all" | "protected") => void;
  searchQuery?: string;
  onSearchChange?: (query: string) => void;
}

export function AboutPage({ onBack, onNavigate, user, onAuthClick, onLogout, onSpeciesFilterChange, searchQuery = "", onSearchChange }: AboutPageProps) {
  const { config: websiteConfig } = useWebsiteConfig();
  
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
                className="text-sm hover:text-[#637951] transition-colors text-gray-700"
              >
                新闻
              </button>
              <button
                onClick={() => onNavigate("about")}
                className="text-sm hover:text-[#637951] transition-colors text-[#637951]"
              >
                关于
              </button>
              
              {/* Search Section */}
              <div className="ml-4 pl-4 border-l border-gray-300 flex items-center gap-2">
                <div className="relative">
                  <Search className="w-4 h-4 absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-500" />
                  <Input
                    type="text"
                    placeholder="搜索..."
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

      {/* Page Header */}
      <div className="bg-white border-b">
        <div className="container mx-auto px-4 py-8">
          <h1 className="mb-2">关于{websiteConfig?.websiteName || '荒野国家级自然保护区'}</h1>
          <p className="text-muted-foreground">
            {websiteConfig?.aboutSubtitle || '国家级自然保护区 - 信息与访客指南'}
          </p>
        </div>
      </div>

      {/* Hero Image */}
      <div className="relative h-[400px] overflow-hidden">
        <ImageWithFallback
          src={websiteConfig?.aboutPageHeroImage || "https://images.unsplash.com/photo-1649968689109-c18c862657cf?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxuYXR1cmUlMjByZXNlcnZlJTIwbGFuZHNjYXBlfGVufDF8fHx8MTc2MTYzMTg1OXww&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral"}
          alt="Nature Reserve"
          className="w-full h-full object-cover"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-black/60 to-transparent" />
      </div>

      {/* Main Content */}
      <div className="container mx-auto px-4 py-12">
        {/* Quick Info Cards */}
        <div className="grid md:grid-cols-3 gap-6 -mt-20 relative z-10 mb-12">
          <Card className="bg-white shadow-lg">
            <CardContent className="pt-6">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-2 rounded-lg bg-green-100">
                  <Clock className="w-5 h-5 text-green-600" />
                </div>
                <h3>开放时间</h3>
              </div>
              <p className="text-muted-foreground" style={{ whiteSpace: 'pre-line' }}>
                {websiteConfig?.openHours || '每日：上匈8:00 - 下午6:00\n最后入园时间：下午5:00'}
              </p>
            </CardContent>
          </Card>

          <Card className="bg-white shadow-lg">
            <CardContent className="pt-6">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-2 rounded-lg bg-blue-100">
                  <MapPin className="w-5 h-5 text-blue-600" />
                </div>
                <h3>位置</h3>
              </div>
              <p className="text-muted-foreground" style={{ whiteSpace: 'pre-line' }}>
                {websiteConfig?.reserveAddress || '荒野保护区，生态保护中心\n123 Nature Way, Wilderness County'}
              </p>
            </CardContent>
          </Card>

          <Card className="bg-white shadow-lg">
            <CardContent className="pt-6">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-2 rounded-lg bg-purple-100">
                  <Phone className="w-5 h-5 text-purple-600" />
                </div>
                <h3>联系方式</h3>
              </div>
              <p className="text-muted-foreground">
                {websiteConfig?.contactPhone || '(555) 123-4567'}
                <br />
                {websiteConfig?.contactEmail || 'info@wildernessreserve.org'}
              </p>
            </CardContent>
          </Card>
        </div>

        {/* About Content */}
        <div className="max-w-6xl mx-auto mb-16">
          {/* About Section */}
          <div className="mb-16">
            <h2 className="mb-6">关于{websiteConfig?.websiteName || '国家级自然保护区'}</h2>
            <div className="prose max-w-none">
              <p className="text-muted-foreground" style={{ whiteSpace: 'pre-line' }}>
                {websiteConfig?.aboutContent || '荒野国家级自然保护区致力于保护和维护我们地区独特的生物多样性。我们的保护区覆盖5,000多公顷的原始栖息地，为2,847多种物种提供庇护所。'}
              </p>
            </div>
          </div>

          {/* Mission, Vision, Values */}
          <div className="grid md:grid-cols-3 gap-8 mb-16">
            <Card className="border-green-200 bg-green-50">
              <CardContent className="pt-6">
                <div className="flex items-center gap-2 mb-4">
                  <Target className="w-6 h-6 text-green-600" />
                  <h3>我们的使命</h3>
                </div>
                <p className="text-muted-foreground" style={{ whiteSpace: 'pre-line' }}>
                  {websiteConfig?.mission || '紧跟"保护优先、科学管理、合理利用、持续发展"的原则，致力于打造国一流的湿地生态保护区。'}
                </p>
              </CardContent>
            </Card>

            <Card className="border-blue-200 bg-blue-50">
              <CardContent className="pt-6">
                <div className="flex items-center gap-2 mb-4">
                  <Eye className="w-6 h-6 text-blue-600" />
                  <h3>我们的愿景</h3>
                </div>
                <p className="text-muted-foreground" style={{ whiteSpace: 'pre-line' }}>
                  {websiteConfig?.vision || '一个自然生态系统繁荣、生物多样性蓬勃发展、人类与自然和谐共处的世界。'}
                </p>
              </CardContent>
            </Card>

            <Card className="border-purple-200 bg-purple-50">
              <CardContent className="pt-6">
                <div className="flex items-center gap-2 mb-4">
                  <Heart className="w-6 h-6 text-purple-600" />
                  <h3>我们的价值观</h3>
                </div>
                <p className="text-muted-foreground" style={{ whiteSpace: 'pre-line' }}>
                  {websiteConfig?.coreValues || '保护、科学卓越、环境管理、公众教育和社区参与。'}
                </p>
              </CardContent>
            </Card>
          </div>
        </div>

        {/* Contact Section */}
        <div className="max-w-4xl mx-auto">
          <Card className="bg-green-50 border-green-200">
            <CardContent className="pt-6">
              <div className="text-center">
                <h3 className="mb-4">有疑问？</h3>
                <p className="text-muted-foreground mb-6">
                  我们的团队随时为您规划行程并解答任何问题。
                </p>
                <div className="flex gap-4 justify-center flex-wrap">
                  <button 
                    className="inline-flex items-center justify-center gap-2 h-9 px-4 py-2 rounded-md transition-all"
                    style={{ backgroundColor: 'white', color: '#16a34a', border: '1px solid #16a34a' }}
                  >
                    <Calendar className="w-4 h-4" />
                    预订导览
                  </button>
                  <button 
                    className="inline-flex items-center justify-center gap-2 h-9 px-4 py-2 rounded-md transition-all"
                    style={{ backgroundColor: 'white', color: '#16a34a', border: '1px solid #16a34a' }}
                  >
                    <Phone className="w-4 h-4" />
                    电话咨询
                  </button>
                  <button 
                    className="inline-flex items-center justify-center gap-2 h-9 px-4 py-2 rounded-md transition-all"
                    style={{ backgroundColor: 'white', color: '#16a34a', border: '1px solid #16a34a' }}
                  >
                    <Mail className="w-4 h-4" />
                    邮件咨询
                  </button>
                </div>
              </div>
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}