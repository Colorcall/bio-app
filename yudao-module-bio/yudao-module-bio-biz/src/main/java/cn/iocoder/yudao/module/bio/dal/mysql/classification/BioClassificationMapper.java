package cn.iocoder.yudao.module.bio.dal.mysql.classification;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.bio.controller.admin.classification.vo.BioClassificationPageReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.classification.BioClassificationDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 生物分类信息 Mapper
 * 参考 IoT 模块实现，简化字段映射
 */
@Mapper
public interface BioClassificationMapper extends BaseMapperX<BioClassificationDO> {

    default PageResult<BioClassificationDO> selectPage(BioClassificationPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<BioClassificationDO>()
                .likeIfPresent(BioClassificationDO::getName, reqVO.getName())
                .eqIfPresent(BioClassificationDO::getType, reqVO.getType())
                .eqIfPresent(BioClassificationDO::getParentId, reqVO.getParentId())
                .likeIfPresent(BioClassificationDO::getPhylum, reqVO.getPhylum())
                .likeIfPresent(BioClassificationDO::getClazz, reqVO.getClazz())
                .likeIfPresent(BioClassificationDO::getOrderName, reqVO.getOrder()) // 注意: 映射 orderName 字段与 VO order 字段
                .likeIfPresent(BioClassificationDO::getFamily, reqVO.getFamily())
                .likeIfPresent(BioClassificationDO::getGenus, reqVO.getGenus())
                .likeIfPresent(BioClassificationDO::getLatin, reqVO.getLatin())
                .orderByAsc(BioClassificationDO::getSort));
    }

    default List<BioClassificationDO> selectList(BioClassificationPageReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<BioClassificationDO>()
                .likeIfPresent(BioClassificationDO::getName, reqVO.getName())
                .eqIfPresent(BioClassificationDO::getType, reqVO.getType())
                .eqIfPresent(BioClassificationDO::getParentId, reqVO.getParentId())
                .likeIfPresent(BioClassificationDO::getPhylum, reqVO.getPhylum())
                .likeIfPresent(BioClassificationDO::getClazz, reqVO.getClazz())
                .likeIfPresent(BioClassificationDO::getOrderName, reqVO.getOrder()) // 注意: 映射 orderName 字段与 VO order 字段
                .likeIfPresent(BioClassificationDO::getFamily, reqVO.getFamily())
                .likeIfPresent(BioClassificationDO::getGenus, reqVO.getGenus())
                .likeIfPresent(BioClassificationDO::getLatin, reqVO.getLatin())
                .orderByAsc(BioClassificationDO::getSort));
    }
    
    default List<BioClassificationDO> selectListByParentId(Long parentId) {
        return selectList(new LambdaQueryWrapperX<BioClassificationDO>()
                .eq(BioClassificationDO::getParentId, parentId)
                .orderByAsc(BioClassificationDO::getSort));
    }
    
    /**
     * 查询所有分类信息（用于构建树形结构）
     */
    default List<BioClassificationDO> selectAllList() {
        return selectList(new LambdaQueryWrapperX<BioClassificationDO>()
                .orderByAsc(BioClassificationDO::getSort));
    }
    
    /**
     * 根据分类类型查询
     */
    default List<BioClassificationDO> selectListByType(String type) {
        return selectList(new LambdaQueryWrapperX<BioClassificationDO>()
                .eq(BioClassificationDO::getType, type)
                .orderByAsc(BioClassificationDO::getSort));
    }
    
    /**
     * 根据名称和类型查询（用于导入时判断是否已存在）
     */
    default List<BioClassificationDO> selectByNameAndType(String name, String type) {
        return selectList(new LambdaQueryWrapperX<BioClassificationDO>()
                .eq(BioClassificationDO::getName, name)
                .eq(BioClassificationDO::getType, type));
    }
    
    /**
     * 清空分类信息表数据（用于重新导入）
     */
    default void deleteAll() {
        delete(new LambdaQueryWrapperX<BioClassificationDO>());
    }

    /**
     * 根据级别和类型查询分类列表（用于筛选下拉框）
     * 树形结构：每级节点存储完整路径，通过判断下一级字段是否为NULL来确定级别
     * @param level 级别：phylum/class/order/family/genus
     * @param type 类型：植物分类/动物分类/真菌分类，可为空
     */
    default List<BioClassificationDO> selectByLevel(String level, String type) {
        LambdaQueryWrapperX<BioClassificationDO> wrapper = new LambdaQueryWrapperX<>();
        
        switch (level.toLowerCase()) {
            case "phylum":
                // 门级别：phylum有值，clazz为NULL，且排除根节点（name不等于type）
                wrapper.isNotNull(BioClassificationDO::getPhylum)
                       .isNull(BioClassificationDO::getClazz)
                       .apply("name != type");
                break;
            case "class":
                // 纲级别：clazz有值，order_name为NULL
                wrapper.isNotNull(BioClassificationDO::getClazz)
                       .isNull(BioClassificationDO::getOrderName);
                break;
            case "order":
                // 目级别：order_name有值，family为NULL
                wrapper.isNotNull(BioClassificationDO::getOrderName)
                       .isNull(BioClassificationDO::getFamily);
                break;
            case "family":
                // 科级别：family有值，genus为NULL
                wrapper.isNotNull(BioClassificationDO::getFamily)
                       .isNull(BioClassificationDO::getGenus);
                break;
            case "genus":
                // 属级别：genus有值
                wrapper.isNotNull(BioClassificationDO::getGenus);
                break;
        }
        
        if (type != null && !type.isEmpty()) {
            wrapper.eq(BioClassificationDO::getType, type);
        }
        
        wrapper.orderByAsc(BioClassificationDO::getName);
        return selectList(wrapper);
    }

    /**
     * 根据父级名称获取子级分类（用于级联筛选）
     * 树形结构：根据父级字段匹配，返回下一级节点（下一级字段有值，再下一级为NULL）
     */
    default List<BioClassificationDO> selectByParentName(String parentLevel, String parentName, String type) {
        LambdaQueryWrapperX<BioClassificationDO> wrapper = new LambdaQueryWrapperX<>();
        
        switch (parentLevel.toLowerCase()) {
            case "phylum":
                // 门→纲：phylum=parentName，clazz有值，order_name为NULL
                wrapper.eq(BioClassificationDO::getPhylum, parentName)
                       .isNotNull(BioClassificationDO::getClazz)
                       .isNull(BioClassificationDO::getOrderName);
                break;
            case "class":
                // 纲→目：clazz=parentName，order_name有值，family为NULL
                wrapper.eq(BioClassificationDO::getClazz, parentName)
                       .isNotNull(BioClassificationDO::getOrderName)
                       .isNull(BioClassificationDO::getFamily);
                break;
            case "order":
                // 目→科：order_name=parentName，family有值，genus为NULL
                wrapper.eq(BioClassificationDO::getOrderName, parentName)
                       .isNotNull(BioClassificationDO::getFamily)
                       .isNull(BioClassificationDO::getGenus);
                break;
            case "family":
                // 科→属：family=parentName，genus有值
                wrapper.eq(BioClassificationDO::getFamily, parentName)
                       .isNotNull(BioClassificationDO::getGenus);
                break;
        }
        
        if (type != null && !type.isEmpty()) {
            wrapper.eq(BioClassificationDO::getType, type);
        }
        
        wrapper.orderByAsc(BioClassificationDO::getName);
        return selectList(wrapper);
    }
}
