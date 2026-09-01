package cn.iocoder.yudao.module.meteorology.service.sync;

import cn.iocoder.yudao.module.meteorology.dal.dataobject.MeteorologyRecordDO;
import cn.iocoder.yudao.module.meteorology.dal.mysql.MeteorologyRecordMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpStatusCodeException;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Slf4j
public class MeteorologyExternalApiSyncServiceImpl implements MeteorologyExternalApiSyncService {

    @Resource(name = "meteorologyNewRecordMapper")
    private MeteorologyRecordMapper meteorologyRecordMapper;

    @Resource
    private RestTemplate restTemplate;

    @Value("${external.monitor.api.base-url:https://api.meotter.net:9065}")
    private String apiBaseUrl;

    @Value("${external.monitor.api.page-size:10}")
    private int apiPageSize;

    @Value("${external.monitor.api.org-id:JG230883001}")
    private String apiOrgId;

    @Value("${external.monitor.api.meteorology.path:/api/Environment_HuanJingSheBei_Data/SearchSheBeiXiangXiDataByYinZiTongJiLeiXing}")
    private String apiMeteorologyPath;

    @Value("${external.monitor.api.meteorology.station1.name:抓吉}")
    private String apiMetStation1Name;

    @Value("${external.monitor.api.meteorology.station1.device-id:}")
    private String apiMetStation1DeviceId;

    @Value("${external.monitor.api.meteorology.station2.name:四合}")
    private String apiMetStation2Name;

    @Value("${external.monitor.api.meteorology.station2.device-id:}")
    private String apiMetStation2DeviceId;

    @Value("${external.monitor.api.authorization:}")
    private String apiAuthorization;

    @Value("${external.monitor.api.meteorology.authorization:}")
    private String apiMeteorologyAuthorization;

    @Value("${external.monitor.api.meteorology.station1.authorization:}")
    private String apiMetStation1Authorization;

    @Value("${external.monitor.api.meteorology.station2.authorization:}")
    private String apiMetStation2Authorization;

