package cn.iocoder.yudao.module.bio.service.species.impl;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioFungiCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioFungiExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioFungiPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioFungiUpdateReqVO;
import cn.iocoder.yudao.module.bio.convert.species.BioFungiConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioFungiDO;
import cn.iocoder.yudao.module.bio.dal.mysql.species.BioFungiMapper;
import cn.iocoder.yudao.module.bio.service.species.BioFungiService;
import cn.iocoder.yudao.module.bio.service.taxonomy.BioGenusService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BatchImageUploadResultVO;
import cn.iocoder.yudao.module.infra.api.file.FileApi;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.bio.enums.ErrorCodeConstants.FUNGI_NOT_EXISTS;

/**
 * 真菌信息 Service 实现类
 */
@Service
@Validated
public class BioFungiServiceImpl implements BioFungiService {

    private static final Logger logger = LoggerFactory.getLogger(BioFungiServiceImpl.class);

    @Resource
    private BioFungiMapper fungiMapper;

    @Resource
    private BioGenusService genusService;

    @Resource
    private JdbcTemplate jdbcTemplate;

    @Resource
    private FileApi fileApi;

    private static final String[] IMAGE_EXTENSIONS = { ".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp" };

    @Override
    public Long createFungi(BioFungiCreateReqVO createReqVO) {
        // 校验属是否存在
        validateGenusExists(createReqVO.getGenusId());
        // 转换为 DO
        BioFungiDO fungi = BioFungiConvert.INSTANCE.convert(createReqVO);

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
                fungi.setRecordTime(parsedTime);
            } catch (Exception e) {
                logger.error("解析recordTime失败，使用当前时间: {}", createReqVO.getRecordTimeStr(), e);
                fungi.setRecordTime(java.time.LocalDateTime.now());
            }
        } else {
            // 如果没有设置recordTime，默认使用当前时间
            fungi.setRecordTime(java.time.LocalDateTime.now());
        }

        fungiMapper.insert(fungi);
        return fungi.getFungiId();
    }

    @Override
    public void updateFungi(BioFungiUpdateReqVO updateReqVO) {
        // 校验存在
        validateFungiExists(updateReqVO.getFungiId());
        // 校验属是否存在
        validateGenusExists(updateReqVO.getGenusId());

        // Debug: 检查前端传来的数据
        logger.info("=== Debug UpdateFungi ===");
        logger.info("前端传递的recordTimeStr: {}", updateReqVO.getRecordTimeStr());

        // 转换为 DO 并更新
        BioFungiDO updateObj = BioFungiConvert.INSTANCE.convert(updateReqVO);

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
                logger.info("成功解析recordTime: {}", parsedTime);
            } catch (Exception e) {
                logger.error("解析recordTime失败: {}, 错误: {}", updateReqVO.getRecordTimeStr(), e.getMessage());
                // 解析失败时设为null
                updateObj.setRecordTime(null);
            }
        } else {
            updateObj.setRecordTime(null);
            logger.info("recordTimeStr为空，设置recordTime为null");
        }

        // Debug: 检查转换后的数据
        logger.info("最终的recordTime: {}", updateObj.getRecordTime());

        fungiMapper.updateById(updateObj);

        // Debug: 查询更新后的结果
        BioFungiDO result = fungiMapper.selectById(updateReqVO.getFungiId());
        logger.info("更新后数据库中的recordTime: {}", result.getRecordTime());
    }

    @Override
    public void deleteFungi(Long id) {
        // 校验存在
        validateFungiExists(id);
        fungiMapper.deleteById(id);
    }

    @Override
    public BioFungiDO getFungi(Long id) {
        return fungiMapper.selectById(id);
    }

    @Override
    public List<BioFungiDO> getFungiList(Collection<Long> ids) {
        return fungiMapper.selectBatchIds(ids);
    }

    @Override
    public PageResult<BioFungiDO> getFungiPage(BioFungiPageReqVO pageReqVO) {
        if (hasClassificationFilter(pageReqVO)) {
            int offset = (pageReqVO.getPageNo() - 1) * pageReqVO.getPageSize();
            java.time.LocalDateTime startTime = null;
            java.time.LocalDateTime endTime = null;
            if (pageReqVO.getCreateTime() != null && pageReqVO.getCreateTime().length >= 2) {
                startTime = pageReqVO.getCreateTime()[0];
                endTime = pageReqVO.getCreateTime()[1];
            }

            List<BioFungiDO> list = fungiMapper.selectPageWithFilter(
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
            Long total = fungiMapper.selectCountWithFilter(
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
        return fungiMapper.selectPage(pageReqVO);
    }

    private boolean hasClassificationFilter(BioFungiPageReqVO pageReqVO) {
        return (pageReqVO.getPhylumName() != null && !pageReqVO.getPhylumName().isEmpty())
                || (pageReqVO.getClassName() != null && !pageReqVO.getClassName().isEmpty())
                || (pageReqVO.getOrderName() != null && !pageReqVO.getOrderName().isEmpty())
                || (pageReqVO.getFamilyName() != null && !pageReqVO.getFamilyName().isEmpty())
                || (pageReqVO.getGenusName() != null && !pageReqVO.getGenusName().isEmpty());
    }

    @Override
    public List<BioFungiDO> getFungiList(BioFungiExportReqVO exportReqVO) {
        return fungiMapper.selectList(exportReqVO);
    }

    @Override
    public List<BioFungiDO> getFungiExportList(BioFungiExportReqVO exportReqVO) {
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

        return fungiMapper.selectListWithClassification(
                tenantId,
                exportReqVO.getChineseName(),
                exportReqVO.getSpeciesNameLatin(),
                exportReqVO.getProtectionLevel(),
                exportReqVO.getEndangeredLevel(),
                createTimeStart,
                createTimeEnd);
    }

    @Override
    public cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesImportResultVO importFungi(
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

                // 重复检查
                if (isFungiDuplicate(chineseName, latinName)) {
                    logger.info("真菌已存在，跳过: {} ({})", chineseName, latinName);
                    result.incrementSkip();
                    continue;
                }

                // 查找属ID（方案B：找不到则失败）
                String phylumName = getStringValue(data, "门");
                String className = getStringValue(data, "纲");
                String orderName = getStringValue(data, "目");
                String familyName = getStringValue(data, "科");

                Long genusId = findOrCreateGenus(phylumName, className, orderName, familyName, genusName);
                if (genusId == null) {
                    String reason = genusName == null || genusName.trim().isEmpty()
                            ? "属名为空"
                            : "属 \"" + genusName + "\" 在系统分类中不存在";
                    result.addFailedRecord(chineseName, latinName, reason);
                    logger.warn("真菌 {} ({}) 导入失败: {}", chineseName, latinName, reason);
                    continue;
                }

                // 构建真菌对象
                BioFungiDO fungi = new BioFungiDO();
                fungi.setChineseName(chineseName);
                fungi.setSpeciesNameLatin(latinName);
                fungi.setAlias(getStringValue(data, "别名"));
                fungi.setMorphology(getStringValue(data, "形态特征"));
                fungi.setHabitat(getStringValue(data, "生境特征"));
                fungi.setDistributionDescription(getStringValue(data, "分布"));
                fungi.setUsageInfo(getStringValue(data, "用途"));
                fungi.setNotes(getStringValue(data, "备注"));
                fungi.setProtectionLevel(getStringValueByPrefix(data, "保护等级"));
                fungi.setEndangeredLevel(getStringValueByPrefix(data, "濒危等级"));
                fungi.setGenusId(genusId);
                fungi.setDisplayed(true);

                // 插入数据库
                fungiMapper.insert(fungi);
                result.incrementSuccess();
                logger.debug("成功导入真菌: {} ({})", chineseName, latinName);

            } catch (Exception e) {
                result.addFailedRecord(chineseName, latinName, "系统错误: " + e.getMessage());
                logger.error("导入真菌 {} ({}) 失败: {}", chineseName, latinName, e.getMessage(), e);
            }
        }

        logger.info("真菌导入完成 - 成功: {}, 跳过(重复): {}, 失败: {}",
                result.getSuccessCount(), result.getSkipCount(), result.getFailCount());
        return result;
    }

    /**
     * 检查真菌是否重复（中文名和拉丁名都相同）
     * 
     * @param chineseName 中文名
     * @param latinName   拉丁名
     * @return true表示重复，false表示不重复
     */
    private boolean isFungiDuplicate(String chineseName, String latinName) {
        if (chineseName == null || chineseName.trim().isEmpty()) {
            return false;
        }

        // 查询同中文名的记录
        List<BioFungiDO> existingList = fungiMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BioFungiDO>()
                        .eq(BioFungiDO::getChineseName, chineseName.trim()));

        if (existingList.isEmpty()) {
            return false; // 中文名不存在，不重复
        }

        // 检查是否有拉丁名也相同的记录
        for (BioFungiDO existing : existingList) {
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

    private void validateFungiExists(Long id) {
        if (fungiMapper.selectById(id) == null) {
            throw exception(FUNGI_NOT_EXISTS);
        }
    }

    private void validateGenusExists(Long genusId) {
        genusService.getGenus(genusId); // 会校验存在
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

    @Override
    public void updateFungiDisplayStatus(Long id, Boolean displayed) {
        validateFungiExists(id);
        BioFungiDO update = new BioFungiDO();
        update.setFungiId(id);
        update.setDisplayed(displayed);
        fungiMapper.updateById(update);
    }

    /**
     * 根据分类层级查找属ID
     * 方案B：如果找不到匹配的属，返回null而不是默认值
     * 
     * @return 属ID，如果找不到则返回null
     */
    private Long findOrCreateGenus(String phylumName, String className, String orderName, String familyName,
            String genusName) {
        try {
            if (genusName == null || genusName.trim().isEmpty()) {
                logger.warn("属名为空");
                return null;
            }

            // 精确匹配
            String sql = "SELECT id FROM bio_classification WHERE name = ? AND name LIKE '%属' LIMIT 1";
            List<Map<String, Object>> results = jdbcTemplate.queryForList(sql, genusName);
            if (!results.isEmpty()) {
                Long genusId = ((Number) results.get(0).get("id")).longValue();
                logger.info("找到匹配的属: {} -> 属ID: {}", genusName, genusId);
                return genusId;
            }

            // 模糊匹配
            String fuzzyQuery = "SELECT id, name FROM bio_classification WHERE (name LIKE ? OR latin LIKE ?) AND name LIKE '%属' LIMIT 5";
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
            tempDir = Files.createTempDirectory("fungi-images-");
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

            // 遍历物种目录（真菌只需要一个图片）
            try (Stream<Path> speciesItems = Files.list(baseDir)) {
                for (Path speciesItem : speciesItems.toArray(Path[]::new)) {
                    String speciesName = speciesItem.getFileName().toString();
                    if (speciesName.startsWith(".") || speciesName.equals("__MACOSX")) {
                        continue;
                    }

                    // 判断是目录还是直接图片文件
                    if (Files.isDirectory(speciesItem)) {
                        result.setTotalSpecies(result.getTotalSpecies() + 1);

                        BioFungiDO fungi = findByChineseName(speciesName);
                        if (fungi == null) {
                            result.getUnmatchedList().add(speciesName);
                            result.setUnmatchedSpecies(result.getUnmatchedSpecies() + 1);
                            logger.warn("未找到真菌: {}", speciesName);
                            continue;
                        }

                        result.setMatchedSpecies(result.getMatchedSpecies() + 1);

                        // 获取目录下第一张图片
                        try (Stream<Path> imageFiles = Files.list(speciesItem)) {
                            for (Path imageFile : imageFiles.toArray(Path[]::new)) {
                                if (!Files.isRegularFile(imageFile))
                                    continue;
                                String fileName = imageFile.getFileName().toString().toLowerCase();
                                if (!isImageFile(fileName))
                                    continue;

                                result.setTotalImages(result.getTotalImages() + 1);

                                try {
                                    byte[] content = Files.readAllBytes(imageFile);
                                    String path = "fungi-images/" + speciesName + "/"
                                            + imageFile.getFileName().toString();
                                    String url = fileApi.createFile(imageFile.getFileName().toString(), path, content);

                                    // 更新数据库
                                    updateFungiImage(fungi.getFungiId(), url);
                                    result.setUploadedImages(result.getUploadedImages() + 1);
                                    logger.debug("上传真菌图片成功: {} -> {}", speciesName, url);
                                    break; // 只取第一张
                                } catch (Exception e) {
                                    logger.error("上传图片失败: {}", imageFile, e);
                                }
                            }
                        }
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

    private BioFungiDO findByChineseName(String chineseName) {
        List<BioFungiDO> list = fungiMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BioFungiDO>()
                        .eq(BioFungiDO::getChineseName, chineseName));
        return list.isEmpty() ? null : list.get(0);
    }

    private boolean isImageFile(String fileName) {
        for (String ext : IMAGE_EXTENSIONS) {
            if (fileName.endsWith(ext))
                return true;
        }
        return false;
    }

    private void updateFungiImage(Long fungiId, String imageUrl) {
        jdbcTemplate.update("UPDATE bio_fungi SET image_url = ? WHERE fungi_id = ?", imageUrl, fungiId);
        logger.debug("更新真菌图片: fungiId={}", fungiId);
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
