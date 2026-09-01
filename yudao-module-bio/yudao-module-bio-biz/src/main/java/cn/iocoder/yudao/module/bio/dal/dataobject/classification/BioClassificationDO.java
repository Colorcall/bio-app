package cn.iocoder.yudao.module.bio.dal.dataobject.classification;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

/**
 * 生物分类信息 DO
 * 
 * 用于存储生物分类树结构，包括植物和动物的分类体系
 * 参考 IoT 模块实现，简化字段映射
 */
@TableName("bio_classification")
@KeySequence("bio_classification_seq")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BioClassificationDO extends BaseDO {

    /**
     * 分类ID
     */
    @TableId
    private Long id;

    /**
     * 父分类ID
     */
    private Long parentId;

    /**
     * 分类名称
     */
    private String name;

    /**
     * 分类类型 - 用于区分植物、动物等大类
     */
    private String type;

    /**
     * 门
     */
    private String phylum;

    /**
     * 纲
     */
    private String clazz;

    /**
     * 目 - 映射到数据库的order_name字段避免关键字冲突
     */
    @TableField("order_name")
    private String orderName;

    /**
     * 科
     */
    private String family;

    /**
     * 属
     */
    private String genus;

    /**
     * 拉丁名
     */
    private String latin;

    /**
     * 排序字段
     */
    private Integer sort;

    /**
     * 状态
     * 
     * 枚举 {@link cn.iocoder.yudao.framework.common.enums.CommonStatusEnum}
     */
    private Integer status;

    /**
     * 租户ID
     */
    private Long tenantId;

}
