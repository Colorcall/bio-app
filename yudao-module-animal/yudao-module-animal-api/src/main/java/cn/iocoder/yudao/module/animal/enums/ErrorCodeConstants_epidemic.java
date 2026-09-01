package cn.iocoder.yudao.module.animal.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

public interface ErrorCodeConstants_epidemic {

    // ========== 疫源疫病监测相关 ==========
    ErrorCode EPIDEMIC_STATION_NOT_EXISTS = new ErrorCode(1_020_001_001, "疫源疫病监测站不存在");
    ErrorCode EPIDEMIC_RECORD_NOT_EXISTS = new ErrorCode(1_020_001_002, "疫源疫病监测记录不存在");
    ErrorCode EPIDEMIC_RECORD_MEDIA_EXPORT_EMPTY = new ErrorCode(1_020_001_003, "所选或查询的监测记录中均不包含附件图片，无法导出！");

}
