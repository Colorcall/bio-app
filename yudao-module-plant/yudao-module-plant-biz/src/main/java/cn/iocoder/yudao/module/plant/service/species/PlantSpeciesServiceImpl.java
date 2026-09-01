package cn.iocoder.yudao.module.plant.service.species;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioPlantsDO;
import cn.iocoder.yudao.module.bio.dal.mysql.species.BioPlantsMapper;
import cn.iocoder.yudao.module.plant.controller.admin.species.vo.PlantSpeciesDetailRespVO;
import cn.iocoder.yudao.module.plant.controller.admin.species.vo.PlantSpeciesFindOrCreateReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.species.vo.PlantSpeciesRespVO;
import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantSpeciesMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 植物物种 Service 实现类
 * 已升级：对接 Bio 模块的 bio_plants 表，移除旧的存储过程调用
 *
 * @author 系统
 */
@Service
@Slf4j
public class PlantSpeciesServiceImpl implements PlantSpeciesService {

    @Resource
    private PlantSpeciesMapper plantSpeciesMapper;

    @Resource
    private BioPlantsMapper bioPlantsMapper;

    @Override
    public List<PlantSpeciesRespVO> searchPlantSpecies(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return new ArrayList<>();
        }

        log.info("搜索植物物种，关键字: {}", keyword);
        // 使用 BioPlantsMapper 进行搜索
        List<BioPlantsDO> bioPlantsList = bioPlantsMapper.selectList(new LambdaQueryWrapper<BioPlantsDO>()
                .like(BioPlantsDO::getChineseName, keyword)
                .or()
                .like(BioPlantsDO::getSpeciesNameLatin, keyword)
                .last("LIMIT 20")); // 限制返回数量

        if (CollUtil.isEmpty(bioPlantsList)) {
            return new ArrayList<>();
        }

        // 手动映射字段
        List<PlantSpeciesRespVO> result = new ArrayList<>();
        for (BioPlantsDO plant : bioPlantsList) {
            PlantSpeciesRespVO vo = new PlantSpeciesRespVO();
            vo.setId(plant.getPlantId() != null ? plant.getPlantId().longValue() : null);
            vo.setPlantId(plant.getPlantId() != null ? plant.getPlantId().longValue() : null);
            vo.setChineseName(plant.getChineseName());
            vo.setLatinName(plant.getSpeciesNameLatin());
            vo.setAlias(plant.getAlias());
            // 构建显示名称
            if (StrUtil.isNotBlank(plant.getChineseName()) && StrUtil.isNotBlank(plant.getSpeciesNameLatin())) {
                vo.setDisplayName(plant.getChineseName() + " (" + plant.getSpeciesNameLatin() + ")");
            } else {
                vo.setDisplayName(StrUtil.isNotBlank(plant.getChineseName()) ? plant.getChineseName()
                        : plant.getSpeciesNameLatin());
            }
            result.add(vo);
        }

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PlantSpeciesRespVO findOrCreatePlantSpecies(String chineseName, String latinName) {
        log.info("查找或匹配植物物种，中文名: {}, 拉丁名: {}", chineseName, latinName);

        // 1. 优先尝试精确匹配
        BioPlantsDO match = null;
        if (StrUtil.isNotBlank(chineseName)) {
            match = bioPlantsMapper.selectOne(new LambdaQueryWrapper<BioPlantsDO>()
                    .eq(BioPlantsDO::getChineseName, chineseName) // 修正字段名
                    .last("LIMIT 1"));
        }

        if (match == null && StrUtil.isNotBlank(latinName)) {
            match = bioPlantsMapper.selectOne(new LambdaQueryWrapper<BioPlantsDO>()
                    .eq(BioPlantsDO::getSpeciesNameLatin, latinName) // 修正字段名
                    .last("LIMIT 1"));
        }

        // 2. 如果找到了，返回映射对象
        if (match != null) {
            log.info("匹配到已有物种: ID={}, {} ({})", match.getPlantId(), match.getChineseName(),
                    match.getSpeciesNameLatin()); // 修正字段名
            PlantSpeciesRespVO resp = BeanUtils.toBean(match, PlantSpeciesRespVO.class);
            // 确保中文名和拉丁名不为空（如果请求参数有更准确的值）
            if (StrUtil.isBlank(resp.getChineseName()))
                resp.setChineseName(chineseName);
            if (StrUtil.isBlank(resp.getLatinName()))
                resp.setLatinName(latinName);
            return resp;
        }

        // 3. 如果没找到，当前策略是不自动创建脏数据到基础库，而是返回一个仅包含名字的临时VO
        // 前端会把这个名称直接存入 monitorData JSON 中
        log.warn("未找到物种，返回临时对象: {} ({})", chineseName, latinName);
        PlantSpeciesRespVO temp = new PlantSpeciesRespVO();
        temp.setId(null); // 无ID
        temp.setChineseName(chineseName);
        temp.setLatinName(latinName);
        return temp;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<PlantSpeciesRespVO> batchFindOrCreatePlantSpecies(List<PlantSpeciesFindOrCreateReqVO> reqVOList) {
        if (CollUtil.isEmpty(reqVOList)) {
            return Collections.emptyList();
        }

        log.info("批量处理植物物种，数量: {}", reqVOList.size());
        List<PlantSpeciesRespVO> result = new ArrayList<>();

        for (PlantSpeciesFindOrCreateReqVO req : reqVOList) {
            result.add(findOrCreatePlantSpecies(req.getChineseName(), req.getLatinName()));
        }

        return result;
    }

    @Override
    public PlantSpeciesDetailRespVO getPlantSpeciesDetail(Long id) {
        log.info("获取植物物种详情，ID: {}", id);

        BioPlantsDO bioPlant = bioPlantsMapper.selectById(id);
        if (bioPlant == null) {
            log.warn("未找到植物物种，ID: {}", id);
            throw new RuntimeException("植物物种不存在");
        }

        return BeanUtils.toBean(bioPlant, PlantSpeciesDetailRespVO.class);
    }
}
