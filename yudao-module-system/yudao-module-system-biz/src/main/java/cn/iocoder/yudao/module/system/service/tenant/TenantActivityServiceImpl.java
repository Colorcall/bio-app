package cn.iocoder.yudao.module.system.service.tenant;

import cn.iocoder.yudao.framework.tenant.core.aop.TenantIgnore;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.system.controller.admin.tenant.vo.activity.TenantActivityRespVO;
import cn.iocoder.yudao.module.system.dal.dataobject.tenant.TenantDO;
import cn.iocoder.yudao.module.system.dal.mysql.tenant.TenantMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 租户活动看板 Service 实现类
 * <p>
 * 使用 JdbcTemplate 直接查询各业务模块的数据库表，
 * 避免引入跨模块的 Spring Bean 依赖。
 * 所有查询都基于 tenant_id 字段进行隔离。
 */
@Service
@Validated
@Slf4j
public class TenantActivityServiceImpl implements TenantActivityService {

    // 系统租户ID（超管），不统计在内
    private static final Long SYSTEM_TENANT_ID = 1L;

    @Resource
    private TenantMapper tenantMapper;

    @Resource
    private JdbcTemplate jdbcTemplate;

    @Override
    @TenantIgnore
    public List<TenantActivityRespVO> getTenantActivityList() {
        // 1. 获取所有非系统租户（@TenantIgnore 绕过多租户拦截器，让系统管理员能看到所有租户）
        List<TenantDO> tenants = tenantMapper.selectList(null);
        tenants = tenants.stream()
                .filter(t -> !SYSTEM_TENANT_ID.equals(t.getId()))
                .collect(Collectors.toList());

        // 2. 依次查询每个租户的汇总统计
        List<TenantActivityRespVO> result = new ArrayList<>();
        for (TenantDO tenant : tenants) {
            TenantActivityRespVO vo = buildSummary(tenant);
            result.add(vo);
        }

        // 3. 按最近活动时间倒序排列
        result.sort(Comparator.comparing(
                TenantActivityRespVO::getLastActiveTime,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));
        return result;
    }
 
