package cn.iocoder.yudao.module.animal.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * Bird Nest 错误码枚举类
 *
 * 动物模块，使用 1-011-000-000 段
 */
public interface ErrorCodeConstants_birdnest {

    ErrorCode BIRD_NEST_NOT_EXISTS = new ErrorCode(1011005001, "鸟巢监测统计不存在");
    ErrorCode BIRD_NEST_MEDIA_EXPORT_EMPTY = new ErrorCode(1011005002, "所选或查询的监测记录中均不包含附件图片，无法导出！");

}
