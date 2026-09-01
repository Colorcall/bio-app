// TODO 待办：请将下面的错误码复制到 yudao-module-fish-api 模块的 ErrorCodeConstants 类中。注意，请给“TODO 补充编号”设置一个错误码编号！！！
// ========== 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数） TODO 补充编号 ==========
package cn.iocoder.yudao.module.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

public interface ErrorCodeConstants_fish {

    ErrorCode SURVEY_EVENT_NOT_EXISTS = new ErrorCode(1_020_000_007, "鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）不存在");

    ErrorCode FISH_SURVEY_EVENT_IMPORT_EXCEL_EMPTY = new ErrorCode(1_020_000_008,
            "导入失败：未解析到任何数据，请确认是否使用系统提供的模板，并在第一张工作表中填写数据");

    ErrorCode FISH_SURVEY_EVENT_IMPORT_EXCEL_ERROR = new ErrorCode(1_020_000_009,
            "导入失败：Excel 数据格式错误，请检查日期、时间、数字等列的填写是否符合要求");

}