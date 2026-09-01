import { Card, CardContent, CardHeader, CardTitle } from "./ui/card";
import { Badge } from "./ui/badge";
import { ImageWithFallback } from "./figma/ImageWithFallback";
import { Calendar, ArrowRight } from "lucide-react";

interface NewsCardProps {
  id: string;
  title: string;
  date: string;
  category: string;
  excerpt: string;
  image: string;
  onReadMore: (id: string) => void;
}

export function NewsCard({
  id,
  title,
  date,
  category,
  excerpt,
  image,
  onReadMore,
}: NewsCardProps) {
  return (
    <Card 
      className="overflow-hidden hover:shadow-lg transition-shadow h-full flex flex-col cursor-pointer"
      onClick={() => onReadMore(id)}
    >
      <div className="aspect-[16/9] overflow-hidden bg-gray-100">
        <ImageWithFallback
          src={image}
          alt={title}
          className="w-full h-full object-cover hover:scale-105 transition-transform duration-300"
        />
      </div>
      <CardHeader>
        <div className="flex items-center gap-2 mb-2">
          <Badge variant="secondary">{category}</Badge>
          <div className="flex items-center gap-1 text-sm text-muted-foreground">
            <Calendar className="w-3 h-3" />
            <span>{date}</span>
          </div>
        </div>
        <CardTitle className="line-clamp-2">{title}</CardTitle>
      </CardHeader>
      <CardContent className="flex-1 flex flex-col">
        <p className="text-muted-foreground line-clamp-3 mb-4">{excerpt}</p>
        <div className="mt-auto self-start group flex items-center text-sm">
          <span>阅读更多</span>
          <ArrowRight className="w-4 h-4 ml-2 group-hover:translate-x-1 transition-transform" />
        </div>
      </CardContent>
    </Card>
  );
}