    private static final DateTimeFormatter YEAR_MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    @Override
    @Transactional
    public int syncMeteorologyFromExternalApi(LocalDateTime startTime, LocalDateTime endTime) {
        int total = 0;
        // station 1 - 抓吉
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
        // station 2 - 四合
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

    private List<MeteorologyRecordDO> fetchMeteorologyFromApi(String deviceId, String stationName,
                                                              LocalDateTime startTime, LocalDateTime endTime,
                                                              String tokenOverride) {
        List<MeteorologyRecordDO> list = new ArrayList<>();
        if (isBlank(deviceId)) return list;

        // 当提供时间范围时，优先尝试不带 Time 的批量分页（与水文/水质一致），然后对缺失的月份再按月补齐；否则维持旧行为（Time=null）
        if (startTime != null && endTime != null) {
            // 已覆盖的月份集合，避免重复
            java.util.Set<YearMonth> covered = new java.util.HashSet<>();

            // 1) 尝试不带 Time 的批量分页，按范围过滤
            int pageBulk = 1;
            boolean anyBulk = false;
            while (true) {
                try {
                    JsonNode root = postForJson(apiMeteorologyPath, deviceId, pageBulk, apiPageSize, tokenOverride, null);
                    if (root == null || root.path("Code").asInt() != 200) break;
                    JsonNode rows = root.path("Data").path("Data");
                    if (rows == null || !rows.isArray() || rows.size() == 0) break;
                    anyBulk = true;
                    if (pageBulk == 1) {
                        try {
                            JsonNode first = rows.get(0);
                            if (first != null) {
                                log.info("外部API字段(批量): station={} page={} fields={}", stationName, pageBulk, joinFieldNames(first));
                            }
                        } catch (Exception ignore) {}
                    }

                    for (JsonNode n : rows) {
                        YearMonth ym = extractYearMonth(n);
                        if (ym == null) {
                            log.warn("未能解析日期字段(批量)，station={}，可用字段={}，记录跳过", stationName, joinFieldNames(n));
                            continue;
                        }
                        LocalDateTime ts = ym.atDay(1).atStartOfDay();
                        if (outOfRange(ts, startTime, endTime)) continue;

                        MeteorologyRecordDO r = new MeteorologyRecordDO();
                        r.setStationId(deviceId);
                        r.setStationName(stationName);
                        r.setRecordDate(ts);
                        r.setBatteryVoltageV(parseBD(n, "电池电压(V)"));
                        String[] windCandidates = new String[]{
                                "风向(°)", "风向( ° )", "风向", "平均风向(°)", "平均风向",
                                "主导风向", "主导风向(°)", "风向角度", "风向角度(°)",
                                "Wind Direction", "WindDirection", "wind_direction",
                                "风向度数", "风向值", "风向数据", "风向信息"
                        };
                        BigDecimal windDirection = parseWindDirectionDeg(n, windCandidates, "风向");
                        r.setWindDirectionDeg(windDirection);
                        r.setAtmosphericPressureHpa(parseBD(n, "大气压力(hpa)"));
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
                        if (isDebugMonth(ym)) {
                            String rawDate = parseTextSmart(n, new String[]{"日期","月份","年月","统计月份","统计时间","时间","监测时间","统计年月","日期(月)","日期（月份）","日期范围","时间范围","统计日期","统计区间","月份区间","月份展示"}, "日期");
                            String rawTemp = parseTextSmart(n, new String[]{"空气温度()","空气温度(C)","空气温度","平均温度()","平均气温()","气温()","气温"}, "温度");
                            String rawHum = parseTextSmart(n, new String[]{"空气湿度(%)","空气相对湿度(%)","相对湿度(%)","湿度(%)","湿度","空气湿度%","相对湿度%","空气湿度","相对湿度"}, "湿度");
                            String rawWS = parseTextSmart(n, new String[]{"风速(m/s)","平均风速(m/s)","风速( m/s )","风速(m／s)","风速m/s","平均风速"}, "风速");
                            String rawWind = parseTextSmart(n, windCandidates, "风向");
                            String rawP = asText(n, "大气压力(hpa)");
                            String rawRain = asText(n, "雨量(mm)");
                            String rawBat = asText(n, "电池电压(V)");
                            log.info("调试[气象解析] station={} ym={} rawDate='{}' temp={} rawTemp='{}' hum={} rawHum='{}' windDirDeg={} rawWind='{}' windSpeed={} rawWS='{}' pressure={} rawP='{}' rain={} rawRain='{}' battery={} rawBat='{}'",
                                    stationName, ym.toString(), rawDate,
                                    r.getAirTemperatureC(), rawTemp,
                                    r.getAirHumidityPct(), rawHum,
                                    r.getWindDirectionDeg(), rawWind,
                                    r.getWindSpeedMs(), rawWS,
                                    r.getAtmosphericPressureHpa(), rawP,
                                    r.getRainfallMm(), rawRain,
                                    r.getBatteryVoltageV(), rawBat);
                        }
                        list.add(r);
                        covered.add(ym);
                    }
                    int pageCount = root.path("PageCount").asInt(1);
                    if (pageBulk >= pageCount) break;
                    pageBulk++;
                } catch (Exception e) {
                    log.error("气象 API 拉取失败(批量)（{}），范围: {} - {}", stationName, startTime, endTime, e);
                    break;
                }
            }

            // 2) 逐月请求，对缺失月份补齐（即使批量有数据，也继续补齐缺失月份，避免时间段尾部丢失）
            YearMonth startYm = YearMonth.from(startTime);
            YearMonth endYm = YearMonth.from(endTime);
            for (YearMonth cur = startYm; !cur.isAfter(endYm); cur = cur.plusMonths(1)) {
                if (covered.contains(cur)) {
                    continue; // 已通过批量覆盖
                }
                int page = 1;
                while (true) {
                    try {
                        String timeStr = cur.format(YEAR_MONTH_FMT);
                        JsonNode root = postForJson(apiMeteorologyPath, deviceId, page, apiPageSize, tokenOverride, timeStr);
                        if (root == null || root.path("Code").asInt() != 200) break;
                        JsonNode rows = root.path("Data").path("Data");
                        if (rows == null || !rows.isArray() || rows.size() == 0) break;
                        if (page == 1) {
                            try {
                                JsonNode first = rows.get(0);
                                if (first != null) {
                                    log.info("外部API字段: station={} month={} page={} fields={}", stationName, timeStr, page, joinFieldNames(first));
                                }
                            } catch (Exception ignore) {}
                        }

                        for (JsonNode n : rows) {
                            YearMonth ym = extractYearMonth(n);
                            if (ym == null) {
                                log.warn("未能解析日期字段，station={}，可用字段={}，记录跳过", stationName, joinFieldNames(n));
                                continue;
                            }
                            LocalDateTime ts = ym.atDay(1).atStartOfDay();
                            if (outOfRange(ts, startTime, endTime)) continue;

                            if ("四合".equals(stationName) && ts.isAfter(LocalDateTime.of(2025, 3, 31, 23, 59))) {
                                log.info("四合站{}月字段名: {}", ts.format(DateTimeFormatter.ofPattern("yyyy-MM")),
                                        String.join(", ", java.util.stream.StreamSupport.stream(
                                                java.util.Spliterators.spliteratorUnknownSize(n.fieldNames(), java.util.Spliterator.ORDERED), false)
                                                .collect(java.util.stream.Collectors.toList())));
                            }

                            MeteorologyRecordDO r = new MeteorologyRecordDO();
                            r.setStationId(deviceId);
                            r.setStationName(stationName);
                            r.setRecordDate(ts);
                            r.setBatteryVoltageV(parseBD(n, "电池电压(V)"));

                            String[] windCandidates = new String[]{
                                    "风向(°)", "风向( ° )", "风向", "平均风向(°)", "平均风向",
                                    "主导风向", "主导风向(°)", "风向角度", "风向角度(°)",
                                    "Wind Direction", "WindDirection", "wind_direction",
                                    "风向度数", "风向值", "风向数据", "风向信息"
                            };
                            BigDecimal windDirection = parseWindDirectionDeg(n, windCandidates, "风向");
                            r.setWindDirectionDeg(windDirection);

                            if ("四合".equals(stationName) && windDirection == null && ts.isAfter(LocalDateTime.of(2025, 3, 31, 23, 59))) {
                                log.warn("四合站{}月风向解析失败，尝试的候选字段: {}",
                                        ts.format(DateTimeFormatter.ofPattern("yyyy-MM")),
                                        String.join(", ", windCandidates));
                            }

                            r.setAtmosphericPressureHpa(parseBD(n, "大气压力(hpa)"));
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
                        if (isDebugMonth(ym)) {
                            String rawDate = parseTextSmart(n, new String[]{"日期","月份","年月","统计月份","统计时间","时间","监测时间","统计年月","日期(月)","日期（月份）","日期范围","时间范围","统计日期","统计区间","月份区间","月份展示"}, "日期");
                            String rawTemp = parseTextSmart(n, new String[]{"空气温度()","空气温度(C)","空气温度","平均温度()","平均气温()","气温()","气温"}, "温度");
                            String rawHum = parseTextSmart(n, new String[]{"空气湿度(%)","空气相对湿度(%)","相对湿度(%)","湿度(%)","湿度","空气湿度%","相对湿度%","空气湿度","相对湿度"}, "湿度");
                            String rawWS = parseTextSmart(n, new String[]{"风速(m/s)","平均风速(m/s)","风速( m/s )","风速(m／s)","风速m/s","平均风速"}, "风速");
                            String rawWind = parseTextSmart(n, windCandidates, "风向");
                            String rawP = asText(n, "大气压力(hpa)");
                            String rawRain = asText(n, "雨量(mm)");
                            String rawBat = asText(n, "电池电压(V)");
                            log.info("调试[气象解析] station={} ym={} rawDate='{}' temp={} rawTemp='{}' hum={} rawHum='{}' windDirDeg={} rawWind='{}' windSpeed={} rawWS='{}' pressure={} rawP='{}' rain={} rawRain='{}' battery={} rawBat='{}'",
                                    stationName, ym.toString(), rawDate,
                                    r.getAirTemperatureC(), rawTemp,
                                    r.getAirHumidityPct(), rawHum,
                                    r.getWindDirectionDeg(), rawWind,
                                    r.getWindSpeedMs(), rawWS,
                                    r.getAtmosphericPressureHpa(), rawP,
                                    r.getRainfallMm(), rawRain,
                                    r.getBatteryVoltageV(), rawBat);
                        }
                            list.add(r);
                        }
                        int pageCount = root.path("PageCount").asInt(1);
                        if (page >= pageCount) break;
                        page++;
                    } catch (Exception e) {
                        log.error("气象 API 拉取失败（{}），month={}, 范围: {} - {}", stationName, cur.format(YEAR_MONTH_FMT), startTime, endTime, e);
                        break;
                    }
                }
            }
            return list;
        }

        // 旧行为：不传 Time，按服务端默认范围分页
        int page = 1;
        while (true) {
            try {
                JsonNode root = postForJson(apiMeteorologyPath, deviceId, page, apiPageSize, tokenOverride, null);
                if (root == null || root.path("Code").asInt() != 200) break;
                JsonNode rows = root.path("Data").path("Data");
                if (rows == null || !rows.isArray() || rows.size() == 0) break;
                if (page == 1) {
                    try {
                        JsonNode first = rows.get(0);
                        if (first != null) {
                            log.info("外部API字段: station={} page={} fields={}", stationName, page, joinFieldNames(first));
                        }
                    } catch (Exception ignore) {}
                }

                for (JsonNode n : rows) {
                    YearMonth ym = extractYearMonth(n);
                    if (ym == null) {
                        log.warn("未能解析日期字段，station={}，可用字段={}，记录跳过", stationName, joinFieldNames(n));
                        continue;
                    }
                    LocalDateTime ts = ym.atDay(1).atStartOfDay();
                    if (outOfRange(ts, startTime, endTime)) continue;

                    MeteorologyRecordDO r = new MeteorologyRecordDO();
                    r.setStationId(deviceId);
                    r.setStationName(stationName);
                    r.setRecordDate(ts);
                    r.setBatteryVoltageV(parseBD(n, "电池电压(V)"));
                    String[] windCandidates = new String[]{
                            "风向(°)", "风向( ° )", "风向", "平均风向(°)", "平均风向",
                            "主导风向", "主导风向(°)", "风向角度", "风向角度(°)",
                            "Wind Direction", "WindDirection", "wind_direction",
                            "风向度数", "风向值", "风向数据", "风向信息"
                    };
                    BigDecimal windDirection = parseWindDirectionDeg(n, windCandidates, "风向");
                    r.setWindDirectionDeg(windDirection);
                    r.setAtmosphericPressureHpa(parseBD(n, "大气压力(hpa)"));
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
                        if (isDebugMonth(ym)) {
                            String rawDate = parseTextSmart(n, new String[]{"日期","月份","年月","统计月份","统计时间","时间","监测时间","统计年月","日期(月)","日期（月份）","日期范围","时间范围","统计日期","统计区间","月份区间","月份展示"}, "日期");
                            String rawTemp = parseTextSmart(n, new String[]{"空气温度()","空气温度(C)","空气温度","平均温度()","平均气温()","气温()","气温"}, "温度");
                            String rawHum = parseTextSmart(n, new String[]{"空气湿度(%)","空气相对湿度(%)","相对湿度(%)","湿度(%)","湿度","空气湿度%","相对湿度%","空气湿度","相对湿度"}, "湿度");
                            String rawWS = parseTextSmart(n, new String[]{"风速(m/s)","平均风速(m/s)","风速( m/s )","风速(m／s)","风速m/s","平均风速"}, "风速");
                            String rawWind = parseTextSmart(n, windCandidates, "风向");
                            String rawP = asText(n, "大气压力(hpa)");
                            String rawRain = asText(n, "雨量(mm)");
                            String rawBat = asText(n, "电池电压(V)");
                            log.info("调试[气象解析] station={} ym={} rawDate='{}' temp={} rawTemp='{}' hum={} rawHum='{}' windDirDeg={} rawWind='{}' windSpeed={} rawWS='{}' pressure={} rawP='{}' rain={} rawRain='{}' battery={} rawBat='{}'",
                                    stationName, ym.toString(), rawDate,
                                    r.getAirTemperatureC(), rawTemp,
                                    r.getAirHumidityPct(), rawHum,
                                    r.getWindDirectionDeg(), rawWind,
                                    r.getWindSpeedMs(), rawWS,
                                    r.getAtmosphericPressureHpa(), rawP,
                                    r.getRainfallMm(), rawRain,
                                    r.getBatteryVoltageV(), rawBat);
                        }
                    list.add(r);
                }
                int pageCount = root.path("PageCount").asInt(1);
                if (page >= pageCount) break;
                page++;
            } catch (Exception e) {
                log.error("气象 API 拉取失败（{}），范围: {} - {}", stationName, startTime, endTime, e);
                break;
            }
        }
        return list;
    }

    private JsonNode postForJson(String path, String deviceId, int pageIndex, int pageSize, String tokenOverride) throws Exception {
        return postForJson(path, deviceId, pageIndex, pageSize, tokenOverride, null);
    }

    private JsonNode postForJson(String path, String deviceId, int pageIndex, int pageSize, String tokenOverride, String timeParam) throws Exception {
        String url = joinUrl(apiBaseUrl, path);
        Map<String, Object> body = new HashMap<>();
        body.put("FK_JiGou_ID", apiOrgId);
        body.put("PageIndex", pageIndex);
        body.put("PageSize", pageSize);
        body.put("TongJiLeiXing", "yyyy-MM");
        body.put("SheBei_ID", deviceId);
        body.put("Time", timeParam);
        body.put("FK_SheBeiYinZi_ID", null);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("accept", "application/json, text/plain, */*");
        headers.set("origin", "http://sjgjzrbhq.meotter.net");
        headers.set("referer", "http://sjgjzrbhq.meotter.net/");
        headers.set("user-agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/144.0.0.0 Safari/537.36 Edg/144.0.0.0");
        headers.set("accept-language", "zh-CN,zh;q=0.9,en;q=0.8,en-GB;q=0.7,en-US;q=0.6");
        String token = tokenOverride;
        if (!isBlank(token)) headers.set("authorization", token);
        HttpEntity<Map<String, Object>> req = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<String> resp = restTemplate.postForEntity(url, req, String.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                log.warn("外部API HTTP失败: status={} url={} device={} pageIndex={} time={}", resp.getStatusCodeValue(), url, deviceId, pageIndex, timeParam);
                return null;
            }
            ObjectMapper mapper = new ObjectMapper();
            JsonNode json = mapper.readTree(resp.getBody());
            int code = json.path("Code").asInt(-1);
            if (code != 200) {
                String msg = json.path("Message").asText("");
                log.warn("外部API业务失败: code={} msg='{}' url={} device={} pageIndex={} time={}", code, msg, url, deviceId, pageIndex, timeParam);
            } else {
                try {
                    int pageCount = json.path("PageCount").asInt(-1);
                    int rowSize = Math.max(0, json.path("Data").path("Data").size());
                    log.info("外部API成功: device={} time={} pageIndex={}/{} rows={}", deviceId, timeParam, pageIndex, pageCount, rowSize);
                } catch (Exception ignore) {}
            }
            return json;
        } catch (HttpStatusCodeException ex) {
            String respBody = ex.getResponseBodyAsString();
            log.error("外部API HTTP异常: status={} url={} device={} pageIndex={} time={} body={}",
                    ex.getStatusCode().value(), url, deviceId, pageIndex, timeParam, truncate(respBody, 500));
            return null;
        }
    }

