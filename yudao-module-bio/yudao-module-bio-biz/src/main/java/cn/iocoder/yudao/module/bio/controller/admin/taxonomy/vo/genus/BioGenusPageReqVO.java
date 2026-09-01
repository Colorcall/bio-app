package cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 生物属分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioGenusPageReqVO extends PageParam {

    @Schema(description = "生物属名称", example = "猫属")
    private String genusName;
    
    // 手动添加 getter 方法
    public String getGenusName() {
        return genusName;
    }

    @Schema(description = "拉丁名", example = "Felis")
    private String latinName;
    
    // 手动添加 getter 方法
    public String getLatinName() {
        return latinName;
    }

    @Schema(description = "所属科ID", example = "1024")
    private Long familyId;
    
    // 手动添加 getter 方法
    public Long getFamilyId() {
        return familyId;
    }

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;
    
    // 手动添加 getter 方法
    public LocalDateTime[] getCreateTime() {
        return createTime;
    }
}
