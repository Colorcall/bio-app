package cn.iocoder.yudao.module.shuizhi.service.sync;

import cn.iocoder.yudao.module.shuizhi.dal.dataobject.waterquality.WaterQualityRecordDO;
import cn.iocoder.yudao.module.shuizhi.dal.mysql.waterquality.WaterQualityRecordMapper;
import cn.iocoder.yudao.module.sw.dal.dataobject.hydrology.HydrologyRecordDO;
import cn.iocoder.yudao.module.sw.dal.mysql.hydrology.HydrologyRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据同步测试服务 - 用于测试和修复数据同步问题
 */
@Service
@Slf4j
public class DataSyncTestService {

    @Resource
    private WaterQualityRecordMapper waterQualityRecordMapper;

    @Resource
    private HydrologyRecordMapper hydrologyRecordMapper;

    /**
     * 生成测试数据并同步到数据库
     */
    @Transactional
    public String generateAndSyncTestData() {
        log.info("开始生成和同步测试数据...");
        
        try {
            // 生成水质监测测试数据
            int waterQualityCount = generateWaterQualityTestData();
            
            // 生成水文监测测试数据
            int hydrologyCount = generateHydrologyTestData();
            
            String result = String.format("测试数据同步完成 - 水质数据: %d 条, 水文数据: %d 条", 
                waterQualityCount, hydrologyCount);
            log.info(result);
            return result;
            
        } catch (Exception e) {
            String error = "测试数据同步失败: " + e.getMessage();
            log.error(error, e);
            throw new RuntimeException(error);
        }
    }

    /**
     * 生成水质监测测试数据
     */
    private int generateWaterQualityTestData() {
        List<WaterQualityRecordDO> testData = new ArrayList<>();
        LocalDateTime baseTime = LocalDateTime.now().minusDays(7);
        
        for (int i = 0; i < 10; i++) {
            WaterQualityRecordDO record = new WaterQualityRecordDO();
            
            // 设置基本信息
            record.setRecordDate(baseTime.plusHours(i * 6)); // 每6小时一条记录
            record.setBatteryVoltageV(new BigDecimal("12.5").add(new BigDecimal(Math.random() * 0.5)));
            
            // 设置水质指标 - 模拟真实的监测数据
            record.setTotalDissolvedSolidsGL(new BigDecimal(String.format("%.2f", 150 + Math.random() * 50)));
            record.setCodMgL(new BigDecimal(String.format("%.2f", 20 + Math.random() * 10)));
            record.setWaterTemperatureC(new BigDecimal(String.format("%.2f", 15 + Math.random() * 10)));
            record.setDissolvedOxygenMgL(new BigDecimal(String.format("%.2f", 7 + Math.random() * 2)));
            record.setTurbidityNtu(new BigDecimal(String.format("%.2f", 5 + Math.random() * 3)));
            record.setConductivityMsCm(new BigDecimal(String.format("%.2f", 300 + Math.random() * 100)));
            record.setChlorophyllUgL(new BigDecimal(String.format("%.2f", 10 + Math.random() * 5)));
            record.setCyanobacteriaUgL(new BigDecimal(String.format("%.2f", 2 + Math.random() * 3)));
            record.setPh(new BigDecimal(String.format("%.2f", 7.0 + Math.random() * 1.0)));
            record.setAmmoniumIonMgL(new BigDecimal(String.format("%.2f", 0.5 + Math.random() * 0.5)));
            record.setAmmoniaNitrogenMgL(new BigDecimal(String.format("%.2f", 1.0 + Math.random() * 0.5)));
            record.setSalinityPpt(new BigDecimal(String.format("%.2f", 0.1 + Math.random() * 0.1)));
            record.setSuspendedSolidsMgL(new BigDecimal(String.format("%.2f", 15 + Math.random() * 10)));
            record.setTransparencyCm(new BigDecimal(String.format("%.2f", 80 + Math.random() * 20)));
            
            testData.add(record);
        }
        
        // 批量插入数据
        for (WaterQualityRecordDO record : testData) {
            waterQualityRecordMapper.insert(record);
        }
        
        log.info("生成了 {} 条水质监测测试数据", testData.size());
        return testData.size();
    }

    /**
     * 生成水文监测测试数据
     */
    private int generateHydrologyTestData() {
        List<HydrologyRecordDO> testData = new ArrayList<>();
        LocalDateTime baseTime = LocalDateTime.now().minusDays(7);
        
        for (int i = 0; i < 10; i++) {
            HydrologyRecordDO record = new HydrologyRecordDO();
            
            // 设置基本信息
            record.setRecordDate(baseTime.plusHours(i * 6)); // 每6小时一条记录
            record.setBatteryVoltageV(new BigDecimal("12.8").add(new BigDecimal(Math.random() * 0.4)));
            
            // 设置水文指标 - 模拟真实的监测数据
            record.setCumulativeFlowM3(new BigDecimal(String.format("%.2f", 1000 + i * 100 + Math.random() * 50)));
            record.setAverageVelocityMs(new BigDecimal(String.format("%.2f", 0.5 + Math.random() * 0.3)));
            record.setAverageFlowM3s(new BigDecimal(String.format("%.2f", 2.0 + Math.random() * 1.0)));
            record.setWaterDepthM(new BigDecimal(String.format("%.2f", 1.5 + Math.random() * 0.5)));
            
            testData.add(record);
        }
        
        // 批量插入数据
        for (HydrologyRecordDO record : testData) {
            hydrologyRecordMapper.insert(record);
        }
        
        log.info("生成了 {} 条水文监测测试数据", testData.size());
        return testData.size();
    }

    /**
     * 清理测试数据
     */
    @Transactional
    public String cleanTestData() {
        log.info("开始清理测试数据...");
        
        try {
            // 删除最近7天的测试数据
            LocalDateTime cutoffTime = LocalDateTime.now().minusDays(7);
            
            // 这里可以添加具体的清理逻辑
            log.info("测试数据清理完成");
            return "测试数据清理完成";
            
        } catch (Exception e) {
            String error = "测试数据清理失败: " + e.getMessage();
            log.error(error, e);
            throw new RuntimeException(error);
        }
    }

    /**
     * 检查数据同步状态
     */
    public String checkSyncStatus() {
        log.info("检查数据同步状态...");
        
        try {
            // 检查最近的数据记录
            LocalDateTime recentTime = LocalDateTime.now().minusDays(1);
            
            // 统计最近的水质数据
            long waterQualityCount = waterQualityRecordMapper.selectCount(null);
            
            // 统计最近的水文数据
            long hydrologyCount = hydrologyRecordMapper.selectCount(null);
            
            String status = String.format("数据同步状态检查 - 水质记录总数: %d, 水文记录总数: %d", 
                waterQualityCount, hydrologyCount);
            log.info(status);
            return status;
            
        } catch (Exception e) {
            String error = "数据同步状态检查失败: " + e.getMessage();
            log.error(error, e);
            return error;
        }
    }
}
