"""
数据服务

从Java后端获取生物多样性数据
"""

import math
from typing import Optional, List, Dict, Any
from datetime import datetime, timedelta
from collections import Counter

from app.core.logging import get_logger
from app.core.config import settings
from app.core.http_client import get_java_client
from app.core.tenant import TenantContext
from app.models.analysis import SpeciesData, SurveyData, BiodiversityMetrics


logger = get_logger(__name__)


class DataService:
    """
    数据服务
    
    从Java后端获取数据，计算生物多样性指标
    """
    
    def __init__(self):
        self.java_client = get_java_client()
    
    async def get_species_list(
        self,
        species_ids: Optional[List[int]] = None,
        category: Optional[str] = None,
        tenant_id: int = None,
        token: str = None
    ) -> List[SpeciesData]:
        """
        获取物种列表
        
        从Java后端API获取，失败时返回模拟数据
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        try:
            # 尝试从Java后端获取
            params = {}
            if species_ids:
                params["ids"] = ",".join(map(str, species_ids))
            if category:
                params["category"] = category
            
            response = await self.java_client.get(
                "/admin-api/biodiversity/species/list",
                params=params,
                token=token,
                tenant_id=tenant_id
            )
            
            data = response.json()
            if data.get("code") == 0 and data.get("data"):
                return [SpeciesData(**item) for item in data["data"]]
                
        except Exception as e:
            logger.warning(f"Failed to fetch species from Java API: {e}")
        
        # 返回模拟数据
        return self._get_mock_species_data()
    
    async def get_survey_data(
        self,
        area_ids: Optional[List[int]] = None,
        date_from: Optional[datetime] = None,
        date_to: Optional[datetime] = None,
        tenant_id: int = None,
        token: str = None
    ) -> List[SurveyData]:
        """
        获取调查数据
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        try:
            params = {}
            if area_ids:
                params["areaIds"] = ",".join(map(str, area_ids))
            if date_from:
                params["dateFrom"] = date_from.isoformat()
            if date_to:
                params["dateTo"] = date_to.isoformat()
            
            response = await self.java_client.get(
                "/admin-api/biodiversity/survey/list",
                params=params,
                token=token,
                tenant_id=tenant_id
            )
            
            data = response.json()
            if data.get("code") == 0 and data.get("data"):
                return [SurveyData(**item) for item in data["data"]]
                
        except Exception as e:
            logger.warning(f"Failed to fetch survey data from Java API: {e}")
        
        # 返回模拟数据
        return self._get_mock_survey_data()
    
    def calculate_biodiversity_metrics(
        self,
        species_counts: Dict[str, int]
    ) -> BiodiversityMetrics:
        """
        计算生物多样性指标
        
        Args:
            species_counts: {物种名: 个体数} 字典
            
        Returns:
            BiodiversityMetrics
        """
        if not species_counts:
            return BiodiversityMetrics(
                species_richness=0,
                shannon_index=0.0,
                simpson_index=0.0,
                evenness=0.0,
                total_individuals=0
            )
        
        # 基础统计
        species_richness = len(species_counts)
        total_individuals = sum(species_counts.values())
        
        if total_individuals == 0:
            return BiodiversityMetrics(
                species_richness=species_richness,
                shannon_index=0.0,
                simpson_index=0.0,
                evenness=0.0,
                total_individuals=0
            )
        
        # 计算比例
        proportions = [count / total_individuals for count in species_counts.values()]
        
        # 香农指数 H' = -Σ(pi * ln(pi))
        shannon_index = 0.0
        for p in proportions:
            if p > 0:
                shannon_index -= p * math.log(p)
        
        # 辛普森指数 D = 1 - Σ(pi²)
        simpson_index = 1 - sum(p * p for p in proportions)
        
        # 均匀度 E = H' / ln(S)
        evenness = 0.0
        if species_richness > 1:
            evenness = shannon_index / math.log(species_richness)
        
        return BiodiversityMetrics(
            species_richness=species_richness,
            shannon_index=round(shannon_index, 4),
            simpson_index=round(simpson_index, 4),
            evenness=round(evenness, 4),
            total_individuals=total_individuals
        )
    
    def _get_mock_species_data(self) -> List[SpeciesData]:
        """生成模拟物种数据"""
        return [
            SpeciesData(
                id=1, name="大熊猫", scientific_name="Ailuropoda melanoleuca",
                category="哺乳动物", conservation_status="易危(VU)", count=1864,
                distribution=["四川", "陕西", "甘肃"]
            ),
            SpeciesData(
                id=2, name="金丝猴", scientific_name="Rhinopithecus roxellana",
                category="哺乳动物", conservation_status="濒危(EN)", count=15000,
                distribution=["四川", "陕西", "湖北", "甘肃"]
            ),
            SpeciesData(
                id=3, name="朱鹮", scientific_name="Nipponia nippon",
                category="鸟类", conservation_status="濒危(EN)", count=7000,
                distribution=["陕西", "河南"]
            ),
            SpeciesData(
                id=4, name="扬子鳄", scientific_name="Alligator sinensis",
                category="爬行动物", conservation_status="极危(CR)", count=300,
                distribution=["安徽", "浙江"]
            ),
            SpeciesData(
                id=5, name="中华鲟", scientific_name="Acipenser sinensis",
                category="鱼类", conservation_status="极危(CR)", count=500,
                distribution=["长江流域"]
            ),
            SpeciesData(
                id=6, name="白鳍豚", scientific_name="Lipotes vexillifer",
                category="哺乳动物", conservation_status="功能性灭绝", count=0,
                distribution=["长江"]
            ),
            SpeciesData(
                id=7, name="东北虎", scientific_name="Panthera tigris altaica",
                category="哺乳动物", conservation_status="濒危(EN)", count=55,
                distribution=["黑龙江", "吉林"]
            ),
            SpeciesData(
                id=8, name="华南虎", scientific_name="Panthera tigris amoyensis",
                category="哺乳动物", conservation_status="极危(CR)", count=0,
                distribution=["野外灭绝"]
            ),
        ]
    
    def _get_mock_survey_data(self) -> List[SurveyData]:
        """生成模拟调查数据"""
        base_date = datetime.now() - timedelta(days=365)
        
        return [
            SurveyData(
                id=1, area_name="四川卧龙自然保护区",
                survey_date=base_date + timedelta(days=30),
                species_count=156, individual_count=2340,
                coordinates={"lat": 30.9, "lng": 103.1}
            ),
            SurveyData(
                id=2, area_name="陕西佛坪自然保护区",
                survey_date=base_date + timedelta(days=60),
                species_count=89, individual_count=1560,
                coordinates={"lat": 33.5, "lng": 107.8}
            ),
            SurveyData(
                id=3, area_name="云南西双版纳保护区",
                survey_date=base_date + timedelta(days=90),
                species_count=312, individual_count=5670,
                coordinates={"lat": 21.9, "lng": 101.2}
            ),
            SurveyData(
                id=4, area_name="黑龙江东北虎豹国家公园",
                survey_date=base_date + timedelta(days=120),
                species_count=78, individual_count=890,
                coordinates={"lat": 43.5, "lng": 130.2}
            ),
            SurveyData(
                id=5, area_name="海南热带雨林国家公园",
                survey_date=base_date + timedelta(days=150),
                species_count=267, individual_count=4320,
                coordinates={"lat": 19.1, "lng": 109.5}
            ),
        ]


# 全局服务实例
_data_service: Optional[DataService] = None


def get_data_service() -> DataService:
    """获取数据服务"""
    global _data_service
    if _data_service is None:
        _data_service = DataService()
    return _data_service
