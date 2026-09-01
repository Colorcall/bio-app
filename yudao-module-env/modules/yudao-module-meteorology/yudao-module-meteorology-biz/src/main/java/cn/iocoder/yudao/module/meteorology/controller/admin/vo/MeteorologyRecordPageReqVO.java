package cn.iocoder.yudao.module.meteorology.controller.admin.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 气象监测记录分页 Request VO")
public class MeteorologyRecordPageReqVO extends PageParam {

    @Schema(description = "日期")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] recordDate;

    @Schema(description = "关联站点ID")
    private Long stationPkId;

    @Schema(description = "站点名称（抓吉/四合）")
    private String stationName;

    @Schema(description = "站点标识（设备ID）")
    private String stationId;

    public LocalDateTime[] getRecordDate() {
        return recordDate;
    }

    public void setRecordDate(LocalDateTime[] recordDate) {
        this.recordDate = recordDate;
    }

    public Long getStationPkId() { return stationPkId; }
    public void setStationPkId(Long stationPkId) { this.stationPkId = stationPkId; }

    public String getStationName() {
        return stationName;
    }

    public void setStationName(String stationName) {
        this.stationName = stationName;
    }

    public String getStationId() {
        return stationId;
    }

    public void setStationId(String stationId) {
        this.stationId = stationId;
    }
}
