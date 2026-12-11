package cn.iocoder.yudao.module.animal.controller.admin.nestrecord.vo;

import lombok.*;
import com.alibaba.excel.annotation.ExcelProperty;

/**
 * 单巢监测记录 Excel 导入模板 VO
 *
 * 通过 巢编号 + 地点 定位已存在的鸟巢档案
 *
 * @author Antigravity
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NestRecordImportExcelVO {

    @ExcelProperty(value = "巢编号", index = 0)
    private String nestCode;

    @ExcelProperty(value = "地点", index = 1)
    private String location;

    @ExcelProperty(value = "监测年度", index = 2)
    private Integer monitorYear;

    @ExcelProperty(value = "监测日期(yyyy-MM-dd)", index = 3)
    private String monitorDate;

    @ExcelProperty(value = "是否营巢(是/否)", index = 4)
    private String isOccupied;

    @ExcelProperty(value = "繁殖鸟种", index = 5)
    private String species;

    @ExcelProperty(value = "产卵数", index = 6)
    private Integer eggCount;

    @ExcelProperty(value = "幼鸟数", index = 7)
    private Integer chickCount;

    @ExcelProperty(value = "出飞数", index = 8)
    private Integer fledgeCount;

    @ExcelProperty(value = "繁殖结果(成功/失败/未繁殖)", index = 9)
    private String breedingResult;

    @ExcelProperty(value = "监测人", index = 10)
    private String observer;

    @ExcelProperty(value = "备注", index = 11)
    private String notes;

}
