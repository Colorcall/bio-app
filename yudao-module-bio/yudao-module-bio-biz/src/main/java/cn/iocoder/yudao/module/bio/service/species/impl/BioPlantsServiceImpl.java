package cn.iocoder.yudao.module.bio.service.species.impl;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BatchImageUploadResultVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsUpdateReqVO;
import cn.iocoder.yudao.module.bio.convert.species.BioPlantsConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioPlantsDO;
import cn.iocoder.yudao.module.bio.dal.mysql.species.BioPlantsMapper;
import cn.iocoder.yudao.module.bio.service.species.BioPlantsService;
import cn.iocoder.yudao.module.bio.service.taxonomy.BioGenusService;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.infra.api.file.FileApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import static cn.iocoder.yudao.module.bio.framework.cache.BioCacheConfiguration.*;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.bio.enums.ErrorCodeConstants.PLANTS_NOT_EXISTS;

/**
 * 植物信息 Service 实现类
 */
@Service
@Validated
public class BioPlantsServiceImpl implements BioPlantsService {

    private static final Logger logger = LoggerFactory.getLogger(BioPlantsServiceImpl.class);

    @Resource
    private BioPlantsMapper plantsMapper;

    @Resource
    private BioGenusService genusService;

    @Resource
    private FileApi fileApi;

    @Resource
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    private static final Map<String, String> PART_MAPPING = new HashMap<>();
    static {
        PART_MAPPING.put("群落", "community_image_url");
        PART_MAPPING.put("全株", "whole_image_url");
        PART_MAPPING.put("茎", "stem_image_url");
        PART_MAPPING.put("根", "root_image_url");
        PART_MAPPING.put("叶", "leaf_image_url");
        PART_MAPPING.put("花", "flower_image_url");
        PART_MAPPING.put("果", "fruit_image_url");
    }

    private static final String[] IMAGE_EXTENSIONS = { ".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp" };

    // Whitelist of valid image column names for SQL injection prevention
    private static final java.util.Set<String> VALID_IMAGE_COLUMNS = new java.util.HashSet<>(
            java.util.Arrays.asList("community_image_url", "whole_image_url", "stem_image_url",
                    "root_image_url", "leaf_image_url", "flower_image_url", "fruit_image_url")
    );

