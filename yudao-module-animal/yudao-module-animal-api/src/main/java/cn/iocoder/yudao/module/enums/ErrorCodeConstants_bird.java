// TODO 待办：请将下面的错误码复制到 yudao-module-bird-monitor-api 模块的 ErrorCodeConstants 类中。注意，请给“TODO 补充编号”设置一个错误码编号！！！
// ========== 鸟类监测 TODO 补充编号 ==========
package cn.iocoder.yudao.module.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

public interface ErrorCodeConstants_bird {

    ErrorCode MONITOR_NOT_EXISTS = new ErrorCode(1_020_000_001, "鸟类监测不存在");

    ErrorCode BIRD_MONITOR_IMPORT_EXCEL_EMPTY = new ErrorCode(1_020_000_002,
            "导入失败：未解析到任何数据，请确认是否使用系统提供的模板，并在第一张工作表中填写数据");

    ErrorCode BIRD_MONITOR_IMPORT_EXCEL_ERROR = new ErrorCode(1_020_000_003,
            "导入失败：Excel 数据格式错误，请检查日期、数字等列的填写是否符合要求");

    ErrorCode BIRD_MONITOR_MEDIA_EXPORT_EMPTY = new ErrorCode(1_020_000_004,
            "所选或查询的监测记录中均不包含附件图片，无法导出！");

}