    private String resolveAuth(String type) {
        // 1) 优先从环境变量读取（便于运营替换令牌）：按站点→通用的优先级
        String[] envKeys;
        if ("MET1".equalsIgnoreCase(type)) {
            envKeys = new String[]{
                    "EXTERNAL_API_MET_AUTH_ZHUAJI",
                    "EXTERNAL_API_MET_STATION1_AUTH",
                    "EXTERNAL_API_MET_AUTH",
                    "EXTERNAL_API_METEOROLOGY_AUTH",
                    "EXTERNAL_MONITOR_API_AUTHORIZATION",
                    "EXTERNAL_API_AUTHORIZATION",
                    "EXTERNAL_MONITOR_API_AUTH",
                    "EXTERNAL_API_AUTH"
            };
        } else if ("MET2".equalsIgnoreCase(type)) {
            envKeys = new String[]{
                    "EXTERNAL_API_MET_AUTH_SIHE",
                    "EXTERNAL_API_MET_STATION2_AUTH",
                    "EXTERNAL_API_MET_AUTH",
                    "EXTERNAL_API_METEOROLOGY_AUTH",
                    "EXTERNAL_MONITOR_API_AUTHORIZATION",
                    "EXTERNAL_API_AUTHORIZATION",
                    "EXTERNAL_MONITOR_API_AUTH",
                    "EXTERNAL_API_AUTH"
            };
        } else {
            envKeys = new String[]{
                    "EXTERNAL_API_MET_AUTH",
                    "EXTERNAL_API_METEOROLOGY_AUTH",
                    "EXTERNAL_MONITOR_API_AUTHORIZATION",
                    "EXTERNAL_API_AUTHORIZATION",
                    "EXTERNAL_MONITOR_API_AUTH",
                    "EXTERNAL_API_AUTH"
            };
        }
        for (String k : envKeys) {
            String v = System.getenv(k);
            if (!isBlank(v)) {
                log.debug("使用环境变量令牌: {} (type={})", k, type);
                return v;
            }
        }

        // 2) 回退到 application-local.yaml 的显式配置
        if ("MET1".equalsIgnoreCase(type) && !isBlank(apiMetStation1Authorization)) return apiMetStation1Authorization;
        if ("MET2".equalsIgnoreCase(type) && !isBlank(apiMetStation2Authorization)) return apiMetStation2Authorization;
        if ("MET".equalsIgnoreCase(type) && !isBlank(apiMeteorologyAuthorization)) return apiMeteorologyAuthorization;
        if (!isBlank(apiAuthorization)) return apiAuthorization;

        log.warn("未找到有效的授权令牌 (type={}), 请检查配置或环境变量", type);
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

    private static boolean isDebugMonth(YearMonth ym) {
        // 临时启用所有月份的调试日志
        return true;
    }

    /**
     * 从一条记录中提取 YearMonth，兼容多种字段名与格式
     */
    private static YearMonth extractYearMonth(JsonNode node) {
        // 常见候选字段，扩展包含“范围/区间/统计日期”等表达
        String[] keys = new String[]{
                "日期", "月份", "年月", "统计月份", "统计时间", "时间", "监测时间", "统计年月",
                "日期(月)", "日期（月份）", "日期范围", "时间范围", "统计日期", "统计区间", "月份区间", "月份展示"
        };
        String text = parseTextSmart(node, keys, "日期");
        if (!isBlank(text)) {
            YearMonth ym = parseYearMonthFlexible(text);
            if (ym != null) return ym;
            // 尝试从具体日期推导月份
            LocalDate d = parseLocalDateFlexible(text);
            if (d != null) return YearMonth.from(d);
        }

        // 兜底：扫描所有字段的文本，提取第一个可能的 yyyy-MM 或 yyyy/M 或 yyyy年MM 月模式
        try {
            java.util.Iterator<String> it = node.fieldNames();
            while (it.hasNext()) {
                String field = it.next();
                String val = asText(node, field);
                if (isBlank(val)) continue;
                YearMonth ym = parseYearMonthFlexible(val);
                if (ym != null) return ym;
                LocalDate d = parseLocalDateFlexible(val);
                if (d != null) return YearMonth.from(d);
                // 进一步：正则匹配字符串中出现的第一个 年-月 片段
                try {
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{4})[^0-9]+(\\d{1,2})").matcher(val);
                    if (m.find()) {
                        int y = Integer.parseInt(m.group(1));
                        int mm = Integer.parseInt(m.group(2));
                        if (mm >= 1 && mm <= 12) return YearMonth.of(y, mm);
                    }
                } catch (Exception ignore) {}
            }
        } catch (Exception ignore) {}

        return null;
    }

