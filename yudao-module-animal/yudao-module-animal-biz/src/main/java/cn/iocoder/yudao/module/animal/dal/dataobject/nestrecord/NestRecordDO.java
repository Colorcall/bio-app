package cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord;

import lombok.*;
import java.time.LocalDate;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 单巢监测记录 DO
 *
 * 一巢一次/一年一条观测，关联 {@code animal_nest}
 *
 * @author Antigravity
 */
@TableName("animal_nest_record")
@KeySequence("animal_nest_record_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NestRecordDO extends BaseDO {

    /**
     * 编号
     */
    @TableId
    private Long id;
    /**
     * 所属鸟巢档案ID（animal_nest.id）
     */
    private Long nestId;
    /**
     * 东方白鹳调查任务ID
     */
    private Long taskId;
    /**
     * 东方白鹳调查任务编号
     */
    private String taskCode;
    /**
     * 监测年度
     */
    private Integer monitorYear;
    /**
     * 监测日期
     */
    private LocalDate monitorDate;
    /**
     * 季节（breeding-繁殖季, winter-冬季）
     */
    private String season;
    /**
     * 是否营巢（占用）
     */
    private Boolean isOccupied;
    /**
     * 繁殖鸟种
     */
    private String species;
    /**
     * 产卵数
     */
    private Integer eggCount;
    /**
     * 幼鸟/孵化数
     */
    private Integer chickCount;
    /**
     * 出飞数
     */
    private Integer fledgeCount;
    /**
     * 繁殖结果（字典 animal_breeding_result）
     */
    private String breedingResult;
    /**
     * 监测人
     */
    private String observer;
    /**
     * 附件（照片/视频）
     */
    private String attachmentUrls;
    /**
     * 备注
     */
    private String notes;

}
