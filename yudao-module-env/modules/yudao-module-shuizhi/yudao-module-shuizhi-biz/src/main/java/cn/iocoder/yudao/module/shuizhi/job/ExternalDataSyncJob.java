package cn.iocoder.yudao.module.shuizhi.job;

import cn.iocoder.yudao.framework.quartz.core.handler.JobHandler;
import cn.iocoder.yudao.module.shuizhi.service.sync.ExternalDataSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 外部数据同步定时任务
 * 用于定时从外部监测系统同步水质和水文数据
 */
@Component
@Slf4j
public class ExternalDataSyncJob implements JobHandler {

    @Resource
    private ExternalDataSyncService externalDataSyncService;

    @Override
    public String execute(String param) throws Exception {
        log.info("开始执行外部数据同步定时任务，参数：{}", param);
        
        try {
            String result;
            
            // 根据参数决定同步类型
            if ("full".equals(param)) {
                // 完整同步
                result = externalDataSyncService.performFullSync();
            } else {
                // 默认增量同步
                result = externalDataSyncService.performIncrementalSync();
            }
            
            log.info("外部数据同步定时任务执行完成：{}", result);
            return result;
            
        } catch (Exception e) {
            log.error("外部数据同步定时任务执行失败", e);
            throw e;
        }
    }
}
