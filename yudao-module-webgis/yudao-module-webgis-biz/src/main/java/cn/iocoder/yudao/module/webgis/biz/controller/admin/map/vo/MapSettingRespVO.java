package cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 地图设置 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ExcelIgnoreUnannotated
public class MapSettingRespVO extends MapSettingBaseVO {
    private static final long serialVersionUID = 1L;

    @Schema(description = "地图设置编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @ExcelProperty("地图设置编号")
    private Long id;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

}
