package cn.iocoder.yudao.module.shuizhi.service.sync;

import cn.iocoder.yudao.module.shuizhi.dal.dataobject.waterquality.WaterQualityRecordDO;
import cn.iocoder.yudao.module.shuizhi.dal.mysql.waterquality.WaterQualityRecordMapper;
import cn.iocoder.yudao.module.sw.dal.dataobject.hydrology.HydrologyRecordDO;
import cn.iocoder.yudao.module.sw.dal.mysql.hydrology.HydrologyRecordMapper;
import cn.iocoder.yudao.module.meteorology.dal.dataobject.MeteorologyRecordDO;
import cn.iocoder.yudao.module.meteorology.dal.mysql.MeteorologyRecordMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Slf4j
@Service
public class ExternalApiSyncServiceImpl implements ExternalApiSyncService {

    @Resource
    private RestTemplate restTemplate;

    @Resource
    private WaterQualityRecordMapper waterQualityRecordMapper;

    @Resource
    private HydrologyRecordMapper hydrologyRecordMapper;

    @Resource(name = "meteorologyNewRecordMapper")
    private MeteorologyRecordMapper meteorologyRecordMapper;

    @Value("${external.monitor.api.base-url:https://api.meotter.net:9065}")
    private String apiBaseUrl;

    @Value("${external.monitor.api.authorization:}")
    private String apiAuthorization;

    @Value("${external.monitor.api.page-size:10}")
    private int apiPageSize;

    @Value("${external.monitor.api.org-id:JG230883001}")
    private String apiOrgId;

    @Value("${external.monitor.api.water-quality.path:/api/Environment_HuanJingSheBei_Data/SearchSheBeiXiangXiDataByYinZiTongJiLeiXing}")
    private String apiWaterQualityPath;

    @Value("${external.monitor.api.hydrology.path:/api/Environment_HuanJingSheBei_Data/SearchSheBeiXiangXiDataByYinZiTongJiLeiXing}")
    private String apiHydrologyPath;

    @Value("${external.monitor.api.water-quality.device-id:24b0d579-5424-4851-9bc9-1e1936462ca4}")
    private String apiWaterQualityDeviceId;

    @Value("${external.monitor.api.hydrology.device-id:a6caf39e-594d-451e-a639-b369595a302d}")
    private String apiHydrologyDeviceId;

    @Value("${external.monitor.api.water-quality.authorization:}")
    private String apiWaterQualityAuthorization;

    @Value("${external.monitor.api.hydrology.authorization:}")
    private String apiHydrologyAuthorization;

    // Meteorology configuration
    @Value("${external.monitor.api.meteorology.path:/api/Environment_HuanJingSheBei_Data/SearchSheBeiXiangXiDataByYinZiTongJiLeiXing}")
    private String apiMeteorologyPath;

    @Value("${external.monitor.api.meteorology.authorization:}")
    private String apiMeteorologyAuthorization;

    @Value("${external.monitor.api.meteorology.station1.name:抓吉}")
    private String apiMetStation1Name;

    @Value("${external.monitor.api.meteorology.station1.device-id:}")
    private String apiMetStation1DeviceId;

    @Value("${external.monitor.api.meteorology.station1.authorization:}")
    private String apiMetStation1Authorization;

    @Value("${external.monitor.api.meteorology.station2.name:四合}")
    private String apiMetStation2Name;

    @Value("${external.monitor.api.meteorology.station2.device-id:}")
    private String apiMetStation2DeviceId;

    @Value("${external.monitor.api.meteorology.station2.authorization:}")
    private String apiMetStation2Authorization;

    private static final DateTimeFormatter YEAR_MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    @Override
    @Transactional
    public int syncWaterQuality(LocalDateTime startTime, LocalDateTime endTime) {
        List<WaterQualityRecordDO> list = fetchWaterQualityFromApi(startTime, endTime);
        int syncCount = 0;
        for (WaterQualityRecordDO record : list) {
            WaterQualityRecordDO existing = waterQualityRecordMapper.selectOne(
                    new LambdaQueryWrapper<WaterQualityRecordDO>()
                            .eq(WaterQualityRecordDO::getRecordDate, record.getRecordDate())
            );
            if (existing == null) {
                waterQualityRecordMapper.insert(record);
            } else {
                record.setId(existing.getId());
                waterQualityRecordMapper.updateById(record);
            }
            syncCount++;
        }
        return syncCount;
    }

