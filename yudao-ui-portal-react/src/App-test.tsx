import { useState, useEffect } from "react";
import { Button } from "./components/ui/button";
import { getAllSpecies } from "./services/speciesService";
import type { SpeciesData } from "./types/species";

export default function App() {
  const [speciesData, setSpeciesData] = useState<SpeciesData | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // 加载物种数据
  useEffect(() => {
    getAllSpecies()
      .then(data => {
        console.log('Loaded species data:', data);
        setSpeciesData(data);
        setIsLoading(false);
      })
      .catch(err => {
        console.error('Failed to load species:', err);
        setError(err.message);
        setIsLoading(false);
      });
  }, []);

  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-background">
        <div className="text-center">
          <div className="text-2xl font-bold mb-4">Loading...</div>
          <div className="text-muted-foreground">正在加载物种数据...</div>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-background">
        <div className="text-center text-red-500">
          <div className="text-2xl font-bold mb-4">错误</div>
          <div>{error}</div>
          <Button onClick={() => window.location.reload()} className="mt-4">
            重试
          </Button>
        </div>
      </div>
    );
  }

  if (!speciesData) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-background">
        <div className="text-center">
          <div className="text-2xl font-bold mb-4">无数据</div>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-background p-8">
      <div className="max-w-7xl mx-auto">
        <h1 className="text-4xl font-bold mb-8">荒野生物多样性保护区</h1>
        
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {/* 鸟类 */}
          <div className="border rounded-lg p-6">
            <h2 className="text-2xl font-semibold mb-4">鸟类</h2>
            <p className="text-muted-foreground mb-4">共 {speciesData.birds?.length || 0} 种</p>
            <div className="space-y-2">
              {speciesData.birds?.slice(0, 3).map((species, idx) => (
                <div key={idx} className="text-sm">
                  <div className="font-medium">{species.name}</div>
                  <div className="text-xs text-muted-foreground">{species.scientificName}</div>
                </div>
              ))}
            </div>
          </div>

          {/* 哺乳动物 */}
          <div className="border rounded-lg p-6">
            <h2 className="text-2xl font-semibold mb-4">哺乳动物</h2>
            <p className="text-muted-foreground mb-4">共 {speciesData.mammals?.length || 0} 种</p>
            <div className="space-y-2">
              {speciesData.mammals?.slice(0, 3).map((species, idx) => (
                <div key={idx} className="text-sm">
                  <div className="font-medium">{species.name}</div>
                  <div className="text-xs text-muted-foreground">{species.scientificName}</div>
                </div>
              ))}
            </div>
          </div>

          {/* 植物 */}
          <div className="border rounded-lg p-6">
            <h2 className="text-2xl font-semibold mb-4">植物</h2>
            <p className="text-muted-foreground mb-4">共 {speciesData.plants?.length || 0} 种</p>
            <div className="space-y-2">
              {speciesData.plants?.slice(0, 3).map((species, idx) => (
                <div key={idx} className="text-sm">
                  <div className="font-medium">{species.name}</div>
                  <div className="text-xs text-muted-foreground">{species.scientificName}</div>
                </div>
              ))}
            </div>
          </div>

          {/* 昆虫 */}
          <div className="border rounded-lg p-6">
            <h2 className="text-2xl font-semibold mb-4">昆虫</h2>
            <p className="text-muted-foreground mb-4">共 {speciesData.insects?.length || 0} 种</p>
            <div className="space-y-2">
              {speciesData.insects?.slice(0, 3).map((species, idx) => (
                <div key={idx} className="text-sm">
                  <div className="font-medium">{species.name}</div>
                  <div className="text-xs text-muted-foreground">{species.scientificName}</div>
                </div>
              ))}
            </div>
          </div>

          {/* 两栖动物 */}
          <div className="border rounded-lg p-6">
            <h2 className="text-2xl font-semibold mb-4">两栖动物</h2>
            <p className="text-muted-foreground mb-4">共 {speciesData.amphibians?.length || 0} 种</p>
            <div className="space-y-2">
              {speciesData.amphibians?.slice(0, 3).map((species, idx) => (
                <div key={idx} className="text-sm">
                  <div className="font-medium">{species.name}</div>
                  <div className="text-xs text-muted-foreground">{species.scientificName}</div>
                </div>
              ))}
            </div>
          </div>

          {/* 真菌 */}
          <div className="border rounded-lg p-6">
            <h2 className="text-2xl font-semibold mb-4">真菌</h2>
            <p className="text-muted-foreground mb-4">共 {speciesData.fungi?.length || 0} 种</p>
            <div className="space-y-2">
              {speciesData.fungi?.slice(0, 3).map((species, idx) => (
                <div key={idx} className="text-sm">
                  <div className="font-medium">{species.name}</div>
                  <div className="text-xs text-muted-foreground">{species.scientificName}</div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
