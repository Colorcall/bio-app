package cn.iocoder.yudao.module.shuizhi.service.sync;

import cn.iocoder.yudao.module.shuizhi.dal.dataobject.waterquality.WaterQualityRecordDO;
import cn.iocoder.yudao.module.shuizhi.dal.mysql.waterquality.WaterQualityRecordMapper;
import cn.iocoder.yudao.module.shuizhi.dal.mysql.sync.ExternalDataMapper;
import cn.iocoder.yudao.module.sw.dal.dataobject.hydrology.HydrologyRecordDO;
import cn.iocoder.yudao.module.sw.dal.mysql.hydrology.HydrologyRecordMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 外部数据同步服务实现类
 */
@Service
@Slf4j
public class ExternalDataSyncServiceImpl implements ExternalDataSyncService {

    @Resource
    private WaterQualityRecordMapper waterQualityRecordMapper;

    @Resource
    private HydrologyRecordMapper hydrologyRecordMapper;

    @Resource
    private ExternalDataMapper externalDataMapper;

    @Value("${external.monitor.water-quality.table-name:water_quality_data}")
    private String waterQualityTableName;

    @Value("${external.monitor.hydrology.table-name:hydrology_data}")
    private String hydrologyTableName;

    @Value("${external.monitor.sync.batch-size:100}")
    private int batchSize;

    // 字段映射配置（Java 8 兼容写法）
    private static final Map<String, String> WATER_QUALITY_FIELD_MAPPING;
    private static final Map<String, String> HYDROLOGY_FIELD_MAPPING;
    static {
        java.util.Map<String, String> wq = new java.util.HashMap<>();
        wq.put("record_date", "monitoring_time");
        wq.put("battery_voltage_v", "battery_voltage");
        wq.put("total_dissolved_solids_gl", "tds");
        wq.put("cod_mg_l", "cod");
        wq.put("water_temperature_c", "temperature");
        wq.put("dissolved_oxygen_mg_l", "dissolved_oxygen");
        wq.put("turbidity_ntu", "turbidity");
        wq.put("conductivity_ms_cm", "conductivity");
        wq.put("chlorophyll_ug_l", "chlorophyll");
        wq.put("cyanobacteria_ug_l", "cyanobacteria");
        wq.put("ph", "ph_value");
        wq.put("ammonium_ion_mg_l", "ammonium");
        wq.put("ammonia_nitrogen_mg_l", "ammonia_nitrogen");
        wq.put("salinity_ppt", "salinity");
        wq.put("suspended_solids_mg_l", "suspended_solids");
        wq.put("transparency_cm", "transparency");
        WATER_QUALITY_FIELD_MAPPING = java.util.Collections.unmodifiableMap(wq);

        java.util.Map<String, String> hy = new java.util.HashMap<>();
        hy.put("record_date", "monitoring_time");
        hy.put("battery_voltage_v", "battery_voltage");
        hy.put("cumulative_flow_m3", "cumulative_flow");
        hy.put("average_velocity_ms", "avg_velocity");
        hy.put("average_flow_m3s", "avg_flow");
        hy.put("water_depth_m", "water_depth");
        HYDROLOGY_FIELD_MAPPING = java.util.Collections.unmodifiableMap(hy);
    }

