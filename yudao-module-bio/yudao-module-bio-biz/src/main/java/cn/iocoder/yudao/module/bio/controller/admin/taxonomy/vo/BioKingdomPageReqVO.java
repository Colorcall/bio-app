package cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 生物界分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioKingdomPageReqVO extends PageParam {

    @Schema(description = "拉丁名称", example = "Animalia")
    private String kingdomNameLatin;

    @Schema(description = "中文名称", example = "动物界")
    private String kingdomNameChinese;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

    // 手动添加getter方法，避免Lombok生成的方法无法被识别
    public String getKingdomNameLatin() {
        return this.kingdomNameLatin;
    }

    public String getKingdomNameChinese() {
        return this.kingdomNameChinese;
    }

    public LocalDateTime[] getCreateTime() {
        return this.createTime;
    }
}
