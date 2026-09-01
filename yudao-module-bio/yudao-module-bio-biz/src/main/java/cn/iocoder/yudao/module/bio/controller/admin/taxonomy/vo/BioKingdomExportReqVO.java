package cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 生物界导出 Request VO")
@Data
public class BioKingdomExportReqVO {

    @Schema(description = "拉丁名称", example = "Animalia")
    private String kingdomNameLatin;

    @Schema(description = "中文名称", example = "动物界")
    private String kingdomNameChinese;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;
    
    // 手动添加getter方法，避免Lombok生成的方法无法被识别
    public LocalDateTime[] getCreateTime() {
        return this.createTime;
    }
    
    // 添加缺失的getter方法
    public String getKingdomNameLatin() {
        return this.kingdomNameLatin;
    }
    
    public String getKingdomNameChinese() {
        return this.kingdomNameChinese;
    }
}
