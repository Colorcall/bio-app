package cn.iocoder.yudao.framework.operatelog.core.annotations;

import cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum;
import java.lang.annotation.*;

/**
 * 操作日志注解
 *
 * 在需要记录操作日志的方法上添加此注解，会自动记录操作日志
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperateLog {

    /**
     * 操作类型
     */
    OperateTypeEnum type() default OperateTypeEnum.OTHER;

    /**
     * 操作模块
     *
     * 为空时，会尝试读取 {@link Api#tags} 属性
     */
    String module() default "";

    /**
     * 操作名
     *
     * 为空时，会尝试读取 {@link Operation#summary} 属性
     */
    String name() default "";

    /**
     * 是否记录拓展字段
     */
    boolean extension() default true;

    /**
     * 是否记录方法参数
     */
    boolean logArgs() default true;

    /**
     * 是否记录方法返回值
     */
    boolean logResultData() default true;
}
