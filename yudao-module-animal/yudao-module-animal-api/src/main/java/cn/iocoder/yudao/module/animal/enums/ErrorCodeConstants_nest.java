package cn.iocoder.yudao.module.animal.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * 鸟巢档案 / 单巢监测记录 错误码枚举类
 *
 * 动物模块，使用 1-011-006-000 段
 */
public interface ErrorCodeConstants_nest {

    ErrorCode NEST_NOT_EXISTS = new ErrorCode(1011006001, "鸟巢档案不存在");
    ErrorCode NEST_CODE_DUPLICATE = new ErrorCode(1011006002, "同一地点下已存在相同巢编号");
    ErrorCode NEST_RECORD_NOT_EXISTS = new ErrorCode(1011006003, "单巢监测记录不存在");

}