    @Override
    public Long createPlants(BioPlantsCreateReqVO createReqVO) {
        // 校验属是否存在
        validateGenusExists(createReqVO.getGenusId());

        // 转换为DO
        BioPlantsDO plants = BioPlantsConvert.INSTANCE.convert(createReqVO);
        // 默认显示
        if (plants.getDisplayed() == null) {
            plants.setDisplayed(true);
        }

        // 处理recordTime - 新增时如果为空则自动设置当前时间
        if (createReqVO.getRecordTimeStr() != null && !createReqVO.getRecordTimeStr().trim().isEmpty()) {
            try {
                // 解析用户设置的记录时间
                java.time.LocalDateTime parsedTime;
                if (createReqVO.getRecordTimeStr().contains("T")) {
                    // ISO格式: 2025-08-31T16:00:00.000Z
                    parsedTime = java.time.LocalDateTime.parse(
                            createReqVO.getRecordTimeStr().replace("Z", "").replace(".000", ""),
                            java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME);
                } else {
                    // 普通格式: 2025-08-31 16:00:00
                    parsedTime = java.time.LocalDateTime.parse(
                            createReqVO.getRecordTimeStr(),
                            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                }
                plants.setRecordTime(parsedTime);
            } catch (Exception e) {
                logger.error("解析recordTime失败，使用当前时间: {}", createReqVO.getRecordTimeStr(), e);
                plants.setRecordTime(java.time.LocalDateTime.now());
            }
        } else {
            // 如果没有设置recordTime，默认使用当前时间
            plants.setRecordTime(java.time.LocalDateTime.now());
        }

        // 插入
        plantsMapper.insert(plants);
        // 返回
        return plants.getPlantId().longValue();
    }

    @Override
    @CacheEvict(cacheManager = "bioCacheManager", value = CACHE_PLANTS_DETAIL, 
                key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId() + ':' + #updateReqVO.plantId")
    public void updatePlants(BioPlantsUpdateReqVO updateReqVO) {
        // 校验存在
        validatePlantsExists(updateReqVO.getPlantId());
        // 校验属是否存在
        validateGenusExists(updateReqVO.getGenusId());

        // 转换为DO
        BioPlantsDO updateObj = BioPlantsConvert.INSTANCE.convert(updateReqVO);

        // 手动解析recordTime字符串
        if (updateReqVO.getRecordTimeStr() != null && !updateReqVO.getRecordTimeStr().trim().isEmpty()) {
            try {
                // 尝试解析ISO格式的时间字符串
                java.time.LocalDateTime parsedTime;
                if (updateReqVO.getRecordTimeStr().contains("T")) {
                    // ISO格式: 2025-08-31T16:00:00.000Z
                    parsedTime = java.time.LocalDateTime.parse(
                            updateReqVO.getRecordTimeStr().replace("Z", "").replace(".000", ""),
                            java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME);
                } else {
                    // 普通格式: 2025-08-31 16:00:00
                    parsedTime = java.time.LocalDateTime.parse(
                            updateReqVO.getRecordTimeStr(),
                            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                }
                updateObj.setRecordTime(parsedTime);
            } catch (Exception e) {
                logger.error("解析recordTime失败: {}, 错误: {}", updateReqVO.getRecordTimeStr(), e.getMessage());
                // 解析失败时设为null
                updateObj.setRecordTime(null);
            }
        } else {
            updateObj.setRecordTime(null);
        }

        // 更新
        plantsMapper.updateById(updateObj);
    }

    @Override
    @CacheEvict(cacheManager = "bioCacheManager", value = CACHE_PLANTS_DETAIL, 
                key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId() + ':' + #id")
    public void deletePlants(Integer id) {
        // 校验存在
        validatePlantsExists(id);
        // 删除
        plantsMapper.deleteById(id);
    }

    @Override
    @Cacheable(cacheManager = "bioCacheManager", value = CACHE_PLANTS_DETAIL, 
               key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId() + ':' + #id", 
               unless = "#result == null")
    public BioPlantsDO getPlants(Integer id) {
        logger.info("开始查询植物详情, plantId: {}, 类型: {}", id, id.getClass().getSimpleName());
        BioPlantsDO result = plantsMapper.selectById(id);
        logger.info("植物详情查询结果: {}", result != null ? "找到数据" : "未找到数据");
        if (result != null) {
            logger.info("查询到的植物: plantId={}, chineseName={}, speciesNameLatin={}",
                    result.getPlantId(), result.getChineseName(), result.getSpeciesNameLatin());
        }
        return result;
    }

    @Override
    public List<BioPlantsDO> getPlantsList(Collection<Integer> ids) {
        return plantsMapper.selectBatchIds(ids);
    }

    @Override
    public PageResult<BioPlantsDO> getPlantsPage(BioPlantsPageReqVO pageReqVO) {
        // 如果有分类筛选条件，使用带JOIN的查询
        if (hasClassificationFilter(pageReqVO)) {
            int offset = (pageReqVO.getPageNo() - 1) * pageReqVO.getPageSize();
            java.time.LocalDateTime startTime = null;
            java.time.LocalDateTime endTime = null;
            if (pageReqVO.getCreateTime() != null && pageReqVO.getCreateTime().length >= 2) {
                startTime = pageReqVO.getCreateTime()[0];
                endTime = pageReqVO.getCreateTime()[1];
            }
            List<BioPlantsDO> list = plantsMapper.selectPageWithFilter(
                    pageReqVO.getChineseName(),
                    pageReqVO.getSpeciesNameLatin(),
                    pageReqVO.getPhylumName(),
                    pageReqVO.getClassName(),
                    pageReqVO.getOrderName(),
                    pageReqVO.getFamilyName(),
                    pageReqVO.getGenusName(),
                    startTime, endTime,
                    pageReqVO.getImageFirst(),
                    offset, pageReqVO.getPageSize());
            Long total = plantsMapper.selectCountWithFilter(
                    pageReqVO.getChineseName(),
                    pageReqVO.getSpeciesNameLatin(),
                    pageReqVO.getPhylumName(),
                    pageReqVO.getClassName(),
                    pageReqVO.getOrderName(),
                    pageReqVO.getFamilyName(),
                    pageReqVO.getGenusName(),
                    startTime, endTime);
            return new PageResult<>(list, total);
        }
        return plantsMapper.selectPage(pageReqVO);
    }

    private boolean hasClassificationFilter(BioPlantsPageReqVO pageReqVO) {
        return (pageReqVO.getPhylumName() != null && !pageReqVO.getPhylumName().isEmpty())
                || (pageReqVO.getClassName() != null && !pageReqVO.getClassName().isEmpty())
                || (pageReqVO.getOrderName() != null && !pageReqVO.getOrderName().isEmpty())
                || (pageReqVO.getFamilyName() != null && !pageReqVO.getFamilyName().isEmpty())
                || (pageReqVO.getGenusName() != null && !pageReqVO.getGenusName().isEmpty());
    }

    @Override
    public List<BioPlantsDO> getPlantsList(BioPlantsExportReqVO exportReqVO) {
        return plantsMapper.selectList(exportReqVO);
    }

    @Override
    public List<BioPlantsDO> getPlantsExportList(BioPlantsExportReqVO exportReqVO) {
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId == null) {
            tenantId = 1L; // 默认租户ID
        }

        // 解析时间范围
        java.time.LocalDateTime createTimeStart = null;
        java.time.LocalDateTime createTimeEnd = null;
        if (exportReqVO.getCreateTime() != null && exportReqVO.getCreateTime().length >= 2) {
            createTimeStart = exportReqVO.getCreateTime()[0];
            createTimeEnd = exportReqVO.getCreateTime()[1];
        }

        return plantsMapper.selectListWithClassification(
                tenantId,
                exportReqVO.getChineseName(),
                exportReqVO.getSpeciesNameLatin(),
                exportReqVO.getProtectionLevel(),
                exportReqVO.getEndangeredLevel(),
                createTimeStart,
                createTimeEnd);
    }

    @Override
    public void updatePlantsDisplayStatus(Long id, Boolean displayed) {
        // 校验存在
        logger.info("更新植物显示状态: plantId={}, displayed={}", id, displayed);
        BioPlantsDO updateObj = new BioPlantsDO();
        logger.info("正在更新植物显示状态...");
        try {
            logger.debug("更新参数 - plantId: {}, displayed: {}", id, displayed);
            // 校验存在
            validatePlantsExists(id.intValue());
            // 更新显示状态
            plantsMapper.updateById(new BioPlantsDO()
                    .setPlantId(id.intValue())
                    .setDisplayed(displayed));
        } catch (Exception e) {
            logger.error("更新植物显示状态出错: {}", e.getMessage(), e);
        }
    }

    @Override
    public cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesImportResultVO importPlants(
            List<Map<String, Object>> dataList) {
        cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesImportResultVO result = new cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesImportResultVO();

        for (Map<String, Object> data : dataList) {
            String chineseName = getStringValue(data, "种");
            String latinName = getStringValue(data, "种拉丁名");
            String genusName = getStringValue(data, "属");

            try {
                // 验证中文名不能为空
                if (chineseName == null || chineseName.trim().isEmpty()) {
                    result.addFailedRecord(chineseName, latinName, "中文名（种）不能为空");
                    continue;
                }

                // 重复检查：中文名和拉丁名都相同则跳过
                if (isPlantDuplicate(chineseName, latinName)) {
                    logger.info("植物已存在，跳过: {} ({})", chineseName, latinName);
                    result.incrementSkip();
                    continue;
                }

                // 根据分类层级信息找到对应的属ID
                String phylumName = getStringValue(data, "门");
                String className = getStringValue(data, "纲");
                String orderName = getStringValue(data, "目");
                String familyName = getStringValue(data, "科");

                // 查找属ID（方案B：找不到则失败）
                Long genusId = findOrCreateGenus(phylumName, className, orderName, familyName, genusName);
                if (genusId == null) {
                    String reason = genusName == null || genusName.trim().isEmpty()
                            ? "属名为空"
                            : "属 \"" + genusName + "\" 在系统分类中不存在";
                    result.addFailedRecord(chineseName, latinName, reason);
                    logger.warn("植物 {} ({}) 导入失败: {}", chineseName, latinName, reason);
                    continue;
                }

                // 构建植物对象
                BioPlantsDO plants = new BioPlantsDO();
                plants.setChineseName(chineseName);
                plants.setSpeciesNameLatin(latinName);
                plants.setAlias(getStringValue(data, "别名"));
                plants.setMorphology(getStringValue(data, "形态特征"));
                plants.setHabitat(getStringValue(data, "生境特征"));
                plants.setDistributionDescription(getStringValue(data, "分布"));
                plants.setUsageInfo(getStringValue(data, "用途"));
                plants.setNotes(getStringValue(data, "备注"));
                plants.setProtectionLevel(getStringValueByPrefix(data, "保护等级"));
                plants.setEndangeredLevel(getStringValueByPrefix(data, "濒危等级"));
                plants.setGenusId(genusId);
                plants.setDisplayed(true);

                // 插入数据库
                plantsMapper.insert(plants);
                result.incrementSuccess();
                logger.debug("成功导入植物: {} ({})", chineseName, latinName);

            } catch (Exception e) {
                result.addFailedRecord(chineseName, latinName, "系统错误: " + e.getMessage());
                logger.error("导入植物 {} ({}) 失败: {}", chineseName, latinName, e.getMessage(), e);
            }
        }

        logger.info("植物导入完成 - 成功: {}, 跳过(重复): {}, 失败: {}",
                result.getSuccessCount(), result.getSkipCount(), result.getFailCount());
        return result;
    }

    /**
     * 检查植物是否重复（中文名和拉丁名都相同）
     * 
     * @param chineseName 中文名
     * @param latinName   拉丁名
     * @return true表示重复，false表示不重复
     */
    private boolean isPlantDuplicate(String chineseName, String latinName) {
        if (chineseName == null || chineseName.trim().isEmpty()) {
            return false;
        }

        // 查询同中文名的记录
        List<BioPlantsDO> existingList = plantsMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BioPlantsDO>()
                        .eq(BioPlantsDO::getChineseName, chineseName.trim()));

        if (existingList.isEmpty()) {
            return false; // 中文名不存在，不重复
        }

        // 检查是否有拉丁名也相同的记录
        for (BioPlantsDO existing : existingList) {
            String existingLatin = existing.getSpeciesNameLatin();
            // 两者都为空或都相同，视为重复
            if ((latinName == null || latinName.trim().isEmpty()) &&
                    (existingLatin == null || existingLatin.trim().isEmpty())) {
                return true; // 两者拉丁名都为空，视为重复
            }
            if (latinName != null && latinName.trim().equalsIgnoreCase(
                    existingLatin != null ? existingLatin.trim() : "")) {
                return true; // 拉丁名相同，视为重复
            }
        }

        return false; // 中文名相同但拉丁名不同，允许并存
    }

    /**
     * 根据分类层级信息查找属ID
     * 方案B：如果找不到匹配的属，返回null而不是默认值
     * 
     * @return 属ID，如果找不到则返回null
     */
    private Long findOrCreateGenus(String phylumName, String className, String orderName, String familyName,
            String genusName) {
        try {
            // 如果属名为空，返回null
            if (genusName == null || genusName.trim().isEmpty()) {
                logger.warn("属名为空");
                return null;
            }

            // 从bio_classification表查找属ID（精确匹配）
            String sql = "SELECT id FROM bio_classification WHERE name = ? AND name LIKE '%属' LIMIT 1";
            List<Map<String, Object>> results = jdbcTemplate.queryForList(sql, genusName);

            if (!results.isEmpty()) {
                Long genusId = ((Number) results.get(0).get("id")).longValue();
                logger.info("找到匹配的属: {} -> 属ID: {}", genusName, genusId);
                return genusId;
            }

            // 如果没有找到匹配的属，尝试模糊匹配
            String fuzzyQuery = "SELECT id, name, latin " +
                    "FROM bio_classification " +
                    "WHERE (name LIKE ? OR latin LIKE ?) " +
                    "   AND name LIKE '%属' " +
                    "LIMIT 5";

            List<Map<String, Object>> fuzzyResults = jdbcTemplate.queryForList(fuzzyQuery, "%" + genusName + "%",
                    "%" + genusName + "%");

            if (!fuzzyResults.isEmpty()) {
                Long genusId = ((Number) fuzzyResults.get(0).get("id")).longValue();
                logger.info("使用模糊匹配找到的属: {} -> 属ID: {} ({})", genusName, genusId, fuzzyResults.get(0).get("name"));
                return genusId;
            }

            // 都没有找到，返回null（方案B：导入失败）
            logger.warn("未找到匹配的属: {}", genusName);
            return null;

        } catch (Exception e) {
            logger.error("查找属ID时出错: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 获取字符串值的辅助方法
     */
    private String getStringValue(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value != null ? value.toString().trim() : null;
    }

    /**
     * 获取字符串值的辅助方法（支持前缀匹配，用于带括号说明的列名）
     */
    private String getStringValueByPrefix(Map<String, Object> data, String keyPrefix) {
        // 先尝试精确匹配
        Object value = data.get(keyPrefix);
        if (value != null) {
            return value.toString().trim();
        }
        // 尝试前缀匹配（用于匹配带括号说明的列名，如 "保护等级(0=...)"）
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            if (entry.getKey() != null && entry.getKey().startsWith(keyPrefix)) {
                return entry.getValue() != null ? entry.getValue().toString().trim() : null;
            }
        }
        return null;
    }

    private void validatePlantsExists(Integer id) {
        if (plantsMapper.selectById(id) == null) {
            throw exception(PLANTS_NOT_EXISTS);
        }
    }

    private void validateGenusExists(Long genusId) {
        genusService.getGenus(genusId); // 会校验存在
    }

    @Override
    public BatchImageUploadResultVO batchUploadImages(MultipartFile zipFile) {
        BatchImageUploadResultVO result = new BatchImageUploadResultVO();
        result.setTotalSpecies(0);
        result.setMatchedSpecies(0);
        result.setUnmatchedSpecies(0);
        result.setTotalImages(0);
        result.setUploadedImages(0);
        result.setUnmatchedList(new ArrayList<>());

        Path tempDir = null;
        try {
            // 1. 创建临时目录
            tempDir = Files.createTempDirectory("plant-images-");
            logger.info("创建临时目录: {}", tempDir);

            // 2. 解压ZIP文件
            unzipFile(zipFile.getInputStream(), tempDir);

            // 3. 检测是否有根文件夹（ZIP压缩时外层目录）
            Path baseDir = tempDir;
            try (Stream<Path> topLevelItems = Files.list(tempDir)) {
                Path[] items = topLevelItems
                        .filter(p -> Files.isDirectory(p))
                        .filter(p -> !p.getFileName().toString().startsWith("."))
                        .filter(p -> !p.getFileName().toString().equals("__MACOSX"))
                        .toArray(Path[]::new);

                // 如果只有一个顶层目录，检查是否是根文件夹
                if (items.length == 1) {
                    Path potentialRoot = items[0];
                    // 检查这个目录下是否有子目录（物种目录）
                    try (Stream<Path> subDirs = Files.list(potentialRoot)) {
                        long subDirCount = subDirs
                                .filter(Files::isDirectory)
                                .filter(p -> !p.getFileName().toString().startsWith("."))
                                .count();
                        if (subDirCount > 0) {
                            // 这是根文件夹，进入它
                            baseDir = potentialRoot;
                            logger.info("检测到根文件夹: {}, 进入该目录", potentialRoot.getFileName());
                        }
                    }
                }
            }

            // 4. 遍历物种目录
            try (Stream<Path> speciesDirs = Files.list(baseDir)) {
                for (Path speciesDir : speciesDirs.toArray(Path[]::new)) {
                    if (!Files.isDirectory(speciesDir)) {
                        continue;
                    }
                    String speciesName = speciesDir.getFileName().toString();
                    // 跳过隐藏文件夹和macOS的特殊目录
                    if (speciesName.startsWith(".") || speciesName.equals("__MACOSX")) {
                        continue;
                    }

                    result.setTotalSpecies(result.getTotalSpecies() + 1);

                    // 4. 查询数据库中的物种
                    BioPlantsDO plant = findByChineseName(speciesName);
                    if (plant == null) {
                        result.getUnmatchedList().add(speciesName);
                        result.setUnmatchedSpecies(result.getUnmatchedSpecies() + 1);
                        logger.warn("未找到物种: {}", speciesName);
                        continue;
                    }

                    result.setMatchedSpecies(result.getMatchedSpecies() + 1);

                    // 5. 遍历部位目录
                    Map<String, List<String>> partUrls = new HashMap<>();
                    try (Stream<Path> partDirs = Files.list(speciesDir)) {
                        for (Path partDir : partDirs.toArray(Path[]::new)) {
                            if (!Files.isDirectory(partDir)) {
                                continue;
                            }
                            String partName = partDir.getFileName().toString();
                            if (partName.startsWith(".")) {
                                continue;
                            }

                            String fieldName = PART_MAPPING.get(partName);
                            if (fieldName == null) {
                                logger.warn("未知部位: {}/{}", speciesName, partName);
                                continue;
                            }

                            // 6. 上传图片
                            List<String> urls = new ArrayList<>();
                            try (Stream<Path> imageFiles = Files.list(partDir)) {
                                for (Path imageFile : imageFiles.toArray(Path[]::new)) {
                                    if (!Files.isRegularFile(imageFile)) {
                                        continue;
                                    }
                                    String fileName = imageFile.getFileName().toString().toLowerCase();
                                    if (!isImageFile(fileName)) {
                                        continue;
                                    }

                                    result.setTotalImages(result.getTotalImages() + 1);

                                    try {
                                        byte[] content = Files.readAllBytes(imageFile);
                                        String path = "plant-images/" + speciesName + "/" + partName + "/"
                                                + imageFile.getFileName().toString();
                                        String url = fileApi.createFile(imageFile.getFileName().toString(), path,
                                                content);
                                        urls.add(url);
                                        result.setUploadedImages(result.getUploadedImages() + 1);
                                        logger.debug("上传图片成功: {} -> {}", imageFile, url);
                                    } catch (Exception e) {
                                        logger.error("上传图片失败: {}", imageFile, e);
                                    }
                                }
                            }

                            if (!urls.isEmpty()) {
                                partUrls.put(fieldName, urls);
                            }
                        }
                    }

                    // 7. 更新数据库
                    if (!partUrls.isEmpty()) {
                        updatePlantImages(plant.getPlantId(), partUrls);
                    }
                }
            }

            logger.info("批量上传完成: 物种{}个, 匹配{}个, 图片{}张",
                    result.getTotalSpecies(), result.getMatchedSpecies(), result.getUploadedImages());

        } catch (Exception e) {
            logger.error("批量上传图片失败", e);
            result.setErrorMessage(e.getMessage());
        } finally {
            // 8. 清理临时目录
            if (tempDir != null) {
                try {
                    deleteDirectory(tempDir);
                } catch (IOException e) {
                    logger.error("清理临时目录失败", e);
                }
            }
        }

        return result;
    }

    private void unzipFile(InputStream inputStream, Path destDir) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(inputStream)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path filePath = destDir.resolve(entry.getName());
                // 防止ZIP路径遍历攻击
                if (!filePath.normalize().startsWith(destDir.normalize())) {
                    throw new IOException("ZIP条目路径非法: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(filePath);
                } else {
                    Files.createDirectories(filePath.getParent());
                    Files.copy(zis, filePath);
                }
                zis.closeEntry();
            }
        }
    }

    private BioPlantsDO findByChineseName(String chineseName) {
        List<BioPlantsDO> plants = plantsMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BioPlantsDO>()
                        .eq(BioPlantsDO::getChineseName, chineseName));
        return plants.isEmpty() ? null : plants.get(0);
    }

    private boolean isImageFile(String fileName) {
        for (String ext : IMAGE_EXTENSIONS) {
            if (fileName.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    private void updatePlantImages(Integer plantId, Map<String, List<String>> partUrls) {
        StringBuilder sql = new StringBuilder("UPDATE bio_plants SET ");
        List<Object> params = new ArrayList<>();
        boolean first = true;

        for (Map.Entry<String, List<String>> entry : partUrls.entrySet()) {
            String columnName = entry.getKey();
            // Validate column name against whitelist to prevent SQL injection
            if (!VALID_IMAGE_COLUMNS.contains(columnName)) {
                logger.warn("Invalid column name rejected: {}", columnName);
                continue;
            }
            if (!first) {
                sql.append(", ");
            }
            sql.append(columnName).append(" = ?");
            params.add(String.join(",", entry.getValue()));
            first = false;
        }

        // Only execute if there are valid columns to update
        if (params.isEmpty()) {
            logger.warn("No valid columns to update for plantId={}", plantId);
            return;
        }

        sql.append(" WHERE plant_id = ?");
        params.add(plantId);

        jdbcTemplate.update(sql.toString(), params.toArray());
        logger.debug("更新植物图片: plantId={}, fields={}", plantId, partUrls.keySet());
    }

    private void deleteDirectory(Path dir) throws IOException {
        if (Files.exists(dir)) {
            try (Stream<Path> walk = Files.walk(dir)) {
                walk.sorted((a, b) -> -a.compareTo(b))
                        .forEach(path -> {
                            try {
                                Files.delete(path);
                            } catch (IOException e) {
                                logger.warn("删除文件失败: {}", path);
                            }
                        });
            }
        }
    }
}
