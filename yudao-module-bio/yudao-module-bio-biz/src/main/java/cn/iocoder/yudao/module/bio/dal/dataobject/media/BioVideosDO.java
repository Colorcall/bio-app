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
 * 生物视频信息 DO
 */
@TableName("bio_videos")
@KeySequence("bio_videos_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioVideosDO extends BaseDO {

    /**
     * 视频ID
     */
    @TableId
    private Long videoId;
    
    /**
     * 生物类型
     */
    private String organismType;
    
    /**
     * 生物ID
     */
    private Long organismId;
    
    /**
     * 视频路径
     */
    private String videoPath;
    
    /**
     * 视频标题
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
     * 拍摄者
     */
    private String videographer;
    
    /**
     * 时长(秒)
     */
    private Integer duration;
    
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
