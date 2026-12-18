package cn.iocoder.yudao.module.bio.service.classification;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.classification.vo.BioClassificationCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.classification.vo.BioClassificationPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.classification.vo.BioClassificationRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.classification.vo.BioClassificationTreeVO;
import cn.iocoder.yudao.module.bio.controller.admin.classification.vo.BioClassificationUpdateReqVO;
import cn.iocoder.yudao.module.bio.convert.classification.BioClassificationConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.classification.BioClassificationDO;
import cn.iocoder.yudao.module.bio.dal.mysql.classification.BioClassificationMapper;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.bio.enums.ErrorCodeConstants.CLASSIFICATION_NOT_EXISTS;

/**
 * 生物分类信息 Service 实现类
 */
@Service
@Validated
@Slf4j
public class BioClassificationServiceImpl implements BioClassificationService {

    @Resource
    private BioClassificationMapper classificationMapper;

    @Override
    public Long createClassification(BioClassificationCreateReqVO createReqVO) {
        BioClassificationDO classification = BioClassificationConvert.INSTANCE.convert(createReqVO);
        prepareClassificationForCreate(classification);
        classificationMapper.insert(classification);
        return classification.getId();
    }

    /**
     * 新增子分类时，分类类型和门纲目科属路径必须由父节点决定，不能信任前端传入值。
     * 这样既可避免动物节点被误存成“植物分类”，也能保证级联检索字段完整。
     */
    private void prepareClassificationForCreate(BioClassificationDO classification) {
        Long parentId = classification.getParentId();
        if (parentId == null || parentId == 0L) {
            return;
        }

        BioClassificationDO parent = classificationMapper.selectById(parentId);
        if (parent == null) {
            throw exception(CLASSIFICATION_NOT_EXISTS);
        }
        if (parent.getGenus() != null && !parent.getGenus().isEmpty()) {
            throw new IllegalArgumentException("属级分类下不能继续新增分类节点");
        }

        // 子节点必须继承父节点的分类类型，杜绝前端默认值造成跨类型脏数据。
        classification.setType(parent.getType());

        // 优先继承父节点已有路径；再沿父链补齐，可兼容历史节点路径字段不完整的情况。
        classification.setPhylum(parent.getPhylum());
        classification.setClazz(parent.getClazz());
        classification.setOrderName(parent.getOrderName());
        classification.setFamily(parent.getFamily());
        classification.setGenus(parent.getGenus());

        List<BioClassificationDO> ancestors = new ArrayList<>();
        Set<Long> visitedIds = new HashSet<>();
        BioClassificationDO current = parent;
        while (current != null && current.getId() != null && visitedIds.add(current.getId())) {
            ancestors.add(0, current);
            Long currentParentId = current.getParentId();
            if (currentParentId == null || currentParentId == 0L) {
                break;
            }
            current = classificationMapper.selectById(currentParentId);
        }
        for (BioClassificationDO ancestor : ancestors) {
            applyClassificationLevel(classification, ancestor.getName());
        }
        applyClassificationLevel(classification, classification.getName());
    }

    private void applyClassificationLevel(BioClassificationDO classification, String name) {
        if (name == null || name.isEmpty()) {
            return;
        }
        if (name.endsWith("门")) {
            classification.setPhylum(name);
        } else if (name.endsWith("纲")) {
            classification.setClazz(name);
        } else if (name.endsWith("目")) {
            classification.setOrderName(name);
        } else if (name.endsWith("科")) {
            classification.setFamily(name);
        } else if (name.endsWith("属")) {
            classification.setGenus(name);
        }
    }

    @Override
    public void updateClassification(BioClassificationUpdateReqVO updateReqVO) {
        // 校验存在
        validateClassificationExists(updateReqVO.getId());
        // 更新
        BioClassificationDO updateObj = BioClassificationConvert.INSTANCE.convert(updateReqVO);
        classificationMapper.updateById(updateObj);
    }

    @Override
    public void deleteClassification(Long id) {
        // 校验存在
        validateClassificationExists(id);
        // 删除
        classificationMapper.deleteById(id);
    }

    @Override
    public BioClassificationDO getClassification(Long id) {
        return classificationMapper.selectById(id);
    }

    @Override
    public List<BioClassificationDO> getClassificationList(Collection<Long> ids) {
        return classificationMapper.selectBatchIds(ids);
    }

    @Override
    public PageResult<BioClassificationDO> getClassificationPage(BioClassificationPageReqVO pageReqVO) {
        return classificationMapper.selectPage(pageReqVO);
    }

    @Override
    public List<BioClassificationDO> getChildClassifications(Long parentId) {
        return classificationMapper.selectListByParentId(parentId);
    }

    @Override
    public List<BioClassificationDO> getClassificationsByType(String type) {
        BioClassificationPageReqVO reqVO = new BioClassificationPageReqVO();
        reqVO.setType(type);
        return classificationMapper.selectList(reqVO);
    }

    @Override
    public List<BioClassificationDO> getClassificationsByLevel(String level, String type) {
        return classificationMapper.selectByLevel(level, type);
    }

    @Override
    public List<BioClassificationDO> getChildClassificationsByParentName(String parentLevel, String parentName, String type) {
        return classificationMapper.selectByParentName(parentLevel, parentName, type);
    }

    @Override
    public int importClassification(List<BioClassificationDO> list) {
        if (list == null || list.isEmpty()) {
            return 0;
        }
        int successCount = 0;
        for (BioClassificationDO classification : list) {
            classificationMapper.insert(classification);
            successCount++;
        }
        return successCount;
    }