    @Override
    @Transactional
    public int syncHydrology(LocalDateTime startTime, LocalDateTime endTime) {
        List<HydrologyRecordDO> list = fetchHydrologyFromApi(startTime, endTime);
        int syncCount = 0;
        for (HydrologyRecordDO record : list) {
            HydrologyRecordDO existing = hydrologyRecordMapper.selectOne(
                    new LambdaQueryWrapper<HydrologyRecordDO>()
                            .eq(HydrologyRecordDO::getRecordDate, record.getRecordDate())
            );
            if (existing == null) {
                hydrologyRecordMapper.insert(record);
            } else {
                record.setId(existing.getId());
                hydrologyRecordMapper.updateById(record);
            }
            syncCount++;
        }
        return syncCount;
    }

    @Override
    @Transactional
    public int syncMeteorology(LocalDateTime startTime, LocalDateTime endTime) {
        int total = 0;
        // station 1
        if (!isBlank(apiMetStation1DeviceId)) {
            List<MeteorologyRecordDO> list1 = fetchMeteorologyFromApi(apiMetStation1DeviceId, apiMetStation1Name,
                    startTime, endTime, resolveAuth("MET1"));
            for (MeteorologyRecordDO record : list1) {
                MeteorologyRecordDO existing = meteorologyRecordMapper.selectOne(
                        new LambdaQueryWrapper<MeteorologyRecordDO>()
                                .eq(MeteorologyRecordDO::getStationId, record.getStationId())
                                .eq(MeteorologyRecordDO::getRecordDate, record.getRecordDate())
                );
                if (existing == null) {
                    meteorologyRecordMapper.insert(record);
                } else {
                    record.setId(existing.getId());
                    meteorologyRecordMapper.updateById(record);
                }
                total++;
            }
        }
        // station 2
        if (!isBlank(apiMetStation2DeviceId)) {
            List<MeteorologyRecordDO> list2 = fetchMeteorologyFromApi(apiMetStation2DeviceId, apiMetStation2Name,
                    startTime, endTime, resolveAuth("MET2"));
            for (MeteorologyRecordDO record : list2) {
                MeteorologyRecordDO existing = meteorologyRecordMapper.selectOne(
                        new LambdaQueryWrapper<MeteorologyRecordDO>()
                                .eq(MeteorologyRecordDO::getStationId, record.getStationId())
                                .eq(MeteorologyRecordDO::getRecordDate, record.getRecordDate())
                );
                if (existing == null) {
                    meteorologyRecordMapper.insert(record);
                } else {
                    record.setId(existing.getId());
                    meteorologyRecordMapper.updateById(record);
                }
                total++;
            }
        }
        return total;
    }

    @Override
    public String performFullSync(LocalDateTime startTime, LocalDateTime endTime) {
        int wq = syncWaterQuality(startTime, endTime);
        int hy = syncHydrology(startTime, endTime);
        int met = syncMeteorology(startTime, endTime);
        return "API 同步完成 - 水质: " + wq + " 条, 水文: " + hy + " 条, 气象: " + met + " 条";
    }