    private static YearMonth parseYearMonthFlexible(String s) {
        if (s == null) return null;
        String t = s.trim();
        String[] fmts = new String[]{"yyyy-MM", "yyyy-M", "yyyy/MM", "yyyy/M", "yyyy.MM", "yyyy年MM月", "yyyy年M月"};
        for (String f : fmts) {
            try { return YearMonth.parse(t, DateTimeFormatter.ofPattern(f)); } catch (Exception ignore) {}
        }
        // 正则兜底：提取 年 和 月 的数字
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{4})[^0-9]+(\\d{1,2})").matcher(t);
            if (m.find()) {
                int year = Integer.parseInt(m.group(1));
                int month = Integer.parseInt(m.group(2));
                if (month >= 1 && month <= 12) return YearMonth.of(year, month);
            }
        } catch (Exception ignore) {}
        return null;
    }

    private static LocalDate parseLocalDateFlexible(String s) {
        if (s == null) return null;
        String t = s.trim();
        String[] fmts = new String[]{
                "yyyy-MM-dd", "yyyy-M-d", "yyyy/MM/dd", "yyyy/M/d", "yyyy年M月d日", "yyyy年MM月dd日"
        };
        for (String f : fmts) {
            try { return LocalDate.parse(t, DateTimeFormatter.ofPattern(f)); } catch (Exception ignore) {}
        }
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{4})[^0-9]+(\\d{1,2})[^0-9]+(\\d{1,2})").matcher(t);
            if (m.find()) {
                int year = Integer.parseInt(m.group(1));
                int month = Integer.parseInt(m.group(2));
                int day = Integer.parseInt(m.group(3));
                return LocalDate.of(year, Math.min(Math.max(month,1),12), Math.min(Math.max(day,1),28));
            }
        } catch (Exception ignore) {}
        return null;
    }

    private static String joinFieldNames(JsonNode node) {
        try {
            java.util.Iterator<String> it = node.fieldNames();
            java.util.List<String> names = new java.util.ArrayList<>();
            while (it.hasNext()) names.add(it.next());
            return String.join(", ", names);
        } catch (Exception e) {
            return "";
        }
    }

    private static String joinUrl(String base, String path) {
        if (base == null) return path;
        if (path == null) return base;
        if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        if (!path.startsWith("/")) path = "/" + path;
        return base + path;
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max) + "...";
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

    private static BigDecimal parseBDSmart(JsonNode node, String[] candidates, String fallbackLabel) {
        if (candidates != null) {
            for (String k : candidates) {
                BigDecimal v = parseBD(node, k);
                if (v != null) return v;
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
            String norm = normalizeKey(k);
            String real = strictMap.get(norm);
            if (real != null) {
                BigDecimal v = parseBD(node, real);
                if (v != null) return v;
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
                BigDecimal v = parseBD(node, exact);
                if (v != null) return v;
            }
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
        v = v.replace('（', '(')
             .replace('）', ')')
             .replace('％', '%')
             .replace('／', '/')
             .replace('°', '°');
        v = v.replace(" ", "");
        return v;
    }

    private static String normalizeKeyLoose(String s) {
        if (s == null) return "";
        String v = normalizeKey(s);
        v = v.replaceAll("\\(.*?\\)", "");
        v = v.replace("%", "").replace("°", "").replace("/", "");
        return v;
    }

    private static BigDecimal parseWindDirectionDeg(JsonNode node, String[] candidates, String fallbackLabel) {
        BigDecimal v = parseBDSmart(node, candidates, fallbackLabel);
        if (v != null) return v;
        String text = parseTextSmart(node, candidates, fallbackLabel);
        if (isBlank(text)) return null;
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("[-+]?\\d+(?:\\.\\d+)?").matcher(text);
            if (m.find()) return new BigDecimal(m.group());
        } catch (Exception ignore) {}
        return mapWindTextToDeg(text);
    }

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

    private static BigDecimal mapWindTextToDeg(String s) {
        if (s == null) return null;
        String v = s.trim().toUpperCase();
        v = v.replace("北", "N").replace("东", "E").replace("南", "S").replace("西", "W");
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

        if (map.containsKey(v)) return map.get(v);
        String[] keys = new String[]{"NNE","ENE","ESE","SSE","SSW","WSW","WNW","NNW","NE","SE","SW","NW","N","E","S","W"};
        for (String k : keys) {
            if (v.contains(k)) return map.get(k);
        }
        return null;
    }
}

