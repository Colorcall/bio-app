package cn.iocoder.yudao.module.animal.controller.admin.epidemicrecord.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import java.math.BigDecimal;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;
import java.time.LocalDate;
import com.alibaba.excel.annotation.*;

@Schema(description = "管理后台 - 疫源疫病监测记录 Response VO")
@Data
@ExcelIgnoreUnannotated
public class EpidemicRecordRespVO {

    @Schema(description = "主键ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "22695")
    private Long id;

    @Schema(description = "关联的监测站ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "23423")
    private Long stationId;

    @Schema(description = "监测站名称")
    @ExcelProperty("监测站名称")
    private String stationName;

    @Schema(description = "日期", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("日期")
    private LocalDateTime monitorDate;

    @Schema(description = "物种名称", example = "李四")
    @ExcelProperty("物种名称")
    private String speciesName;

    @Schema(description = "种群数量", example = "6753")
    @ExcelProperty("种群数量")
    private Integer populationCount;

    @Schema(description = "经度")
    @ExcelProperty("经度")
    private BigDecimal longitude;

    @Schema(description = "纬度")
    @ExcelProperty("纬度")
    private BigDecimal latitude;

    @Schema(description = "生态特征")
    @ExcelProperty("生态特征")
    private String ecoFeatures;

    @Schema(description = "监测人")
    @ExcelProperty("监测人")
    private String monitorUser;

    @Schema(description = "巡护路线（观测点）")
    @ExcelProperty("巡护路线（观测点）")
    private String patrolRoute;

    @Schema(description = "备注")
    @ExcelProperty("备注")
    private String notes;

    @Schema(description = "图片视频等附件")
    private List<String> attachmentUrls;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

}