    private List<WaterQualityRecordDO> fetchWaterQualityFromApi(LocalDateTime startTime, LocalDateTime endTime) {
        List<WaterQualityRecordDO> list = new ArrayList<>();
        if (isBlank(apiWaterQualityDeviceId)) return list;
        int page = 1;
        ObjectMapper mapper = new ObjectMapper();
        while (true) {
            try {
                JsonNode root = postForJson(apiWaterQualityPath, apiWaterQualityDeviceId, page, apiPageSize, resolveAuth("WQ"));
                if (root == null || root.path("Code").asInt() != 200) break;
                JsonNode rows = root.path("Data").path("Data");
                if (rows == null || !rows.isArray() || rows.size() == 0) break;
                for (JsonNode n : rows) {
                    String ymStr = asText(n, "日期");
                    if (isBlank(ymStr)) continue;
                    YearMonth ym = parseYearMonth(ymStr);
                    if (ym == null) continue;
                    LocalDateTime ts = ym.atDay(1).atStartOfDay();
                    if (outOfRange(ts, startTime, endTime)) continue;
                    WaterQualityRecordDO r = new WaterQualityRecordDO();
                    r.setRecordDate(ts);
                    r.setBatteryVoltageV(parseBD(n, "电池电压(V)"));
                    r.setTotalDissolvedSolidsGL(parseBD(n, "总溶解固体(g/L)"));
                    r.setCodMgL(parseBD(n, "COD(mg/L)"));
                    r.setWaterTemperatureC(parseBD(n, "水温(℃)"));
                    r.setDissolvedOxygenMgL(parseBD(n, "溶解氧(mg/L)"));
                    r.setTurbidityNtu(parseBD(n, "浊度(NTU)"));
                    r.setConductivityMsCm(parseBD(n, "电导率(mS/cm)"));
                    r.setChlorophyllUgL(parseBD(n, "叶绿素( μg/L)"));
                    r.setCyanobacteriaUgL(parseBD(n, "蓝绿藻( μg/L)"));
                    r.setPh(parseBD(n, "PH(°)"));
                    r.setAmmoniumIonMgL(parseBD(n, "铵离子(mg/L)"));
                    r.setAmmoniaNitrogenMgL(parseBD(n, "氨氮(mg/L)"));
                    r.setSalinityPpt(parseBD(n, "盐度(ppt)"));
                    r.setSuspendedSolidsMgL(parseBD(n, "悬浮物(mg/L)"));
                    r.setTransparencyCm(parseBD(n, "透明度(cm)"));
                    list.add(r);
                }
                int pageCount = root.path("PageCount").asInt(1);
                if (page >= pageCount) break;
                page++;
            } catch (Exception e) {
                log.error("水质 API 拉取失败", e);
                break;
            }
        }
        return list;
    }

    private List<HydrologyRecordDO> fetchHydrologyFromApi(LocalDateTime startTime, LocalDateTime endTime) {
        List<HydrologyRecordDO> list = new ArrayList<>();
        if (isBlank(apiHydrologyDeviceId)) return list;
        int page = 1;
        ObjectMapper mapper = new ObjectMapper();
        while (true) {
            try {
                JsonNode root = postForJson(apiHydrologyPath, apiHydrologyDeviceId, page, apiPageSize, resolveAuth("HY"));
                if (root == null || root.path("Code").asInt() != 200) break;
                JsonNode rows = root.path("Data").path("Data");
                if (rows == null || !rows.isArray() || rows.size() == 0) break;
                for (JsonNode n : rows) {
                    String ymStr = asText(n, "日期");
                    if (isBlank(ymStr)) continue;
                    YearMonth ym = parseYearMonth(ymStr);
                    if (ym == null) continue;
                    LocalDateTime ts = ym.atDay(1).atStartOfDay();
                    if (outOfRange(ts, startTime, endTime)) continue;
                    HydrologyRecordDO r = new HydrologyRecordDO();
                    r.setRecordDate(ts);
                    r.setBatteryVoltageV(parseBD(n, "电池电压(V)"));
                    r.setCumulativeFlowM3(parseBD(n, "累计流量(m³)"));
                    r.setAverageVelocityMs(parseBD(n, "平均流速(m/s)"));
                    r.setAverageFlowM3s(parseBD(n, "平均流量(m³/s)"));
                    r.setWaterDepthM(parseBD(n, "水深(m)"));
                    list.add(r);
                }
                int pageCount = root.path("PageCount").asInt(1);
                if (page >= pageCount) break;
                page++;
            } catch (Exception e) {
                log.error("水文 API 拉取失败", e);
                break;
            }
        }
        return list;
    }

