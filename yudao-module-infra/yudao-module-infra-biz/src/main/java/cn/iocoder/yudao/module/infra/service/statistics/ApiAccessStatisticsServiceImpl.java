package cn.iocoder.yudao.module.infra.service.statistics;

import cn.iocoder.yudao.module.infra.controller.admin.statistics.vo.ApiAccessSummaryRespVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.logger.ApiAccessLogDO;
import cn.iocoder.yudao.module.infra.dal.mysql.logger.ApiAccessLogMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * API访问统计 Service 实现类
 */
@Service
@Validated
@Slf4j
public class ApiAccessStatisticsServiceImpl implements ApiAccessStatisticsService {

    // 模块映射
    private static final Map<String, String> MODULE_NAMES = new LinkedHashMap<>();
    static {
        MODULE_NAMES.put("bio", "生物多样性");
        MODULE_NAMES.put("plant", "植物监测");
        MODULE_NAMES.put("webgis", "WebGIS");
        MODULE_NAMES.put("system", "系统管理");
        MODULE_NAMES.put("infra", "基础设施");
        MODULE_NAMES.put("other", "其他");
    }

    // 星期映射
    private static final Map<DayOfWeek, String> DAY_NAMES = new LinkedHashMap<>();
    static {
        DAY_NAMES.put(DayOfWeek.MONDAY, "周一");
        DAY_NAMES.put(DayOfWeek.TUESDAY, "周二");
        DAY_NAMES.put(DayOfWeek.WEDNESDAY, "周三");
        DAY_NAMES.put(DayOfWeek.THURSDAY, "周四");
        DAY_NAMES.put(DayOfWeek.FRIDAY, "周五");
        DAY_NAMES.put(DayOfWeek.SATURDAY, "周六");
        DAY_NAMES.put(DayOfWeek.SUNDAY, "周日");
    }

    @Resource
    private ApiAccessLogMapper apiAccessLogMapper;

    @Override
    public ApiAccessSummaryRespVO getAccessSummary(Integer days) {
        if (days == null || days <= 0) {
            days = 7;
        }

        // 查询最近N天的访问日志
        LocalDateTime startTime = LocalDateTime.now().minusDays(days);
        List<ApiAccessLogDO> logs = apiAccessLogMapper.selectList(
                new LambdaQueryWrapper<ApiAccessLogDO>()
                        .ge(ApiAccessLogDO::getBeginTime, startTime)
        );

        // 按模块统计
        Map<String, Long> moduleCount = new HashMap<>();
        for (String module : MODULE_NAMES.keySet()) {
            moduleCount.put(module, 0L);
        }

        // 按星期统计
        Map<DayOfWeek, Long> dayCount = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            dayCount.put(day, 0L);
        }

        // 遍历日志进行统计
        for (ApiAccessLogDO log : logs) {
            // 模块统计
            String module = extractModule(log.getRequestUrl());
            moduleCount.merge(module, 1L, Long::sum);

            // 星期统计
            if (log.getBeginTime() != null) {
                DayOfWeek day = log.getBeginTime().getDayOfWeek();
                dayCount.merge(day, 1L, Long::sum);
            }
        }

        // 构建模块统计结果
        List<ApiAccessSummaryRespVO.ModuleAccessItem> byModule = moduleCount.entrySet().stream()
                .map(e -> ApiAccessSummaryRespVO.ModuleAccessItem.builder()
                        .module(e.getKey())
                        .moduleName(MODULE_NAMES.getOrDefault(e.getKey(), e.getKey()))
                        .count(e.getValue())
                        .build())
                .sorted((a, b) -> Long.compare(b.getCount(), a.getCount()))
                .collect(Collectors.toList());

        // 构建星期统计结果
        List<ApiAccessSummaryRespVO.DayAccessItem> byDay = Arrays.stream(DayOfWeek.values())
                .map(day -> ApiAccessSummaryRespVO.DayAccessItem.builder()
                        .day(day.name())
                        .dayName(DAY_NAMES.get(day))
                        .count(dayCount.get(day))
                        .build())
                .collect(Collectors.toList());

        return ApiAccessSummaryRespVO.builder()
                .byModule(byModule)
                .byDay(byDay)
                .totalCount((long) logs.size())
                .build();
    }

    /**
     * 从URL中提取模块名
     */
    private String extractModule(String requestUrl) {
        if (requestUrl == null || requestUrl.isEmpty()) {
            return "other";
        }

        // 移除前缀 /admin-api/ 或 /app-api/
        String path = requestUrl;
        if (path.startsWith("/admin-api/")) {
            path = path.substring("/admin-api/".length());
        } else if (path.startsWith("/app-api/")) {
            path = path.substring("/app-api/".length());
        } else if (path.startsWith("/")) {
            path = path.substring(1);
        }

        // 获取第一级路径作为模块名
        int slashIndex = path.indexOf('/');
        String module = slashIndex > 0 ? path.substring(0, slashIndex) : path;

        // 映射到已知模块
        if (MODULE_NAMES.containsKey(module)) {
            return module;
        }
        return "other";
    }

}
