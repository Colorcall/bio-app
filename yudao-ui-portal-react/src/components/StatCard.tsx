import { Card, CardContent } from "./ui/card";
import { LucideIcon } from "lucide-react";
import { ImageWithFallback } from "./figma/ImageWithFallback";

interface StatCardProps {
  title: string;
  value: string;
  description: string;
  icon: LucideIcon;
  iconColor: string;
  imageUrl?: string; // 添加可选的图片URL属性
}

export function StatCard({
  title,
  value,
  description,
  icon: Icon,
  iconColor,
  imageUrl,
}: StatCardProps) {
  return (
    <Card className="overflow-hidden group hover:shadow-lg transition-shadow duration-300">
      <CardContent className="p-0">
        {imageUrl ? (
          // 使用图片的新设计（毛玻璃效果）
          <div className="relative h-64">
            {/* 背景图片 */}
            <ImageWithFallback
              src={imageUrl}
              alt={title}
              className="w-full h-full object-cover"
            />
            {/* 毛玻璃叠加层 */}
            <div className="absolute inset-0 bg-black/20" />
            {/* 内容容器 - 毛玻璃效果 */}
            <div className="absolute inset-0 p-6 flex flex-col justify-end">
              <div className="backdrop-blur-sm bg-white/20 rounded-xl p-5 border border-white/30 shadow-lg">
                <div className={`inline-flex p-3 rounded-lg ${iconColor} mb-3 w-fit shadow-md`}>
                  <Icon className="w-6 h-6" />
                </div>
                <p className="text-white text-sm font-medium drop-shadow-md">{title}</p>
                <h3 className="mt-1 text-white drop-shadow-md">{value}</h3>
                <p className="text-sm text-white/95 mt-1 drop-shadow-md">{description}</p>
              </div>
            </div>
          </div>
        ) : (
          // 原来的图标设计（作为后备）
          <div className="pt-6 pb-6 px-6">
            <div className="flex items-start gap-4">
              <div className={`p-3 rounded-lg ${iconColor}`}>
                <Icon className="w-6 h-6" />
              </div>
              <div className="flex-1">
                <p className="text-muted-foreground">{title}</p>
                <h3 className="mt-1">{value}</h3>
                <p className="text-sm text-muted-foreground mt-1">{description}</p>
              </div>
            </div>
          </div>
        )}
      </CardContent>
    </Card>
  );
}