    private List<MeteorologyRecordDO> fetchMeteorologyFromApi(String deviceId, String stationName,
                                                              LocalDateTime startTime, LocalDateTime endTime,
                                                              String tokenOverride) {
        List<MeteorologyRecordDO> list = new ArrayList<>();
        if (isBlank(deviceId)) return list;
        int page = 1;
        while (true) {
            try {
                JsonNode root = postForJson(apiMeteorologyPath, deviceId, page, apiPageSize, tokenOverride);
                if (root == null || root.path("Code").asInt() != 200) break;
                JsonNode rows = root.path("Data").path("Data");
                if (rows == null || !rows.isArray() || rows.size() == 0) break;
                for (JsonNode n : rows) {
                    String ymStr = asText(n, "日期");
                    if (isBlank(ymStr)) continue;
                    YearMonth ym = parseYearMonth(ymStr);
                    if (ym == null) continue;
                    LocalDateTime ts = ym.atDay(1).atStartOfDay();
                    if (outOfRange(ts, startTime, endTime)) continue;
                    
                    // 调试：打印字段名，特别关注四合站2025年4月后的字段变化
                    if ("四合".equals(stationName) && ts.isAfter(LocalDateTime.of(2025, 3, 31, 23, 59))) {
                        log.info("四合站{}月字段名: {}", ts.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")), 
                            String.join(", ", java.util.stream.StreamSupport.stream(
                                    java.util.Spliterators.spliteratorUnknownSize(n.fieldNames(), java.util.Spliterator.ORDERED), false)
                                    .collect(java.util.stream.Collectors.toList())));
                    }
                    
                    MeteorologyRecordDO r = new MeteorologyRecordDO();
                    r.setStationId(deviceId);
                    r.setStationName(stationName);
                    r.setRecordDate(ts);
                    r.setBatteryVoltageV(parseBD(n, "电池电压(V)"));
                    
                    // 统一使用扩展的风向字段候选名（学习抓吉站的成功解析）
                    String[] windCandidates = new String[]{
                        "风向(°)", "风向( ° )", "风向", "平均风向(°)", "平均风向",
                        "主导风向", "主导风向(°)", "主风向", "主风向(°)",
                        "风向角度", "风向角度(°)", "风向（方位）", "平均风向（方位）", "主导风向（方位）",
                        "Wind Direction", "WindDirection", "wind_direction",
                        "风向度数", "风向值", "风向数据", "风向信息"
                    };
                        
                    BigDecimal windDirection = parseWindDirectionDeg(n, windCandidates, "风向");
                    r.setWindDirectionDeg(windDirection);
                    
                    // 如果四合站风向解析失败，记录详细信息
                    if ("四合".equals(stationName) && windDirection == null && ts.isAfter(LocalDateTime.of(2025, 3, 31, 23, 59))) {
                        log.warn("四合站{}月风向解析失败，尝试的候选字段: {}", 
                            ts.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")), 
                            String.join(", ", windCandidates));
                    }
                    
                    r.setAtmosphericPressureHpa(parseBD(n, "大气压力(hpa)"));
                    // 空气温度用更鲁棒的候选列解析，兼容不同标注
                    r.setAirTemperatureC(parseBDSmart(n,
                            new String[]{"空气温度(℃)", "空气温度(°C)", "空气温度", "平均温度(℃)", "平均气温(℃)", "气温(℃)", "气温"},
                            "温度"));
                    r.setAirHumidityPct(parseBDSmart(n,
                            new String[]{"空气湿度(%)", "空气相对湿度(%)", "相对湿度(%)", "湿度(%)", "湿度", "空气湿度%", "相对湿度%", "空气湿度", "相对湿度"},
                            "湿度"));
                    r.setWindSpeedMs(parseBDSmart(n,
                            new String[]{"风速(m/s)", "平均风速(m/s)", "风速( m/s )", "风速(m／s)", "风速m/s", "平均风速"},
                            "风速"));
                    r.setRainfallMm(parseBD(n, "雨量(mm)"));
                    // 如果四合站气温解析失败，打印告警便于排查
                    if ("四合".equals(stationName) && r.getAirTemperatureC() == null && ts.isAfter(LocalDateTime.of(2025, 3, 31, 23, 59))) {
                        log.warn("四合站{}月气温解析失败，已尝试候选: 空气温度(℃)/空气温度(°C)/空气温度/平均温度(℃)/平均气温(℃)/气温(℃)/气温",
                                ts.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")));
                    }
                    list.add(r);
                }
                int pageCount = root.path("PageCount").asInt(1);
                if (page >= pageCount) break;
                page++;
            } catch (Exception e) {
                log.error("气象 API 拉取失败气象（{}），范围: {} - {}", stationName, startTime, endTime, e);
                break;
            }
        }
        return list;
    }

    private JsonNode postForJson(String path, String deviceId, int pageIndex, int pageSize, String tokenOverride) throws Exception {
        String url = joinUrl(apiBaseUrl, path);
        Map<String, Object> body = new HashMap<>();
        body.put("FK_JiGou_ID", apiOrgId);
        body.put("PageIndex", pageIndex);
        body.put("PageSize", pageSize);
        body.put("TongJiLeiXing", "yyyy-MM");
        body.put("SheBei_ID", deviceId);
        body.put("Time", null);
        body.put("FK_SheBeiYinZi_ID", null);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("accept", "application/json, text/plain, */*");
        headers.set("origin", "http://sjgjzrbhq.meotter.net");
        headers.set("referer", "http://sjgjzrbhq.meotter.net/");
        headers.set("user-agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36");
        String token = tokenOverride;
        if (!isBlank(token)) headers.set("authorization", token);
        HttpEntity<Map<String, Object>> req = new HttpEntity<>(body, headers);
        ResponseEntity<String> resp = restTemplate.postForEntity(url, req, String.class);
        if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) return null;
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readTree(resp.getBody());
    }

