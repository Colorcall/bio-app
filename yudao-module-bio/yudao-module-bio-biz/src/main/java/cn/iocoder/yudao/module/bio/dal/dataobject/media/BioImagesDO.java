package cn.iocoder.yudao.module.bio.dal.dataobject.media;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * 生物图片信息 DO
 */
@TableName("bio_images")
@KeySequence("bio_images_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioImagesDO extends BaseDO {

    /**
     * 图片ID
     */
    @TableId
    private Long imageId;
    
    /**
     * 生物类型
     */
    private String organismType;
    
    /**
     * 生物ID
     */
    private Long organismId;
    
    /**
     * 图片路径
     */
    private String imagePath;
    
    /**
     * 图片标题
     */
    private String title;
    
    /**
     * 描述
     */
    private String description;
    
    /**
     * 拍摄时间
     */
    private LocalDateTime captureDate;
    
    /**
     * 上传时间
     */
    private LocalDateTime uploadDate;
    
    /**
     * 摄影师
     */
    private String photographer;
    
    /**
     * 纬度
     */
    private Double latitude;
    
    /**
     * 经度
     */
    private Double longitude;
    
    /**
     * 分布记录ID
     */
    private Long distributionId;
    
    /**
     * 分布类型
     */
    private String distributionType;
}
