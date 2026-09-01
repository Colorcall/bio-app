package cn.iocoder.yudao.module.portal.biz.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * Portal 错误码枚举类
 * 
 * portal 系统，使用 1-030-000-000 段
 */
public interface ErrorCodeConstants {

    // ========== 新闻模块 1-030-001-000 ==========
    ErrorCode NEWS_NOT_EXISTS = new ErrorCode(1_030_001_001, "新闻不存在");

}