    private String resolveAuth(String type) {
        if ("WQ".equalsIgnoreCase(type) && !isBlank(apiWaterQualityAuthorization)) return apiWaterQualityAuthorization;
        if (
                ("HY".equalsIgnoreCase(type) && !isBlank(apiHydrologyAuthorization))
        ) return apiHydrologyAuthorization;
        if ("MET1".equalsIgnoreCase(type) && !isBlank(apiMetStation1Authorization)) return apiMetStation1Authorization;
        if ("MET2".equalsIgnoreCase(type) && !isBlank(apiMetStation2Authorization)) return apiMetStation2Authorization;
        if ("MET".equalsIgnoreCase(type) && !isBlank(apiMeteorologyAuthorization)) return apiMeteorologyAuthorization;
        if (!isBlank(apiAuthorization)) return apiAuthorization;
        String[] keys = new String[]{
                // meteorology first
                "EXTERNAL_API_MET_AUTH_ZHUAJI",
                "EXTERNAL_API_MET_AUTH_SIHE",
                "EXTERNAL_API_MET_AUTH",
                // per-endpoint
                "EXTERNAL_API_WQ_AUTH",
                "EXTERNAL_API_HY_AUTH",
                // generic
                "EXTERNAL_MONITOR_API_AUTHORIZATION",
                "EXTERNAL_API_AUTHORIZATION",
                "EXTERNAL_MONITOR_API_AUTH",
                "EXTERNAL_API_AUTH"
        };
        for (String k : keys) {
            String v = System.getenv(k);
            if (!isBlank(v)) return v;
        }
        return null;
    }

    private static boolean outOfRange(LocalDateTime ts, LocalDateTime start, LocalDateTime end) {
        if (start != null && ts.isBefore(start)) return true;
        if (end != null && ts.isAfter(end)) return true;
        return false;
    }

    private static YearMonth parseYearMonth(String s) {
        try { return YearMonth.parse(s, YEAR_MONTH_FMT); } catch (Exception ignore) { return null; }
    }

