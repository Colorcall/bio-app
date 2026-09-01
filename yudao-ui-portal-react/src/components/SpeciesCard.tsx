import { Card, CardContent, CardHeader, CardTitle } from "./ui/card";
import { Badge } from "./ui/badge";
import { ImageWithFallback } from "./figma/ImageWithFallback";
import { getImageUrl } from "../services/config";

interface SpeciesCardProps {
  name: string;
  scientificName: string;
  image: string;
  status: "Common" | "Rare" | "Endangered" | "Protected";
  morphology?: string;      // 形态特征
  kingdom?: string;          // 界
  phylum?: string;           // 门
  clazz?: string;            // 纲
  orderName?: string;        // 目
  family?: string;           // 科
  genus?: string;            // 属
  onReadMore?: (name: string) => void;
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

export function SpeciesCard({
  name,
  scientificName,
  image,
  status,
  morphology,
  phylum,
  clazz,
  orderName,
  family,
  onReadMore,
}: SpeciesCardProps) {
  return (
    <Card
      className="overflow-hidden hover:shadow-lg transition-shadow cursor-pointer"
      onClick={() => onReadMore?.(name)}
    >
      <div className="aspect-[4/3] overflow-hidden bg-gray-100">
        <ImageWithFallback
          src={getImageUrl(image)}
          alt={name}
          className="w-full h-full object-cover hover:scale-105 transition-transform duration-300"
        />
      </div>
      <CardHeader>
        <div className="flex items-start justify-between gap-2">
          <CardTitle className="text-2xl">{name}</CardTitle>
          <Badge variant="outline" className={statusColors[status]}>
            {statusLabels[status]}
          </Badge>
        </div>
        <p className="text-muted-foreground italic">{scientificName}</p>
      </CardHeader>
      <CardContent className="space-y-2">
        {morphology && (
          <div className="flex items-center gap-2 text-sm">
            <span className="text-muted-foreground">形态特征：</span>
            <span className="line-clamp-2">{morphology}</span>
          </div>
        )}
        {(phylum || clazz || orderName || family) && (
          <div className="text-sm space-y-1">
            <div className="text-muted-foreground text-xs mb-1">分类信息</div>
            <div className="text-xs text-muted-foreground">
              {phylum && <span>门: {phylum} </span>}
              {clazz && <span>纲: {clazz} </span>}
              {orderName && <span>目: {orderName} </span>}
              {family && <span>科: {family}</span>}
            </div>
          </div>
        )}
      </CardContent>
    </Card>
  );
}