    @Override
    public TenantActivityRespVO getMyTenantActivity() {
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId == null) {
            return null;
        }
        return getTenantActivityDetail(tenantId);
    }
 
    @Override
    @TenantIgnore
    public TenantActivityRespVO getTenantActivityDetail(Long tenantId) {
        TenantDO tenant = tenantMapper.selectById(tenantId);
        if (tenant == null) {
            return null;
        }
        TenantActivityRespVO vo = buildSummary(tenant);
        // 查询最近 10 条活动记录
        vo.setRecentActivities(buildRecentActivities(tenantId));
        return vo;
    }

    // ==================== 私有方法 ====================

    /**
     * 构建租户汇总统计
     */
    private TenantActivityRespVO buildSummary(TenantDO tenant) {
        Long tenantId = tenant.getId();

        long plantCount = safeCount("SELECT COUNT(*) FROM bio_plants WHERE tenant_id = ? AND deleted = 0", tenantId);
        long animalCount = safeCount("SELECT COUNT(*) FROM bio_animals WHERE tenant_id = ? AND deleted = 0", tenantId);
        long fungiCount = safeCount("SELECT COUNT(*) FROM bio_fungi WHERE tenant_id = ? AND deleted = 0", tenantId);
        long mediaCount = safeCount("SELECT COUNT(*) FROM bio_images WHERE tenant_id = ?", tenantId);
        long plantSiteCount = safeCount("SELECT COUNT(*) FROM plant_monitor_site WHERE tenant_id = ? AND deleted = 0", tenantId);
        long plantMonitorCount = safeCount("SELECT COUNT(*) FROM plant_monitor_record WHERE tenant_id = ? AND deleted = 0", tenantId);
        long animalMonitorCount = safeCount("SELECT COUNT(*) FROM monitor_record_main WHERE tenant_id = ? AND deleted = 0", tenantId)
                + safeCount("SELECT COUNT(*) FROM bird_observation_event WHERE tenant_id = ? AND deleted = 0", tenantId)
                + safeCount("SELECT COUNT(*) FROM amphib_survey_event WHERE tenant_id = ? AND deleted = 0", tenantId)
                + safeCount("SELECT COUNT(*) FROM reptile_survey_event WHERE tenant_id = ? AND deleted = 0", tenantId)
                + safeCount("SELECT COUNT(*) FROM fish_survey_event WHERE tenant_id = ? AND deleted = 0", tenantId);

        long roleCount = safeCount("SELECT COUNT(*) FROM system_role WHERE tenant_id = ? AND deleted = 0", tenantId);
        long userCount = safeCount("SELECT COUNT(*) FROM system_users WHERE tenant_id = ? AND deleted = 0", tenantId);

        // 最近7天新增
        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
        long recentSpecies = safeCount(
                "SELECT COUNT(*) FROM bio_plants WHERE tenant_id = ? AND deleted = 0 AND create_time >= ?", tenantId, sevenDaysAgo)
                + safeCount("SELECT COUNT(*) FROM bio_animals WHERE tenant_id = ? AND deleted = 0 AND create_time >= ?", tenantId, sevenDaysAgo)
                + safeCount("SELECT COUNT(*) FROM bio_fungi WHERE tenant_id = ? AND deleted = 0 AND create_time >= ?", tenantId, sevenDaysAgo);

        long recentMonitor = safeCount(
                "SELECT COUNT(*) FROM plant_monitor_record WHERE tenant_id = ? AND deleted = 0 AND create_time >= ?", tenantId, sevenDaysAgo)
                + safeCount("SELECT COUNT(*) FROM monitor_record_main WHERE tenant_id = ? AND deleted = 0 AND create_time >= ?", tenantId, sevenDaysAgo)
                + safeCount("SELECT COUNT(*) FROM bird_observation_event WHERE tenant_id = ? AND deleted = 0 AND create_time >= ?", tenantId, sevenDaysAgo);

        // 最近一次操作时间（取各表最新create_time / update_time的最大值）
        LocalDateTime lastActive = getLastActiveTime(tenantId);

        return TenantActivityRespVO.builder()
                .tenantId(tenantId)
                .tenantName(tenant.getName())
                .contactName(tenant.getContactName())
                .status(tenant.getStatus())
                .plantCount(plantCount)
                .animalCount(animalCount)
                .fungiCount(fungiCount)
                .mediaCount(mediaCount)
                .plantSiteCount(plantSiteCount)
                .plantMonitorCount(plantMonitorCount)
                .animalMonitorCount(animalMonitorCount)
                .recentSpeciesAdded(recentSpecies)
                .recentMonitorAdded(recentMonitor)
                .roleCount(roleCount)
                .userCount(userCount)
                .lastActiveTime(lastActive)
                .recentActivities(new ArrayList<>())
                .build();
    }

    /**
     * 构建最近 10 条活动记录（跨多表合并排序）
     */
    private List<TenantActivityRespVO.ActivityItem> buildRecentActivities(Long tenantId) {
        List<TenantActivityRespVO.ActivityItem> activities = new ArrayList<>();

        // 植物物种
        activities.addAll(queryActivities(
                "SELECT chinese_name as name, create_time, creator FROM bio_plants WHERE tenant_id = ? AND deleted = 0 ORDER BY create_time DESC LIMIT 5",
                "species_plant", "新增植物物种", tenantId));

        // 动物物种
        activities.addAll(queryActivities(
                "SELECT chinese_name as name, create_time, creator FROM bio_animals WHERE tenant_id = ? AND deleted = 0 ORDER BY create_time DESC LIMIT 5",
                "species_animal", "新增动物物种", tenantId));

        // 真菌物种
        activities.addAll(queryActivities(
                "SELECT chinese_name as name, create_time, creator FROM bio_fungi WHERE tenant_id = ? AND deleted = 0 ORDER BY create_time DESC LIMIT 5",
                "species_fungi", "新增真菌物种", tenantId));

        // 植物监测样地
        activities.addAll(queryActivities(
                "SELECT name, create_time, creator FROM plant_monitor_site WHERE tenant_id = ? AND deleted = 0 ORDER BY create_time DESC LIMIT 5",
                "site", "新建植物样地", tenantId));
 
        // 植物监测记录
        activities.addAll(queryActivities(
                "SELECT place_name as name, create_time, creator FROM plant_monitor_record WHERE tenant_id = ? AND deleted = 0 ORDER BY create_time DESC LIMIT 5",
                "monitor_plant", "植物监测记录", tenantId));
 
        // 兽类监测
        activities.addAll(queryActivities(
                "SELECT record_code as name, create_time, creator FROM monitor_record_main WHERE tenant_id = ? AND deleted = 0 ORDER BY create_time DESC LIMIT 3",
                "monitor_animal", "新增兽类监测", tenantId));
 
        // 鸟类监测
        activities.addAll(queryActivities(
                "SELECT location_name as name, create_time, creator FROM bird_observation_event WHERE tenant_id = ? AND deleted = 0 ORDER BY create_time DESC LIMIT 3",
                "monitor_animal", "新增鸟类监测", tenantId));
 
        // 生物图片
        activities.addAll(queryActivities(
                "SELECT title as name, upload_date as create_time, photographer as creator FROM bio_images WHERE tenant_id = ? ORDER BY upload_date DESC LIMIT 5",
                "image", "上传图片", tenantId));

        // 系统角色
        activities.addAll(queryActivities(
                "SELECT name, create_time, creator FROM system_role WHERE tenant_id = ? AND deleted = 0 ORDER BY create_time DESC LIMIT 3",
                "role", "新增角色", tenantId));

        // 系统用户
        activities.addAll(queryActivities(
                "SELECT nickname as name, create_time, creator FROM system_users WHERE tenant_id = ? AND deleted = 0 ORDER BY create_time DESC LIMIT 3",
                "user", "新增用户", tenantId));

        // 更多通用操作（从操作日志获取）
        activities.addAll(queryActivities(
                "SELECT sub_type as name, create_time, creator FROM system_operate_log WHERE tenant_id = ? AND deleted = 0 ORDER BY create_time DESC LIMIT 10",
                "operate_log", "系统操作", tenantId));

        // 按时间倒序，取最新10条
        activities.sort(Comparator.comparing(
                TenantActivityRespVO.ActivityItem::getCreateTime,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));

        return activities.stream().limit(10).collect(Collectors.toList());
    }

    /**
     * 执行查询并封装为 ActivityItem 列表
     */
    @SuppressWarnings("all")
    private List<TenantActivityRespVO.ActivityItem> queryActivities(String sql, String type, String typeLabel, Long tenantId) {
        List<TenantActivityRespVO.ActivityItem> list = new ArrayList<>();
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, tenantId);
            for (Map<String, Object> row : rows) {
                String name = row.get("name") != null ? row.get("name").toString() : "";
                LocalDateTime createTime = null;
                Object ct = row.get("create_time");
                if (ct instanceof java.sql.Timestamp) {
                    createTime = ((java.sql.Timestamp) ct).toLocalDateTime();
                } else if (ct instanceof LocalDateTime) {
                    createTime = (LocalDateTime) ct;
                }
                String creator = row.get("creator") != null ? row.get("creator").toString() : "";

                list.add(TenantActivityRespVO.ActivityItem.builder()
                        .type(type)
                        .typeLabel(typeLabel)
                        .name(name)
                        .createTime(createTime)
                        .creator(creator)
                        .build());
            }
        } catch (Exception e) {
            log.debug("[queryActivities] 查询表失败（表可能不存在），sql={}, error={}", sql, e.getMessage());
        }
        return list;
    }

    /**
     * 安全计数（表不存在则返回0）
     */
    private long safeCount(String sql, Object... args) {
        try {
            Long count = jdbcTemplate.queryForObject(sql, Long.class, args);
            return count != null ? count : 0L;
        } catch (Exception e) {
            log.debug("[safeCount] 查询失败（表可能不存在），sql={}, error={}", sql, e.getMessage());
            return 0L;
        }
    }

    /**
     * 获取租户最后一次活跃时间（各业务表 create_time 最大值）
     */
    private LocalDateTime getLastActiveTime(Long tenantId) {
        String[] tables = {
                "bio_plants", "bio_animals", "bio_fungi", "bio_images",
                "plant_monitor_record", "plant_monitor_site",
                "monitor_record_main", "bird_observation_event",
                "system_role", "system_users", "system_operate_log"
        };
        LocalDateTime latest = null;
        for (String table : tables) {
            try {
                String timeField = table.equals("bio_images") ? "upload_date" : "create_time";
                String sql = "SELECT MAX(" + timeField + ") FROM " + table + " WHERE tenant_id = ?";
                if (!table.equals("bio_images") && !table.equals("system_operate_log")) {
                    sql += " AND deleted = 0";
                }
                Object result = jdbcTemplate.queryForObject(sql, Object.class, tenantId);
                LocalDateTime t = null;
                if (result instanceof java.sql.Timestamp) {
                    t = ((java.sql.Timestamp) result).toLocalDateTime();
                } else if (result instanceof LocalDateTime) {
                    t = (LocalDateTime) result;
                }
                if (t != null && (latest == null || t.isAfter(latest))) {
                    latest = t;
                }
            } catch (Exception e) {
                log.debug("[getLastActiveTime] 查询表失败 table={}", table);
            }
        }
        return latest;
    }
}