    private static String joinUrl(String base, String path) {
        if (base == null) return path;
        if (path == null) return base;
        if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        if (!path.startsWith("/")) path = "/" + path;
        return base + path;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static BigDecimal parseBD(JsonNode node, String key) {
        JsonNode v = node.get(key);
        if (v == null || v.isNull()) return null;
        String s = v.asText();
        if (isBlank(s)) return null;
        try { return new BigDecimal(s.trim()); } catch (Exception e) {
            try {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("[-+]?\\d+(?:\\.\\d+)?").matcher(s);
                if (m.find()) return new BigDecimal(m.group());
            } catch (Exception ignore) {}
            return null;
        }
    }

    private static String asText(JsonNode node, String key) {
        JsonNode v = node.get(key);
        return v == null || v.isNull() ? null : v.asText();
    }

    /**
     * 更健壮的字段解析：
     * - 依次尝试多个候选列名；
     * - 支持中英文括号/全角百分号/空格差异的列名匹配；
     */
    private static BigDecimal parseBDSmart(JsonNode node, String[] candidates, String fallbackLabel) {
        // 1) 直接精确匹配候选键
        if (candidates != null) {
            for (String k : candidates) {
                BigDecimal v = parseBD(node, k);
                if (v != null) return v;
            }
        }
        String fallback = fallbackLabel == null ? "" : fallbackLabel;
        String[] keys = (candidates != null && candidates.length > 0) ? candidates : new String[]{fallback};

        // 2) 严格归一化后的等值匹配
        java.util.Iterator<String> it1 = node.fieldNames();
        java.util.Map<String, String> strictMap = new java.util.HashMap<>();
        while (it1.hasNext()) {
            String real = it1.next();
            strictMap.put(normalizeKey(real), real);
        }
        for (String k : keys) {
            String norm = normalizeKey(k);
            String real = strictMap.get(norm);
            if (real != null) {
                BigDecimal v = parseBD(node, real);
                if (v != null) return v;
            }
        }

        // 3) 宽松归一化（去括号/单位）+ 包含匹配
        java.util.Iterator<String> it2 = node.fieldNames();
        java.util.Map<String, String> looseMap = new java.util.HashMap<>();
        while (it2.hasNext()) {
            String real = it2.next();
            looseMap.put(normalizeKeyLoose(real), real);
        }
        for (String k : keys) {
            String normLoose = normalizeKeyLoose(k);
            // 3.1 等值
            String exact = looseMap.get(normLoose);
            if (exact != null) {
                BigDecimal v = parseBD(node, exact);
                if (v != null) return v;
            }
            // 3.2 包含（字段包含候选 或 候选包含字段）
            for (java.util.Map.Entry<String, String> e : looseMap.entrySet()) {
                String fieldKey = e.getKey();
                if (fieldKey.contains(normLoose) || normLoose.contains(fieldKey)) {
                    BigDecimal v = parseBD(node, e.getValue());
                    if (v != null) return v;
                }
            }
        }
        return null;
    }

    private static String normalizeKey(String s) {
        if (s == null) return "";
        String v = s;
        // 替换全角/中文标点为半角
        v = v.replace('（', '(')
             .replace('）', ')')
             .replace('％', '%')
             .replace('／', '/')
             .replace('°', '°'); // 保留度符，仅去空格
        // 去掉所有空格
        v = v.replace(" ", "");
        return v;
    }

    // 更宽松的键归一化：去除括号及其内容、去除单位符号
    private static String normalizeKeyLoose(String s) {
        if (s == null) return "";
        String v = normalizeKey(s);
        // 去掉括号及其中内容
        v = v.replaceAll("\\(.*?\\)", "");
        // 去掉常见单位符号
        v = v.replace("%", "").replace("°", "").replace("/", "");
        return v;
    }

    // 智能解析风向（度）：支持数值或文本方向（含中文方位）
    private static BigDecimal parseWindDirectionDeg(JsonNode node, String[] candidates, String fallbackLabel) {
        // 先按数值解析
        BigDecimal v = parseBDSmart(node, candidates, fallbackLabel);
        if (v != null) return v;
        // 退化为文本解析，尝试从文本提取数值或将文本映射为角度
        String text = parseTextSmart(node, candidates, fallbackLabel);
        if (isBlank(text)) return null;
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("[-+]?\\d+(?:\\.\\d+)?").matcher(text);
            if (m.find()) return new BigDecimal(m.group());
        } catch (Exception ignore) {}
        return mapWindTextToDeg(text);
    }