    @Override
    @Transactional
    public int syncWaterQualityData(LocalDateTime startTime, LocalDateTime endTime) {
        log.info("开始同步水质监测数据，时间范围：{} - {}", startTime, endTime);
        
        try {
            List<WaterQualityRecordDO> externalData = fetchExternalWaterQualityData(startTime, endTime);
            if (externalData.isEmpty()) {
                log.info("未找到需要同步的水质数据");
                return 0;
            }

            int syncCount = 0;
            for (WaterQualityRecordDO record : externalData) {
                // 检查是否已存在相同时间的记录
                WaterQualityRecordDO existing = waterQualityRecordMapper.selectOne(
                    new LambdaQueryWrapper<WaterQualityRecordDO>()
                        .eq(WaterQualityRecordDO::getRecordDate, record.getRecordDate())
                );

                if (existing == null) {
                    // 新增记录
                    waterQualityRecordMapper.insert(record);
                    syncCount++;
                } else {
                    // 更新现有记录
                    record.setId(existing.getId());
                    waterQualityRecordMapper.updateById(record);
                    syncCount++;
                }
            }

            log.info("水质数据同步完成，共同步 {} 条记录", syncCount);
            return syncCount;
        } catch (Exception e) {
            log.error("同步水质数据失败", e);
            throw new RuntimeException("同步水质数据失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public int syncHydrologyData(LocalDateTime startTime, LocalDateTime endTime) {
        log.info("开始同步水文监测数据，时间范围：{} - {}", startTime, endTime);
        
        try {
            List<HydrologyRecordDO> externalData = fetchExternalHydrologyData(startTime, endTime);
            if (externalData.isEmpty()) {
                log.info("未找到需要同步的水文数据");
                return 0;
            }

            int syncCount = 0;
            for (HydrologyRecordDO record : externalData) {
                // 检查是否已存在相同时间的记录
                HydrologyRecordDO existing = hydrologyRecordMapper.selectOne(
                    new LambdaQueryWrapper<HydrologyRecordDO>()
                        .eq(HydrologyRecordDO::getRecordDate, record.getRecordDate())
                );

                if (existing == null) {
                    // 新增记录
                    hydrologyRecordMapper.insert(record);
                    syncCount++;
                } else {
                    // 更新现有记录
                    record.setId(existing.getId());
                    hydrologyRecordMapper.updateById(record);
                    syncCount++;
                }
            }

            log.info("水文数据同步完成，共同步 {} 条记录", syncCount);
            return syncCount;
        } catch (Exception e) {
            log.error("同步水文数据失败", e);
            throw new RuntimeException("同步水文数据失败: " + e.getMessage());
        }
    }

    @Override
    public List<WaterQualityRecordDO> fetchExternalWaterQualityData(LocalDateTime startTime, LocalDateTime endTime) {
        List<WaterQualityRecordDO> result = new ArrayList<>();
        
        try {
            String timeField = WATER_QUALITY_FIELD_MAPPING.get("record_date");
            List<Map<String, Object>> externalData = externalDataMapper.selectExternalWaterQualityData(
                waterQualityTableName, startTime, endTime, timeField);
            
            for (Map<String, Object> row : externalData) {
                WaterQualityRecordDO record = mapWaterQualityFromMap(row);
                result.add(record);
            }
        } catch (Exception e) {
            log.error("获取外部水质数据失败", e);
            throw new RuntimeException("获取外部水质数据失败: " + e.getMessage());
        }
        
        return result;
    }

    @Override
    public List<HydrologyRecordDO> fetchExternalHydrologyData(LocalDateTime startTime, LocalDateTime endTime) {
        List<HydrologyRecordDO> result = new ArrayList<>();
        
        try {
            String timeField = HYDROLOGY_FIELD_MAPPING.get("record_date");
            List<Map<String, Object>> externalData = externalDataMapper.selectExternalHydrologyData(
                hydrologyTableName, startTime, endTime, timeField);
            
            for (Map<String, Object> row : externalData) {
                HydrologyRecordDO record = mapHydrologyFromMap(row);
                result.add(record);
            }
        } catch (Exception e) {
            log.error("获取外部水文数据失败", e);
            throw new RuntimeException("获取外部水文数据失败: " + e.getMessage());
        }
        
        return result;
    }

    @Override
    public String performFullSync() {
        log.info("开始执行完整数据同步");
        
        LocalDateTime endTime = LocalDateTime.now();
        LocalDateTime startTime = endTime.minusDays(30); // 同步最近30天的数据
        
        try {
            int waterQualityCount = syncWaterQualityData(startTime, endTime);
            int hydrologyCount = syncHydrologyData(startTime, endTime);
            
            String result = String.format("完整同步完成 - 水质数据: %d 条, 水文数据: %d 条", 
                waterQualityCount, hydrologyCount);
            log.info(result);
            return result;
        } catch (Exception e) {
            String error = "完整同步失败: " + e.getMessage();
            log.error(error, e);
            return error;
        }
    }

    @Override
    public String performIncrementalSync() {
        log.info("开始执行增量数据同步");
        
        LocalDateTime endTime = LocalDateTime.now();
        LocalDateTime startTime = endTime.minusHours(2); // 同步最近2小时的数据
        
        try {
            int waterQualityCount = syncWaterQualityData(startTime, endTime);
            int hydrologyCount = syncHydrologyData(startTime, endTime);
            
            String result = String.format("增量同步完成 - 水质数据: %d 条, 水文数据: %d 条", 
                waterQualityCount, hydrologyCount);
            log.info(result);
            return result;
        } catch (Exception e) {
            String error = "增量同步失败: " + e.getMessage();
            log.error(error, e);
            return error;
        }
    }

    private String buildWaterQualitySelectSql(LocalDateTime startTime, LocalDateTime endTime) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ");
        
        // 构建字段选择
        WATER_QUALITY_FIELD_MAPPING.forEach((localField, externalField) -> {
            sql.append(externalField).append(" AS ").append(localField).append(", ");
        });
        
        // 移除最后的逗号和空格
        sql.setLength(sql.length() - 2);
        
        sql.append(" FROM ").append(waterQualityTableName);
        sql.append(" WHERE ").append(WATER_QUALITY_FIELD_MAPPING.get("record_date"));
        sql.append(" BETWEEN ? AND ? ORDER BY ").append(WATER_QUALITY_FIELD_MAPPING.get("record_date"));
        
        return sql.toString();
    }

    private String buildHydrologySelectSql(LocalDateTime startTime, LocalDateTime endTime) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ");
        
        // 构建字段选择
        HYDROLOGY_FIELD_MAPPING.forEach((localField, externalField) -> {
            sql.append(externalField).append(" AS ").append(localField).append(", ");
        });
        
        // 移除最后的逗号和空格
        sql.setLength(sql.length() - 2);
        
        sql.append(" FROM ").append(hydrologyTableName);
        sql.append(" WHERE ").append(HYDROLOGY_FIELD_MAPPING.get("record_date"));
        sql.append(" BETWEEN ? AND ? ORDER BY ").append(HYDROLOGY_FIELD_MAPPING.get("record_date"));
        
        return sql.toString();
    }

