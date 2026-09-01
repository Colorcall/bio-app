package cn.iocoder.yudao.module.env.controller.admin.waterquality.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
public class EnvWaterQualityRecordPageReqVO extends PageParam {

    @Schema(description = "站点主键ID")
    private Long stationPkId;

    @Schema(description = "站点名称前缀（保护区名称）")
    private String stationName;

    @Schema(description = "记录时间区间")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime[] recordDate;
}
