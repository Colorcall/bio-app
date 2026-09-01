package cn.iocoder.yudao.module.animal;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/**
 * 动物监测模块自动配置
 */
@AutoConfiguration
@ComponentScan({
    "cn.iocoder.yudao.module.controller",
    "cn.iocoder.yudao.module.service",
    "cn.iocoder.yudao.module.dal"
})
public class AnimalBizAutoConfiguration {
}