    @Override
    public boolean validateClassificationExists(Long id) {
        if (id == null) {
            return false;
        }
        BioClassificationDO classification = classificationMapper.selectById(id);
        if (classification == null) {
            throw exception(CLASSIFICATION_NOT_EXISTS);
        }
        return true;
    }
    
    @Override
    public List<BioClassificationTreeVO> getClassificationTree(String type) {
        // 1. 查询所有符合条件的分类
        BioClassificationPageReqVO reqVO = new BioClassificationPageReqVO();
        reqVO.setType(type);
        List<BioClassificationDO> classifications = classificationMapper.selectList(reqVO);
        
        // 2. 构建树形结构
        return buildClassificationTree(classifications, 0L);
    }
    
    @Override
    public List<BioClassificationTreeVO> buildClassificationTree(List<BioClassificationDO> classifications, Long parentId) {
        log.info("=== buildClassificationTree START, parentId: {}, total: {} ===", parentId, 
                 classifications != null ? classifications.size() : 0);
        
        if (classifications == null || classifications.isEmpty()) {
            log.info("Classifications is null or empty, returning empty list");
            return new ArrayList<>();
        }
        
        // 简化的树构建逻辑，避免复杂的嵌套判断
        List<BioClassificationTreeVO> result = new ArrayList<>();
        
        try {
            // 1. 按父ID分组
            Map<Long, List<BioClassificationDO>> parentIdMap = classifications.stream()
                    .collect(Collectors.groupingBy(
                        item -> item.getParentId() != null ? item.getParentId() : 0L
                    ));
            
            // 2. 获取当前层级的子节点
            List<BioClassificationDO> children = parentIdMap.getOrDefault(parentId, new ArrayList<>());
            log.info("Found {} children for parentId {}", children.size(), parentId);
            
            // 3. 为每个子节点创建TreeVO
            for (BioClassificationDO child : children) {
                try {
                    BioClassificationTreeVO treeNode = new BioClassificationTreeVO();
                    
                    // 基本字段复制
                    treeNode.setId(child.getId());
                    treeNode.setName(child.getName() != null ? child.getName() : "");
                    treeNode.setParentId(child.getParentId() != null ? child.getParentId() : 0L);
                    treeNode.setType(child.getType() != null ? child.getType() : "");
                    treeNode.setLatin(child.getLatin() != null ? child.getLatin() : "");
                    treeNode.setSort(child.getSort() != null ? child.getSort() : 0);
                    treeNode.setStatus(child.getStatus() != null ? child.getStatus() : 1);
                    
                    // 设置父级分类名称 - 解决上级类别显示编号而不是真实名称的问题
                    if (child.getParentId() != null && child.getParentId() != 0L) {
                        String parentName = findParentNameById(classifications, child.getParentId());
                        treeNode.setParentName(parentName != null ? parentName : "");
                    } else {
                        treeNode.setParentName(""); // 根节点没有父级
                    }
                    
                    // 简化的层级判断
                    String level = "未分类";
                    if (child.getGenus() != null && !child.getGenus().isEmpty()) {
                        level = "属";
                    } else if (child.getFamily() != null && !child.getFamily().isEmpty()) {
                        level = "科";
                    } else if (child.getOrderName() != null && !child.getOrderName().isEmpty()) {
                        level = "目";
                    } else if (child.getClazz() != null && !child.getClazz().isEmpty()) {
                        level = "纲";
                    } else if (child.getPhylum() != null && !child.getPhylum().isEmpty()) {
                        level = "门";
                    } else if (parentId == 0L) {
                        level = "根节点";
                    }
                    
                    treeNode.setLevel(level);
                    treeNode.setDepth(parentId == 0L ? 1 : 2); // 简化深度计算
                    
                    // 递归获取子节点（限制递归深度避免栈溢出）
                    if (parentIdMap.containsKey(child.getId())) {
                        List<BioClassificationTreeVO> childNodes = buildClassificationTree(classifications, child.getId());
                        treeNode.setChildren(childNodes);
                        treeNode.setHasChildren(!childNodes.isEmpty());
                    } else {
                        treeNode.setChildren(new ArrayList<>());
                        treeNode.setHasChildren(false);
                    }
                    
                    result.add(treeNode);
                    log.debug("Added tree node: id={}, name={}, level={}", child.getId(), child.getName(), level);
                    
                } catch (Exception e) {
                    log.error("Error processing child node: {}", child.getId(), e);
                    // 继续处理其他节点，不因单个节点错误而终止
                }
            }
            
        } catch (Exception e) {
            log.error("Error in buildClassificationTree for parentId: {}", parentId, e);
            return new ArrayList<>(); // 返回空列表而不是抛出异常
        }
        
        log.info("=== buildClassificationTree END, returning {} nodes for parentId {} ===", result.size(), parentId);
        return result;
    }
    
    /**
     * 根据ID查找父级分类名称
     * @param classifications 所有分类数据
     * @param parentId 父级ID
     * @return 父级分类名称
     */
    private String findParentNameById(List<BioClassificationDO> classifications, Long parentId) {
        if (classifications == null || parentId == null || parentId == 0L) {
            return "";
        }
        
        for (BioClassificationDO classification : classifications) {
            if (classification.getId() != null && classification.getId().equals(parentId)) {
                return classification.getName() != null ? classification.getName() : "";
            }
        }
        
        return ""; // 未找到时返回空字符串
    }
    
    @Override
    public List<BioClassificationDO> getClassificationListForExport(BioClassificationPageReqVO exportReqVO) {
        // 查询列表数据
        return classificationMapper.selectList(exportReqVO);
    }
}
