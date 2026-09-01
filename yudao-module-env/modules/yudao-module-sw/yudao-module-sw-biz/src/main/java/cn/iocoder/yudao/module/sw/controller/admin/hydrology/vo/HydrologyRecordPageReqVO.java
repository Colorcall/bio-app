package cn.iocoder.yudao.module.sw.controller.admin.hydrology.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 水文监测记录分页 Request VO")
public class HydrologyRecordPageReqVO extends PageParam {

    @Schema(description = "关联站点ID")
    private Long stationPkId;

    @Schema(description = "站点名称")
    private String stationName;

    @Schema(description = "日期范围")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] recordDate;

    public Long getStationPkId() {
        return stationPkId;
    }

    public void setStationPkId(Long stationPkId) {
        this.stationPkId = stationPkId;
    }

    public String getStationName() {
        return stationName;
    }

    public void setStationName(String stationName) {
        this.stationName = stationName;
    }

    public LocalDateTime[] getRecordDate() {
        return recordDate;
    }

    public void setRecordDate(LocalDateTime[] recordDate) {
        this.recordDate = recordDate;
    }
}
