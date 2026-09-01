package cn.iocoder.yudao.module.bio.service.species;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;

import static cn.iocoder.yudao.module.bio.framework.cache.BioCacheConfiguration.*;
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

import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BatchImageUploadResultVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsUpdateReqVO;
import cn.iocoder.yudao.module.infra.api.file.FileApi;
import cn.iocoder.yudao.module.bio.convert.species.BioAnimalsConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioAnimalsDO;
import cn.iocoder.yudao.module.bio.dal.mysql.species.BioAnimalsMapper;
import cn.iocoder.yudao.module.bio.dal.mysql.classification.BioClassificationMapper;
import cn.iocoder.yudao.module.bio.dal.dataobject.classification.BioClassificationDO;
import cn.iocoder.yudao.module.bio.service.taxonomy.BioGenusService;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.bio.service.classification.BioClassificationService;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import org.springframework.jdbc.core.JdbcTemplate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import cn.iocoder.yudao.framework.common.pojo.PageResult;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.bio.enums.ErrorCodeConstants.ANIMAL_NOT_EXISTS;

/**
 * 动物信息 Service 实现类
 */
@Service
@Validated
public class BioAnimalsServiceImpl implements BioAnimalsService {

    private static final Logger logger = LoggerFactory.getLogger(BioAnimalsServiceImpl.class);

    @Resource
    private BioAnimalsMapper animalsMapper;

    @Resource
    private BioGenusService genusService;

    @Resource
    private BioClassificationService classificationService;

    @Resource
    private BioClassificationMapper classificationMapper;

    @Resource
    private JdbcTemplate jdbcTemplate;

    @Resource
    private FileApi fileApi;

    // 动物图片部位映射
    private static final Map<String, String> PART_MAPPING = new HashMap<>();
    static {
        PART_MAPPING.put("外观", "appearance_image_url");
        PART_MAPPING.put("头部", "head_image_url");
        PART_MAPPING.put("身体", "body_image_url");
        PART_MAPPING.put("栖息地", "habitat_image_url");
        PART_MAPPING.put("四肢", "limps_image_url");
        PART_MAPPING.put("尾部", "tail_image_url");
    }

    private static final String[] IMAGE_EXTENSIONS = { ".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp" };
    private static final String[] VIDEO_EXTENSIONS = { ".mp4", ".avi", ".mov", ".wmv", ".flv", ".mkv", ".webm" };

