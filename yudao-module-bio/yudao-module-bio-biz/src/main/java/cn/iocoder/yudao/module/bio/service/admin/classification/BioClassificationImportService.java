package cn.iocoder.yudao.module.bio.service.admin.classification;

import cn.iocoder.yudao.module.bio.dal.dataobject.classification.BioClassificationDO;
import cn.iocoder.yudao.module.bio.dal.mysql.classification.BioClassificationMapper;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 生物分类信息导入服务
 *
 * @author 芋道源码
 */
@Service
@Slf4j
public class BioClassificationImportService {

    @Resource
    private BioClassificationMapper classificationMapper;

    /**
     * 导入名录Excel数据到分类信息表
     */
    public void importClassificationData(MultipartFile file) throws IOException {
        log.info("开始导入分类信息数据，文件名：{}", file.getOriginalFilename());
        
        List<BioClassificationDO> classifications = parseExcelFile(file);
        
        // 分层导入和合并逻辑
        int insertCount = 0;
        int updateCount = 0;
        int skipCount = 0;
        
        // Excel ID到数据库ID的映射表
        Map<Long, Long> idMapping = new HashMap<>();
        
        // 按层级分组和排序
        List<BioClassificationDO> sortedClassifications = sortByHierarchy(classifications);
        
        for (BioClassificationDO classification : sortedClassifications) {
            try {
                // 处理父级ID映射
                Long mappedParentId = null;
                if (classification.getParentId() != null && classification.getParentId() > 0) {
                    // 从映射表中查找父级ID
                    mappedParentId = idMapping.get(classification.getParentId());
                    if (mappedParentId == null) {
                        log.warn("找不到父级ID映射：Excel 父ID {}，分类 {}，将作为顶级分类导入", 
                                classification.getParentId(), classification.getName());
                    }
                } else {
                    // Excel中 pid=0 或 pid=null 的情况，作为顶级节点
                    mappedParentId = null;
                }
                
                // 保存原Excel ID
                Long excelId = classification.getId();
                
                // 清除ID，让数据库自动生成
                classification.setId(null);
                classification.setParentId(mappedParentId);
                
                // 检查是否已存在相同的分类
                BioClassificationDO existing = findExistingClassification(classification);
                
                if (existing != null) {
                    // 存在则合并更新
                    if (mergeClassification(existing, classification)) {
                        classificationMapper.updateById(existing);
                        updateCount++;
                        log.debug("合并更新分类信息：{}", classification.getName());
                    } else {
                        skipCount++;
                        log.debug("分类信息无变化，跳过：{}", classification.getName());
                    }
                    // 建立Excel ID到数据库ID的映射
                    if (excelId != null) {
                        idMapping.put(excelId, existing.getId());
                        log.debug("建立ID映射：Excel {} -> DB {}", excelId, existing.getId());
                    }
                } else {
                    // 不存在则插入新记录
                    classificationMapper.insert(classification);
                    insertCount++;
                    log.debug("新增分类信息：{}", classification.getName());
                    // 建立Excel ID到数据库ID的映射
                    if (excelId != null) {
                        idMapping.put(excelId, classification.getId());
                        log.debug("建立ID映射：Excel {} -> DB {}", excelId, classification.getId());
                    }
                }
            } catch (Exception e) {
                log.error("处理分类信息失败：{}, 错误：{}", classification.getName(), e.getMessage());
                skipCount++;
            }
        }
        
        log.info("分类信息数据导入完成，共处理 {} 条记录：新增 {} 条，更新 {} 条，跳过 {} 条", 
                classifications.size(), insertCount, updateCount, skipCount);
    }

    /**
     * 解析Excel文件
     */
    private List<BioClassificationDO> parseExcelFile(MultipartFile file) throws IOException {
        List<BioClassificationDO> result = new ArrayList<>();
        
        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0); // 获取第一个工作表
            