    private WaterQualityRecordDO mapWaterQualityFromMap(Map<String, Object> row) {
        WaterQualityRecordDO record = new WaterQualityRecordDO();
        
        // 使用字段映射来获取数据
        record.setRecordDate(getLocalDateTimeFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("record_date")));
        record.setBatteryVoltageV(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("battery_voltage_v")));
        record.setTotalDissolvedSolidsGL(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("total_dissolved_solids_gl")));
        record.setCodMgL(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("cod_mg_l")));
        record.setWaterTemperatureC(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("water_temperature_c")));
        record.setDissolvedOxygenMgL(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("dissolved_oxygen_mg_l")));
        record.setTurbidityNtu(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("turbidity_ntu")));
        record.setConductivityMsCm(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("conductivity_ms_cm")));
        record.setChlorophyllUgL(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("chlorophyll_ug_l")));
        record.setCyanobacteriaUgL(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("cyanobacteria_ug_l")));
        record.setPh(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("ph")));
        record.setAmmoniumIonMgL(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("ammonium_ion_mg_l")));
        record.setAmmoniaNitrogenMgL(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("ammonia_nitrogen_mg_l")));
        record.setSalinityPpt(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("salinity_ppt")));
        record.setSuspendedSolidsMgL(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("suspended_solids_mg_l")));
        record.setTransparencyCm(getBigDecimalFromMap(row, WATER_QUALITY_FIELD_MAPPING.get("transparency_cm")));
        
        return record;
    }

    private HydrologyRecordDO mapHydrologyFromMap(Map<String, Object> row) {
        HydrologyRecordDO record = new HydrologyRecordDO();
        
        // 使用字段映射来获取数据
        record.setRecordDate(getLocalDateTimeFromMap(row, HYDROLOGY_FIELD_MAPPING.get("record_date")));
        record.setBatteryVoltageV(getBigDecimalFromMap(row, HYDROLOGY_FIELD_MAPPING.get("battery_voltage_v")));
        record.setCumulativeFlowM3(getBigDecimalFromMap(row, HYDROLOGY_FIELD_MAPPING.get("cumulative_flow_m3")));
        record.setAverageVelocityMs(getBigDecimalFromMap(row, HYDROLOGY_FIELD_MAPPING.get("average_velocity_ms")));
        record.setAverageFlowM3s(getBigDecimalFromMap(row, HYDROLOGY_FIELD_MAPPING.get("average_flow_m3s")));
        record.setWaterDepthM(getBigDecimalFromMap(row, HYDROLOGY_FIELD_MAPPING.get("water_depth_m")));
        
        return record;
    }

    private BigDecimal getBigDecimalFromMap(Map<String, Object> row, String fieldName) {
        Object value = row.get(fieldName);
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Number) {
            return BigDecimal.valueOf(((Number) value).doubleValue());
        }
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException e) {
            log.warn("无法转换字段 {} 的值 {} 为 BigDecimal", fieldName, value);
            return null;
        }
    }

    private LocalDateTime getLocalDateTimeFromMap(Map<String, Object> row, String fieldName) {
        Object value = row.get(fieldName);
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDateTime) {
            return (LocalDateTime) value;
        }
        if (value instanceof java.sql.Timestamp) {
            return ((java.sql.Timestamp) value).toLocalDateTime();
        }
        if (value instanceof java.util.Date) {
            return LocalDateTime.ofInstant(((java.util.Date) value).toInstant(), 
                java.time.ZoneId.systemDefault());
        }
        try {
            return LocalDateTime.parse(value.toString());
        } catch (Exception e) {
            log.warn("无法转换字段 {} 的值 {} 为 LocalDateTime", fieldName, value);
            return null;
        }
    }
}
