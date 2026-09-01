package cn.iocoder.yudao.module.meteorology.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * 气象监测模块错误码枚举类
 */
public interface ErrorCodeConstants {

    // ========== 气象监测记录 ==========
    ErrorCode METEOROLOGY_RECORD_NOT_EXISTS = new ErrorCode(2_001_001_000, "气象监测记录不存在");
}