            // 跳过标题行，从第二行开始读取数据
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) continue;
                
                BioClassificationDO classification = parseRowToClassification(row);
                if (classification != null) {
                    result.add(classification);
                }
            }
        }
        
        return result;
    }

    /**
     * 解析行数据为分类信息对象
     */
    private BioClassificationDO parseRowToClassification(Row row) {
        try {
            BioClassificationDO classification = new BioClassificationDO();
            
            // 读取各列数据 (根据名录.xlsx的列结构)
            Long id = getCellValueAsLong(row.getCell(0)); // id列
            Long parentId = getCellValueAsLong(row.getCell(1)); // pid列
            String name = getCellValueAsString(row.getCell(2)); // name列
            String category = getCellValueAsString(row.getCell(3)); // 分类列
            String phylum = getCellValueAsString(row.getCell(4)); // 门列
            String clazz = getCellValueAsString(row.getCell(5)); // 纲列
            String order = getCellValueAsString(row.getCell(6)); // 目列
            String family = getCellValueAsString(row.getCell(7)); // 科列
            String genus = getCellValueAsString(row.getCell(8)); // 属列
            String latin = getCellValueAsString(row.getCell(9)); // latin_name列
            
            // 设置基础信息
            classification.setId(id);
            classification.setParentId(parentId == 0 ? null : parentId);
            classification.setName(name);
            classification.setType(category);
            classification.setLatin(latin);
            
            // 根据分类层级智能设置字段（避免Excel数据结构问题）
            int level = determineTaxonomicLevelByName(name, phylum, clazz, order, family, genus);
            setFieldsByLevel(classification, level, phylum, clazz, order, family, genus);
            classification.setSort(0);
            classification.setStatus(1);
            classification.setCreator("1"); // 使用管理员用户ID（String类型）
            classification.setCreateTime(LocalDateTime.now());
            classification.setUpdater("1");
            classification.setUpdateTime(LocalDateTime.now());
            classification.setDeleted(false);
            classification.setTenantId(1L);
            
            return classification;
            
        } catch (Exception e) {
            log.error("解析行数据失败：{}", e.getMessage());
            return null;
        }
    }

    /**
     * 获取单元格字符串值
     */
    private String getCellValueAsString(Cell cell) {
        if (cell == null) return null;
        
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                return String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            default:
                return null;
        }
    }

    /**
     * 获取单元格长整型值
     */
    private Long getCellValueAsLong(Cell cell) {
        if (cell == null) return null;
        
        switch (cell.getCellType()) {
            case NUMERIC:
                return (long) cell.getNumericCellValue();
            case STRING:
                try {
                    return Long.parseLong(cell.getStringCellValue());
                } catch (NumberFormatException e) {
                    return null;
                }
            default:
                return null;
        }
    }

    /**
     * 按分类层级排序数据 - 从高层级到低层级
     * 门 -> 纲 -> 目 -> 科 -> 属
     */
    private List<BioClassificationDO> sortByHierarchy(List<BioClassificationDO> classifications) {
        // 按分类层级分组
        Map<Integer, List<BioClassificationDO>> levelGroups = new HashMap<>();
        
        for (BioClassificationDO classification : classifications) {
            int level = determineTaxonomicLevel(classification);
            levelGroups.computeIfAbsent(level, k -> new ArrayList<>()).add(classification);
        }
        
        // 按层级顺序合并：1=门, 2=纲, 3=目, 4=科, 5=属
        List<BioClassificationDO> result = new ArrayList<>();
        for (int level = 1; level <= 5; level++) {
            List<BioClassificationDO> levelData = levelGroups.get(level);
            if (levelData != null) {
                // 同层级内按ID排序
                levelData.sort(Comparator.comparing(BioClassificationDO::getId));
                result.addAll(levelData);
                log.info("第{}级分类：{} 条记录", level, levelData.size());
            }
        }
        
        log.info("分层排序完成，原始数据 {} 条，排序后 {} 条", classifications.size(), result.size());
        return result;
    }
    
    /**
     * 根据名称判断分类层级（优先使用名称后缀）
     * @param name 分类名称
     * @return 1=门, 2=纲, 3=目, 4=科, 5=属
     */
    private int determineTaxonomicLevelByName(String name, String phylum, String clazz, String order, String family, String genus) {
        if (name != null) {
            if (name.endsWith("门")) {
                return 1; // 门
            } else if (name.endsWith("纲")) {
                return 2; // 纲
            } else if (name.endsWith("目")) {
                return 3; // 目
            } else if (name.endsWith("科")) {
                return 4; // 科
            } else if (name.endsWith("属")) {
                return 5; // 属
            }
        }
        // 如果名称无法判断，使用字段层级推断
        return determineTaxonomicLevelByFields(phylum, clazz, order, family, genus);
    }
    
    /**
     * 根据字段层级关系推断分类层级
     */
    private int determineTaxonomicLevelByFields(String phylum, String clazz, String order, String family, String genus) {
        if (genus != null && !genus.equals(family)) {
            return 5; // 属
        } else if (family != null && !family.equals(order)) {
            return 4; // 科
        } else if (order != null && !order.equals(clazz)) {
            return 3; // 目
        } else if (clazz != null && !clazz.equals(phylum)) {
            return 2; // 纲
        } else {
            return 1; // 门
        }
    }
    
    /**
     * 根据分类层级设置对应字段（避免Excel数据结构问题）
     */
    private void setFieldsByLevel(BioClassificationDO classification, int level, String phylum, String clazz, String order, String family, String genus) {
        switch (level) {
            case 1: // 门级：只设置门字段
                classification.setPhylum(phylum);
                classification.setClazz(null);
                classification.setOrderName(null);
                classification.setFamily(null);
                classification.setGenus(null);
                break;
            case 2: // 纲级：设置门、纲字段
                classification.setPhylum(phylum);
                classification.setClazz(clazz);
                classification.setOrderName(null);
                classification.setFamily(null);
                classification.setGenus(null);
                break;
            case 3: // 目级：设置门、纲、目字段
                classification.setPhylum(phylum);
                classification.setClazz(clazz);
                classification.setOrderName(order);
                classification.setFamily(null);
                classification.setGenus(null);
                break;
            case 4: // 科级：设置门、纲、目、科字段
                classification.setPhylum(phylum);
                classification.setClazz(clazz);
                classification.setOrderName(order);
                classification.setFamily(family);
                classification.setGenus(null);
                break;
            case 5: // 属级：设置所有字段
                classification.setPhylum(phylum);
                classification.setClazz(clazz);
                classification.setOrderName(order);
                classification.setFamily(family);
                classification.setGenus(genus);
                break;
            default:
                // 未知级别，设置所有字段
                classification.setPhylum(phylum);
                classification.setClazz(clazz);
                classification.setOrderName(order);
                classification.setFamily(family);
                classification.setGenus(genus);
                break;
        }
    }
    
    /**
     * 判断分类层级
     * @param classification 分类数据
     * @return 1=门, 2=纲, 3=目, 4=科, 5=属
     */
    private int determineTaxonomicLevel(BioClassificationDO classification) {
        String name = classification.getName();
        String phylum = classification.getPhylum();
        String clazz = classification.getClazz();
        String order = classification.getOrderName();
        String family = classification.getFamily();
        String genus = classification.getGenus();
        
        // 根据名称后缀和字段内容判断层级
        if (name != null) {
            if (name.endsWith("门") || (phylum != null && phylum.equals(name))) {
                return 1; // 门
            } else if (name.endsWith("纲") || (clazz != null && clazz.equals(name))) {
                return 2; // 纲
            } else if (name.endsWith("目") || (order != null && order.equals(name))) {
                return 3; // 目
            } else if (name.endsWith("科") || (family != null && family.equals(name))) {
                return 4; // 科
            } else if (name.endsWith("属") || (genus != null && genus.equals(name))) {
                return 5; // 属
            }
        }
        
        // 如果无法从名称判断，通过字段层级关系推断
        if (genus != null && !genus.equals(family)) {
            return 5; // 属
        } else if (family != null && !family.equals(order)) {
            return 4; // 科
        } else if (order != null && !order.equals(clazz)) {
            return 3; // 目
        } else if (clazz != null && !clazz.equals(phylum)) {
            return 2; // 纲
        } else {
            return 1; // 门
        }
    }

    /**
     * 查找现有分类（根据关键字段判断是否为同一分类）
     */
    private BioClassificationDO findExistingClassification(BioClassificationDO classification) {
        // 根据name查找现有分类（允许type为null）
        if (classification.getName() == null) {
            return null;
        }
        
        // 如果type不为空，按 name + type 查找
        List<BioClassificationDO> existingList;
        if (classification.getType() != null) {
            existingList = classificationMapper.selectByNameAndType(
                classification.getName(), classification.getType());
        } else {
            // type为空时，按name查找所有同名记录，然后筛选type也为空的
            existingList = classificationMapper.selectList(new LambdaQueryWrapperX<BioClassificationDO>()
                .eq(BioClassificationDO::getName, classification.getName())
                .isNull(BioClassificationDO::getType));
        }
        
        if (existingList != null && !existingList.isEmpty()) {
            // 进一步验证是否真的是同一分类（避免跨分类误匹配）
            for (BioClassificationDO existing : existingList) {
                if (isSameClassification(existing, classification)) {
                    return existing;
                }
            }
        }
        
        return null;
    }
    
    /**
     * 判断两个分类是否为同一分类（防止跨分类误匹配）
     */
    private boolean isSameClassification(BioClassificationDO existing, BioClassificationDO imported) {
        // 名称必须相同
        if (!Objects.equals(existing.getName(), imported.getName())) {
            return false;
        }
        
        // 类型必须相同（包括都为null的情况）
        if (!Objects.equals(existing.getType(), imported.getType())) {
            return false;
        }
        
        // 如果有拉丁名，拉丁名也要匹配
        if (imported.getLatin() != null && existing.getLatin() != null) {
            if (!Objects.equals(existing.getLatin(), imported.getLatin())) {
                return false;
            }
        }
        
        // 对于type为null的顶级分类（如"生物分类"），仅比较名称和类型即可
        if (imported.getType() == null && existing.getType() == null) {
            return true;
        }
        
        // 检查分类层级归属：至少有一个层级字段匹配
        return (Objects.equals(existing.getPhylum(), imported.getPhylum()) && imported.getPhylum() != null) ||
               (Objects.equals(existing.getClazz(), imported.getClazz()) && imported.getClazz() != null) ||
               (Objects.equals(existing.getOrderName(), imported.getOrderName()) && imported.getOrderName() != null) ||
               (Objects.equals(existing.getFamily(), imported.getFamily()) && imported.getFamily() != null) ||
               (Objects.equals(existing.getGenus(), imported.getGenus()) && imported.getGenus() != null);
    }
    
    /**
     * 合并分类信息（将新数据合并到现有数据中）
     * @param existing 现有的分类
     * @param imported 导入的分类
     * @return 是否有变化需要更新
     */
    private boolean mergeClassification(BioClassificationDO existing, BioClassificationDO imported) {
        boolean hasChanges = false;
        
        // 获取导入数据的分类层级，只合并对应层级的字段
        int importedLevel = determineTaxonomicLevel(imported);
        
        // 合并基础字段
        if (imported.getType() != null && !imported.getType().trim().isEmpty() && !imported.getType().equals(existing.getType())) {
            existing.setType(imported.getType());
            hasChanges = true;
        }
        if (imported.getLatin() != null && !imported.getLatin().trim().isEmpty() && !imported.getLatin().equals(existing.getLatin())) {
            existing.setLatin(imported.getLatin());
            hasChanges = true;
        }
        if (imported.getParentId() != null && !imported.getParentId().equals(existing.getParentId())) {
            existing.setParentId(imported.getParentId());
            hasChanges = true;
        }
        
        // 根据层级智能合并分类字段
        if (importedLevel >= 1 && imported.getPhylum() != null && !imported.getPhylum().trim().isEmpty() && !imported.getPhylum().equals(existing.getPhylum())) {
            existing.setPhylum(imported.getPhylum());
            hasChanges = true;
        }
        if (importedLevel >= 2 && imported.getClazz() != null && !imported.getClazz().trim().isEmpty() && !imported.getClazz().equals(existing.getClazz())) {
            existing.setClazz(imported.getClazz());
            hasChanges = true;
        }
        if (importedLevel >= 3 && imported.getOrderName() != null && !imported.getOrderName().trim().isEmpty() && !imported.getOrderName().equals(existing.getOrderName())) {
            existing.setOrderName(imported.getOrderName());
            hasChanges = true;
        }
        if (importedLevel >= 4 && imported.getFamily() != null && !imported.getFamily().trim().isEmpty() && !imported.getFamily().equals(existing.getFamily())) {
            existing.setFamily(imported.getFamily());
            hasChanges = true;
        }
        if (importedLevel >= 5 && imported.getGenus() != null && !imported.getGenus().trim().isEmpty() && !imported.getGenus().equals(existing.getGenus())) {
            existing.setGenus(imported.getGenus());
            hasChanges = true;
        }
        
        // 如果有变化，更新修改时间
        if (hasChanges) {
            existing.setUpdater("1"); // 使用管理员用户ID（String类型）
            existing.setUpdateTime(LocalDateTime.now());
        }
        
        return hasChanges;
    }

    /**
     * 清空分类信息表（用于重新导入）
     */
    public void clearClassificationData() {
        log.info("清空分类信息表数据");
        classificationMapper.deleteAll();
    }
}
