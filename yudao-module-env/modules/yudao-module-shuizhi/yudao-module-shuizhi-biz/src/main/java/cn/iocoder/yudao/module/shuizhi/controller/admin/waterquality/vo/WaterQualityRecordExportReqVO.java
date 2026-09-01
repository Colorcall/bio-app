package cn.iocoder.yudao.module.shuizhi.controller.admin.waterquality.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
public class WaterQualityRecordExportReqVO {

    @Schema(description = "日期范围")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime[] recordDate;
}