    // 文本解析：按 parseBDSmart 的键匹配策略返回字符串值
    private static String parseTextSmart(JsonNode node, String[] candidates, String fallbackLabel) {
        if (candidates != null) {
            for (String k : candidates) {
                String t = asText(node, k);
                if (!isBlank(t)) return t;
            }
        }
        String fallback = fallbackLabel == null ? "" : fallbackLabel;
        String[] keys = (candidates != null && candidates.length > 0) ? candidates : new String[]{fallback};

        java.util.Iterator<String> it1 = node.fieldNames();
        java.util.Map<String, String> strictMap = new java.util.HashMap<>();
        while (it1.hasNext()) {
            String real = it1.next();
            strictMap.put(normalizeKey(real), real);
        }
        for (String k : keys) {
            String real = strictMap.get(normalizeKey(k));
            if (real != null) {
                String t = asText(node, real);
                if (!isBlank(t)) return t;
            }
        }

        java.util.Iterator<String> it2 = node.fieldNames();
        java.util.Map<String, String> looseMap = new java.util.HashMap<>();
        while (it2.hasNext()) {
            String real = it2.next();
            looseMap.put(normalizeKeyLoose(real), real);
        }
        for (String k : keys) {
            String normLoose = normalizeKeyLoose(k);
            String exact = looseMap.get(normLoose);
            if (exact != null) {
                String t = asText(node, exact);
                if (!isBlank(t)) return t;
            }
            for (java.util.Map.Entry<String, String> e : looseMap.entrySet()) {
                String fieldKey = e.getKey();
                if (fieldKey.contains(normLoose) || normLoose.contains(fieldKey)) {
                    String t = asText(node, e.getValue());
                    if (!isBlank(t)) return t;
                }
            }
        }
        return null;
    }

    // 将文本方位映射为角度（支持中文/英文方向，16方位）
    private static BigDecimal mapWindTextToDeg(String s) {
        if (s == null) return null;
        String v = s.trim().toUpperCase();
        // 中文转英文字母
        v = v.replace("北", "N").replace("东", "E").replace("南", "S").replace("西", "W");
        // 去掉描述性文字
        v = v.replace("风", "").replace("向", "").replace("度", "").replace(" ", "");
        java.util.Map<String, BigDecimal> map = new java.util.HashMap<>();
        map.put("N", new BigDecimal("0"));
        map.put("NNE", new BigDecimal("22.5"));
        map.put("NE", new BigDecimal("45"));
        map.put("ENE", new BigDecimal("67.5"));
        map.put("E", new BigDecimal("90"));
        map.put("ESE", new BigDecimal("112.5"));
        map.put("SE", new BigDecimal("135"));
        map.put("SSE", new BigDecimal("157.5"));
        map.put("S", new BigDecimal("180"));
        map.put("SSW", new BigDecimal("202.5"));
        map.put("SW", new BigDecimal("225"));
        map.put("WSW", new BigDecimal("247.5"));
        map.put("W", new BigDecimal("270"));
        map.put("WNW", new BigDecimal("292.5"));
        map.put("NW", new BigDecimal("315"));
        map.put("NNW", new BigDecimal("337.5"));

        // 直接命中
        if (map.containsKey(v)) return map.get(v);
        // 宽松包含匹配
        String[] keys = new String[]{"NNE","ENE","ESE","SSE","SSW","WSW","WNW","NNW","NE","SE","SW","NW","N","E","S","W"};
        for (String k : keys) {
            if (v.contains(k)) return map.get(k);
        }
        return null;
    }
}
