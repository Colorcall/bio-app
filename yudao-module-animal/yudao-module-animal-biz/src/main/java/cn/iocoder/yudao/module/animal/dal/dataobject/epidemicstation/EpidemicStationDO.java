package cn.iocoder.yudao.module.animal.dal.dataobject.epidemicstation;

import lombok.*;
import java.util.*;
import java.time.LocalDateTime;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 疫源疫病监测站信息 DO
 *
 * @author 芋道源码
 */
@TableName("bio_epidemic_station")
@KeySequence("bio_epidemic_station_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EpidemicStationDO extends BaseDO {

    /**
     * 监测站ID
     */
    @TableId
    private Long id;
    /**
     * 所属管理单位
     */
    private Long deptId;
    /**
     * 监测站名称(如：海吉管理站)
     */
    private String stationName;
    /**
     * 监测站级别
     */
    private String stationLevel;
    /**
     * 负责人
     */
    private String principal;
    /**
     * 联系电话
     */
    private String contactPhone;
    /**
     * 备注
     */
    private String notes;
    /**
     * 图片视频等附件
     */
    private String attachmentUrls;

}