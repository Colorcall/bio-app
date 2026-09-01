package cn.iocoder.yudao.module.env.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * Env 错误码枚举类
 *
 * env 系统，使用 1-008-000-000 段
 */
public interface ErrorCodeConstants {

    // ========== 环境监测站点 1-008-001-000 ==========
    ErrorCode ENVIRONMENTAL_MONITORING_STATION_NOT_EXISTS = new ErrorCode(1_008_001_000, "环境监测站点不存在");

}
