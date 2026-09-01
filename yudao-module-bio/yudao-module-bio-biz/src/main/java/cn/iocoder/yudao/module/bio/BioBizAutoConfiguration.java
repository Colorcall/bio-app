package cn.iocoder.yudao.module.bio;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/**
 * Bio 模块的自动配置类
 */
@AutoConfiguration
@ComponentScan({
    "cn.iocoder.yudao.module.bio.controller",
    "cn.iocoder.yudao.module.bio.service",
    "cn.iocoder.yudao.module.bio.convert"
})
public class BioBizAutoConfiguration {
}
