package cn.iocoder.yudao.module.bio.service.classification;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.classification.vo.BioClassificationCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.classification.vo.BioClassificationPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.classification.vo.BioClassificationTreeVO;
import cn.iocoder.yudao.module.bio.controller.admin.classification.vo.BioClassificationUpdateReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.classification.BioClassificationDO;

import javax.validation.Valid;
import java.util.Collection;
import java.util.List;

/**
 * 生物分类信息 Service 接口
 */
public interface BioClassificationService {

    /**
     * 创建生物分类信息
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createClassification(@Valid BioClassificationCreateReqVO createReqVO);

    /**
     * 更新生物分类信息
     *
     * @param updateReqVO 更新信息
     */
    void updateClassification(@Valid BioClassificationUpdateReqVO updateReqVO);

    /**
     * 删除生物分类信息
     *
     * @param id 编号
     */
    void deleteClassification(Long id);

    /**
     * 获得生物分类信息
     *
     * @param id 编号
     * @return 生物分类信息
     */
    BioClassificationDO getClassification(Long id);

    /**
     * 获得生物分类信息列表
     *
     * @param ids 编号
     * @return 生物分类信息列表
     */
    List<BioClassificationDO> getClassificationList(Collection<Long> ids);

    /**
     * 获得生物分类信息分页
     *
     * @param pageReqVO 分页查询
     * @return 生物分类信息分页
     */
    PageResult<BioClassificationDO> getClassificationPage(BioClassificationPageReqVO pageReqVO);

    /**
     * 获取所有子分类
     *
     * @param parentId 父分类ID
     * @return 子分类列表
     */
    List<BioClassificationDO> getChildClassifications(Long parentId);
    
    /**
     * 获取指定类型的分类列表
     * 
     * @param type 分类类型
     * @return 分类列表
     */
    List<BioClassificationDO> getClassificationsByType(String type);

    /**
     * 获取指定级别的分类列表（用于筛选）
     * 
     * @param level 分类级别（phylum/class/order/family/genus）
     * @param type 分类类型（植物/动物/真菌），可为空
     * @return 分类列表
     */
    List<BioClassificationDO> getClassificationsByLevel(String level, String type);

    /**
     * 根据父级名称获取子级分类列表（用于级联筛选）
     * 
     * @param parentLevel 父级级别（phylum/class/family）
     * @param parentName 父级名称
     * @param type 分类类型，可为空
     * @return 子级分类列表
     */
    List<BioClassificationDO> getChildClassificationsByParentName(String parentLevel, String parentName, String type);
    
    /**
     * 导入分类数据
     * 
     * @param list 分类数据列表
     * @return 导入成功的数量
     */
    int importClassification(List<BioClassificationDO> list);
    
    /**
     * 校验分类数据是否存在
     * 
     * @param id 分类ID
     * @return 是否存在
     */
    boolean validateClassificationExists(Long id);
    
    /**
     * 获取分类树结构数据
     * 
     * @param type 分类类型，可为空，为空时获取所有类型
     * @return 分类树结构数据
     */
    List<BioClassificationTreeVO> getClassificationTree(String type);
    
    /**
     * 构建分类树结构
     * 
     * @param classifications 分类列表
     * @param parentId 父节点ID
     * @return 分类树结构
     */
    List<BioClassificationTreeVO> buildClassificationTree(List<BioClassificationDO> classifications, Long parentId);
    
    /**
     * 获取符合条件的分类数据用于导出
     * 
     * @param exportReqVO 导出查询条件
     * @return 分类数据列表
     */
    List<BioClassificationDO> getClassificationListForExport(BioClassificationPageReqVO exportReqVO);
}