    @Override
    public Long createAnimals(BioAnimalsCreateReqVO createReqVO) {
        // 校验生物属是否存在
        validateGenusExists(createReqVO.getGenusId());
        // 插入
        BioAnimalsDO animals = BioAnimalsConvert.INSTANCE.convert(createReqVO);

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
                animals.setRecordTime(parsedTime);
            } catch (Exception e) {
                logger.error("解析recordTime失败，使用当前时间: {}", createReqVO.getRecordTimeStr(), e);
                animals.setRecordTime(java.time.LocalDateTime.now());
            }
        } else {
            // 如果没有设置recordTime，默认使用当前时间
            animals.setRecordTime(java.time.LocalDateTime.now());
        }

        animalsMapper.insert(animals);
        // 返回
        return animals.getAnimalId();
    }

    @Override
    @CacheEvict(cacheManager = "bioCacheManager", value = CACHE_ANIMALS_DETAIL, key = "#updateReqVO.animalId")
    public void updateAnimals(BioAnimalsUpdateReqVO updateReqVO) {
        logger.info("🔍 动物服务层更新开始 - ID: {}, videoUrls: {}", updateReqVO.getAnimalId(), updateReqVO.getVideoUrls());

        // 校验存在
        validateAnimalsExists(updateReqVO.getAnimalId());
        // 校验属是否存在
        validateGenusExists(updateReqVO.getGenusId());

        // 转换为DO
        BioAnimalsDO updateObj = BioAnimalsConvert.INSTANCE.convert(updateReqVO);
        logger.info("📹 转换后的DO对象 videoUrls: {}", updateObj.getVideoUrls());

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
        animalsMapper.updateById(updateObj);
        logger.info("✅ 数据库更新完成 - ID: {}", updateReqVO.getAnimalId());
    }

    @Override
    @CacheEvict(cacheManager = "bioCacheManager", value = CACHE_ANIMALS_DETAIL, key = "#id")
    public void deleteAnimals(Long id) {
        // 校验存在
        validateAnimalsExists(id);
        // 删除
        animalsMapper.deleteById(id);
    }

    private void validateAnimalsExists(Long id) {
        if (animalsMapper.selectById(id) == null) {
            throw exception(ANIMAL_NOT_EXISTS);
        }
    }

    private void validateGenusExists(Long genusId) {
        // 临时跳过genusId验证，调试用
        logger.info("动物验证：跳过genusId验证，genusId: {}", genusId);
        return;
    }

    @Override
    @Cacheable(cacheManager = "bioCacheManager", value = CACHE_ANIMALS_DETAIL, key = "#id", unless = "#result == null")
    public BioAnimalsDO getAnimals(Long id) {
        return animalsMapper.selectById(id);
    }

    @Override
    public List<BioAnimalsDO> getAnimalsList(Collection<Long> ids) {
        return animalsMapper.selectBatchIds(ids);
    }

    @Override
    public PageResult<BioAnimalsDO> getAnimalsPage(BioAnimalsPageReqVO pageReqVO) {
        // 如果有分类筛选条件，使用带JOIN的查询
        if (hasClassificationFilter(pageReqVO)) {
            int offset = (pageReqVO.getPageNo() - 1) * pageReqVO.getPageSize();
            java.time.LocalDateTime startTime = null;
            java.time.LocalDateTime endTime = null;
            if (pageReqVO.getCreateTime() != null && pageReqVO.getCreateTime().length >= 2) {
                startTime = pageReqVO.getCreateTime()[0];
                endTime = pageReqVO.getCreateTime()[1];
            }
            List<BioAnimalsDO> list = animalsMapper.selectPageWithFilter(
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
            Long total = animalsMapper.selectCountWithFilter(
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
        return animalsMapper.selectPage(pageReqVO);
    }

    private boolean hasClassificationFilter(BioAnimalsPageReqVO pageReqVO) {
        return (pageReqVO.getPhylumName() != null && !pageReqVO.getPhylumName().isEmpty())
                || (pageReqVO.getClassName() != null && !pageReqVO.getClassName().isEmpty())
                || (pageReqVO.getOrderName() != null && !pageReqVO.getOrderName().isEmpty())
                || (pageReqVO.getFamilyName() != null && !pageReqVO.getFamilyName().isEmpty())
                || (pageReqVO.getGenusName() != null && !pageReqVO.getGenusName().isEmpty());
    }

    @Override
    public List<BioAnimalsDO> getAnimalsList(BioAnimalsExportReqVO exportReqVO) {
        return animalsMapper.selectList(exportReqVO);
    }

    @Override
    @CacheEvict(cacheManager = "bioCacheManager", value = CACHE_ANIMALS_DETAIL, key = "#id")
    public void updateAnimalsDisplayStatus(Long id, Boolean displayed) {
        // 校验动物是否存在
        validateAnimalsExists(id);
        // 更新显示状态
        animalsMapper.updateById(new BioAnimalsDO()
                .setAnimalId(id)
                .setDisplayed(displayed));
    }

    @Override
    public cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesImportResultVO importAnimals(
            List<Map<String, Object>> dataList) {
        cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesImportResultVO result = new cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesImportResultVO();

        if (dataList == null || dataList.isEmpty()) {
            return result;
        }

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

                // 重复检查
                if (isAnimalDuplicate(chineseName, latinName)) {
                    logger.info("动物已存在，跳过: {} ({})", chineseName, latinName);
                    result.incrementSkip();
                    continue;
                }

                // 查找属ID（方案B：找不到则失败）
                Long genusId = findOrCreateGenus(genusName);
                if (genusId == null) {
                    String reason = genusName == null || genusName.trim().isEmpty()
                            ? "属名为空"
                            : "属 \"" + genusName + "\" 在系统分类中不存在";
                    result.addFailedRecord(chineseName, latinName, reason);
                    logger.warn("动物 {} ({}) 导入失败: {}", chineseName, latinName, reason);
                    continue;
                }

                // 构建动物对象
                BioAnimalsDO animal = new BioAnimalsDO();
                animal.setChineseName(chineseName);
                animal.setSpeciesNameLatin(latinName);
                animal.setAlias(getStringValue(data, "别名"));
                animal.setMorphology(getStringValue(data, "形态特征"));
                animal.setHabitat(getStringValue(data, "生境特征"));
                animal.setDistributionDescription(getStringValue(data, "分布"));
                animal.setUsageInfo(getStringValue(data, "用途"));
                animal.setProtectionLevel(getStringValueByPrefix(data, "保护等级"));
                animal.setEndangeredLevel(getStringValueByPrefix(data, "濒危等级"));
                animal.setRemark(getStringValue(data, "备注"));
                animal.setNotes(getStringValue(data, "备注"));
                animal.setGenusId(genusId);
                animal.setDisplayed(true);

                // 插入数据库
                animalsMapper.insert(animal);
                result.incrementSuccess();
                logger.debug("成功导入动物: {} ({})", chineseName, latinName);

            } catch (Exception e) {
                result.addFailedRecord(chineseName, latinName, "系统错误: " + e.getMessage());
                logger.error("导入动物 {} ({}) 失败: {}", chineseName, latinName, e.getMessage(), e);
            }
        }

        logger.info("动物导入完成 - 成功: {}, 跳过(重复): {}, 失败: {}",
                result.getSuccessCount(), result.getSkipCount(), result.getFailCount());
        return result;
    }

    /**
     * 检查动物是否重复（中文名和拉丁名都相同）
     * 
     * @param chineseName 中文名
     * @param latinName   拉丁名
     * @return true表示重复，false表示不重复
     */
    private boolean isAnimalDuplicate(String chineseName, String latinName) {
        if (chineseName == null || chineseName.trim().isEmpty()) {
            return false;
        }

        // 查询同中文名的记录
        List<BioAnimalsDO> existingList = animalsMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BioAnimalsDO>()
                        .eq(BioAnimalsDO::getChineseName, chineseName.trim()));

        if (existingList.isEmpty()) {
            return false; // 中文名不存在，不重复
        }

        // 检查是否有拉丁名也相同的记录
        for (BioAnimalsDO existing : existingList) {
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
        // 尝试前缀匹配（用于匹配带括号说明的列名）
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            if (entry.getKey() != null && entry.getKey().startsWith(keyPrefix)) {
                return entry.getValue() != null ? entry.getValue().toString().trim() : null;
            }
        }
        return null;
    }

    /**
     * 根据属名查找对应的属ID
     * 方案B：如果找不到匹配的属，返回null而不是默认值
     * 
     * @return 属ID，如果找不到则返回null
     */
    private Long findOrCreateGenus(String genusName) {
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

    @Override
    public List<BioAnimalsDO> getAnimalsExportList(BioAnimalsExportReqVO exportReqVO) {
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

        return animalsMapper.selectListWithClassification(
                tenantId,
                exportReqVO.getChineseName(),
                exportReqVO.getSpeciesNameLatin(),
                exportReqVO.getProtectionLevel(),
                exportReqVO.getEndangeredLevel(),
                createTimeStart,
                createTimeEnd);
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
            tempDir = Files.createTempDirectory("animal-images-");
            logger.info("创建临时目录: {}", tempDir);

            // 2. 解压ZIP文件
            unzipFile(zipFile.getInputStream(), tempDir);

            // 3. 检测是否有根文件夹
            Path baseDir = tempDir;
            try (Stream<Path> topLevelItems = Files.list(tempDir)) {
                Path[] items = topLevelItems
                        .filter(p -> Files.isDirectory(p))
                        .filter(p -> !p.getFileName().toString().startsWith("."))
                        .filter(p -> !p.getFileName().toString().equals("__MACOSX"))
                        .toArray(Path[]::new);

                if (items.length == 1) {
                    Path potentialRoot = items[0];
                    try (Stream<Path> subDirs = Files.list(potentialRoot)) {
                        long subDirCount = subDirs
                                .filter(Files::isDirectory)
                                .filter(p -> !p.getFileName().toString().startsWith("."))
                                .count();
                        if (subDirCount > 0) {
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
                    if (speciesName.startsWith(".") || speciesName.equals("__MACOSX")) {
                        continue;
                    }

                    result.setTotalSpecies(result.getTotalSpecies() + 1);

                    // 查询数据库中的动物
                    BioAnimalsDO animal = findByChineseName(speciesName);
                    if (animal == null) {
                        result.getUnmatchedList().add(speciesName);
                        result.setUnmatchedSpecies(result.getUnmatchedSpecies() + 1);
                        logger.warn("未找到动物: {}", speciesName);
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
                                        String path = "animal-images/" + speciesName + "/" + partName + "/"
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
                        updateAnimalImages(animal.getAnimalId(), partUrls);
                    }
                }
            }

            logger.info("批量上传完成: 物种{}个, 匹配{}个, 图片{}张",
                    result.getTotalSpecies(), result.getMatchedSpecies(), result.getUploadedImages());

        } catch (Exception e) {
            logger.error("批量上传图片失败", e);
            result.setErrorMessage(e.getMessage());
        } finally {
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

    private BioAnimalsDO findByChineseName(String chineseName) {
        List<BioAnimalsDO> animals = animalsMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BioAnimalsDO>()
                        .eq(BioAnimalsDO::getChineseName, chineseName));
        return animals.isEmpty() ? null : animals.get(0);
    }

    private boolean isImageFile(String fileName) {
        for (String ext : IMAGE_EXTENSIONS) {
            if (fileName.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    private void updateAnimalImages(Long animalId, Map<String, List<String>> partUrls) {
        StringBuilder sql = new StringBuilder("UPDATE bio_animals SET ");
        List<Object> params = new ArrayList<>();
        boolean first = true;

        for (Map.Entry<String, List<String>> entry : partUrls.entrySet()) {
            if (!first) {
                sql.append(", ");
            }
            sql.append(entry.getKey()).append(" = ?");
            params.add(String.join(",", entry.getValue()));
            first = false;
        }

        sql.append(" WHERE animal_id = ?");
        params.add(animalId);

        jdbcTemplate.update(sql.toString(), params.toArray());
        logger.debug("更新动物图片: animalId={}, fields={}", animalId, partUrls.keySet());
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

    @Override
    public BatchImageUploadResultVO batchUploadVideos(MultipartFile zipFile) {
        BatchImageUploadResultVO result = new BatchImageUploadResultVO();
        result.setTotalSpecies(0);
        result.setMatchedSpecies(0);
        result.setUnmatchedSpecies(0);
        result.setTotalImages(0);
        result.setUploadedImages(0);
        result.setUnmatchedList(new ArrayList<>());

        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("animal-videos-");
            logger.info("创建临时目录: {}", tempDir);

            unzipFile(zipFile.getInputStream(), tempDir);

            // 检测根文件夹
            Path baseDir = tempDir;
            try (Stream<Path> topLevelItems = Files.list(tempDir)) {
                Path[] items = topLevelItems
                        .filter(p -> Files.isDirectory(p))
                        .filter(p -> !p.getFileName().toString().startsWith("."))
                        .filter(p -> !p.getFileName().toString().equals("__MACOSX"))
                        .toArray(Path[]::new);

                if (items.length == 1) {
                    Path potentialRoot = items[0];
                    try (Stream<Path> subItems = Files.list(potentialRoot)) {
                        long subCount = subItems
                                .filter(p -> !p.getFileName().toString().startsWith("."))
                                .count();
                        if (subCount > 0) {
                            baseDir = potentialRoot;
                            logger.info("检测到根文件夹: {}", potentialRoot.getFileName());
                        }
                    }
                }
            }

            // 遍历物种目录
            try (Stream<Path> speciesItems = Files.list(baseDir)) {
                for (Path speciesItem : speciesItems.toArray(Path[]::new)) {
                    String speciesName = speciesItem.getFileName().toString();
                    if (speciesName.startsWith(".") || speciesName.equals("__MACOSX")) {
                        continue;
                    }

                    if (Files.isDirectory(speciesItem)) {
                        result.setTotalSpecies(result.getTotalSpecies() + 1);

                        BioAnimalsDO animal = findByChineseName(speciesName);
                        if (animal == null) {
                            result.getUnmatchedList().add(speciesName);
                            result.setUnmatchedSpecies(result.getUnmatchedSpecies() + 1);
                            logger.warn("未找到动物: {}", speciesName);
                            continue;
                        }

                        result.setMatchedSpecies(result.getMatchedSpecies() + 1);

                        // 获取目录下所有视频
                        List<String> videoUrls = new ArrayList<>();
                        try (Stream<Path> videoFiles = Files.list(speciesItem)) {
                            for (Path videoFile : videoFiles.toArray(Path[]::new)) {
                                if (!Files.isRegularFile(videoFile))
                                    continue;
                                String fileName = videoFile.getFileName().toString().toLowerCase();
                                if (!isVideoFile(fileName))
                                    continue;

                                result.setTotalImages(result.getTotalImages() + 1);

                                try {
                                    byte[] content = Files.readAllBytes(videoFile);
                                    String path = "animal-videos/" + speciesName + "/"
                                            + videoFile.getFileName().toString();
                                    String url = fileApi.createFile(videoFile.getFileName().toString(), path, content);
                                    videoUrls.add(url);
                                    result.setUploadedImages(result.getUploadedImages() + 1);
                                    logger.debug("上传视频成功: {} -> {}", speciesName, url);
                                } catch (Exception e) {
                                    logger.error("上传视频失败: {}", videoFile, e);
                                }
                            }
                        }

                        // 更新数据库
                        if (!videoUrls.isEmpty()) {
                            updateAnimalVideos(animal.getAnimalId(), videoUrls);
                        }
                    }
                }
            }

            logger.info("批量上传视频完成: 物种{}个, 匹配{}个, 视频{}个",
                    result.getTotalSpecies(), result.getMatchedSpecies(), result.getUploadedImages());

        } catch (Exception e) {
            logger.error("批量上传视频失败", e);
            result.setErrorMessage(e.getMessage());
        } finally {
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

    private boolean isVideoFile(String fileName) {
        for (String ext : VIDEO_EXTENSIONS) {
            if (fileName.endsWith(ext))
                return true;
        }
        return false;
    }

    private void updateAnimalVideos(Long animalId, List<String> videoUrls) {
        String urls = String.join(",", videoUrls);
        jdbcTemplate.update("UPDATE bio_animals SET video_urls = ? WHERE animal_id = ?", urls, animalId);
        logger.debug("更新动物视频: animalId={}, count={}", animalId, videoUrls.size());
    }
}
