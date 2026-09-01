package cn.iocoder.yudao.module.sw.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * SW 错误码枚举类
 * sw 系统，使用 1-050-000-000 段
 */
public interface ErrorCodeConstants {

    // ========== 水文监测记录 1-050-001-000 ==========
    ErrorCode HYDROLOGY_RECORD_NOT_EXISTS = new ErrorCode(1_050_001_000, "水文监测记录不存在");

    // ========== 气象监测记录 1-050-002-000 ==========
    ErrorCode METEOROLOGY_RECORD_NOT_EXISTS = new ErrorCode(1_050_002_000, "气象监测记录不存在");
}
