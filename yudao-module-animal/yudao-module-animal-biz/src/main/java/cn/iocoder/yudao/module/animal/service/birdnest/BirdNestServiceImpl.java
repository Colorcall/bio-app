package cn.iocoder.yudao.module.animal.service.birdnest;

import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import java.util.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import cn.iocoder.yudao.module.animal.controller.admin.birdnest.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdnest.BirdNestDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.animal.dal.mysql.birdnest.BirdNestMapper;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.animal.enums.ErrorCodeConstants_birdnest.*;

/**
 * 鸟巢监测统计 Service 实现类
 *
 * @author Antigravity
 */
@Service
@Validated
public class BirdNestServiceImpl implements BirdNestService {

    @Resource
    private BirdNestMapper birdNestMapper;

    @Resource
    private cn.iocoder.yudao.module.animal.dal.mysql.nest.NestMapper nestMapper;

    @Resource
    private cn.iocoder.yudao.module.animal.dal.mysql.nestrecord.NestRecordMapper nestRecordMapper;

    @Override
    public Long createBirdNest(BirdNestSaveReqVO createReqVO) {
        throw new IllegalStateException("鸟巢监测统计由单巢调查记录自动汇总，不能手工新增");
    }

    @Override
    public void updateBirdNest(BirdNestSaveReqVO updateReqVO) {
        throw new IllegalStateException("鸟巢监测统计由单巢调查记录自动汇总，不能手工修改");
    }

    private void calculateRates(BirdNestSaveReqVO vo) {
        // 1. 初始营巢率
        if (vo.getTotalNests() != null && vo.getActiveNests() != null && vo.getTotalNests() > 0) {
            vo.setNestingRate(BigDecimal.valueOf(vo.getActiveNests())
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(vo.getTotalNests()), 2, RoundingMode.HALF_UP));
        }

        // 2. 巢均幼鸟
        if (vo.getChickCount() != null && vo.getActiveNests() != null && vo.getActiveNests() > 0) {
            vo.setAvgChicksPerNest(BigDecimal.valueOf(vo.getChickCount())
                    .divide(BigDecimal.valueOf(vo.getActiveNests()), 1, RoundingMode.HALF_UP));
        }

        // 3. 累计数据
        int totalCumuNests = (vo.getTotalNests() != null ? vo.getTotalNests() : 0) + (vo.getWinterSupplement() != null ? vo.getWinterSupplement() : 0);
        int totalCumuActive = (vo.getActiveNests() != null ? vo.getActiveNests() : 0) + (vo.getWinterActiveNests() != null ? vo.getWinterActiveNests() : 0);
        
        vo.setTotalCumulativeNests(totalCumuNests);
        vo.setTotalCumulativeActive(totalCumuActive);

        // 4. 总营巢率
        if (totalCumuNests > 0) {
            vo.setTotalNestingRate(BigDecimal.valueOf(totalCumuActive)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(totalCumuNests), 2, RoundingMode.HALF_UP));
        }
    }

    @Override
    public void deleteBirdNest(Long id) {
        throw new IllegalStateException("鸟巢监测统计由单巢调查记录自动汇总，不能手工删除");
    }

    private void validateBirdNestExists(Long id) {
        if (birdNestMapper.selectById(id) == null) {
            throw exception(BIRD_NEST_NOT_EXISTS);
        }
    }

    @Override
    public BirdNestDO getBirdNest(Long id) {
        return birdNestMapper.selectById(id);
    }

    @Override
    public PageResult<BirdNestDO> getBirdNestPage(BirdNestPageReqVO pageReqVO) {
        return birdNestMapper.selectPage(pageReqVO);
    }

    @Override
    public List<BirdNestDO> getBirdNestList(BirdNestPageReqVO pageReqVO) {
        return birdNestMapper.selectList(new cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX<BirdNestDO>()
                .likeIfPresent(BirdNestDO::getLocation, pageReqVO.getLocation())
                .eqIfPresent(BirdNestDO::getMonitorYear, pageReqVO.getMonitorYear()));
    }

    @Override
    public void refreshStatistics(String location, Integer monitorYear) {
        if (location == null || monitorYear == null) {
            return;
        }
        // 1. 该地点所有鸟巢档案
        List<cn.iocoder.yudao.module.animal.dal.dataobject.nest.NestDO> nests = nestMapper.selectListByLocation(location);
        List<Long> nestIds = new ArrayList<>();
        for (cn.iocoder.yudao.module.animal.dal.dataobject.nest.NestDO nest : nests) {
            nestIds.add(nest.getId());
        }
        // 2. 该年度的监测记录
        List<cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord.NestRecordDO> records =
                nestRecordMapper.selectListByNestIdsAndYear(nestIds, monitorYear);

        // 3. 每个巢、每个季节只取最新记录，复查不会重复累计。
        Map<String, cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord.NestRecordDO> latest = new HashMap<>();
        for (cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord.NestRecordDO record : records) {
            String season = "winter".equals(record.getSeason()) ? "winter" : "breeding";
            String key = record.getNestId() + ":" + season;
            cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord.NestRecordDO previous = latest.get(key);
            if (previous == null || isLaterRecord(record, previous)) {
                latest.put(key, record);
            }
        }
        Map<Long, cn.iocoder.yudao.module.animal.dal.dataobject.nest.NestDO> nestMap = new HashMap<>();
        for (cn.iocoder.yudao.module.animal.dal.dataobject.nest.NestDO nest : nests) {
            nestMap.put(nest.getId(), nest);
        }
        Set<Long> breedingNestIds = new HashSet<>();
        Set<Long> winterNewNestIds = new HashSet<>();
        int activeNests = 0;
        int chickCount = 0;
        int winterActiveNests = 0;
        for (cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord.NestRecordDO r : latest.values()) {
            boolean isWinter = "winter".equals(r.getSeason());
            if (isWinter) {
                cn.iocoder.yudao.module.animal.dal.dataobject.nest.NestDO nest = nestMap.get(r.getNestId());
                boolean isNewWinterNest = !latest.containsKey(r.getNestId() + ":breeding")
                        && nest != null && Objects.equals(nest.getFirstFoundYear(), monitorYear);
                if (isNewWinterNest) {
                    winterNewNestIds.add(r.getNestId());
                }
                if (isNewWinterNest && Boolean.TRUE.equals(r.getIsOccupied())) {
                    winterActiveNests++;
                }
            } else {
                // 繁殖季（默认 breeding 或 null）
                breedingNestIds.add(r.getNestId());
                if (Boolean.TRUE.equals(r.getIsOccupied())) {
                    activeNests++;
                }
                if (r.getChickCount() != null) {
                    chickCount += r.getChickCount();
                }
            }
        }
        int totalNests = breedingNestIds.size();
        int winterSupplement = winterNewNestIds.size();

        // 4. upsert 年度地点汇总
        BirdNestDO summary = birdNestMapper.selectByLocationAndYear(location, monitorYear);
        boolean isNew = summary == null;
        if (isNew) {
            // 无任何监测记录则不创建空汇总行
            if (totalNests == 0 && winterSupplement == 0) {
                return;
            }
            summary = new BirdNestDO();
            summary.setLocation(location);
            summary.setMonitorYear(monitorYear);
        }
        summary.setTotalNests(totalNests);
        summary.setActiveNests(activeNests);
        summary.setChickCount(chickCount);
        // 冬季字段由单巢冬季记录自动聚合（不再手填）
        summary.setWinterSupplement(winterSupplement);
        summary.setWinterActiveNests(winterActiveNests);
        // 营巢率
        summary.setNestingRate(totalNests > 0
                ? BigDecimal.valueOf(activeNests).multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(totalNests), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        // 巢均幼鸟
        summary.setAvgChicksPerNest(activeNests > 0
                ? BigDecimal.valueOf(chickCount).divide(BigDecimal.valueOf(activeNests), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        // 累计 = 繁殖季 + 冬季
        int cumuNests = totalNests + winterSupplement;
        int cumuActive = activeNests + winterActiveNests;
        summary.setTotalCumulativeNests(cumuNests);
        summary.setTotalCumulativeActive(cumuActive);
        summary.setTotalNestingRate(cumuNests > 0
                ? BigDecimal.valueOf(cumuActive).multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(cumuNests), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        if (isNew) {
            birdNestMapper.insert(summary);
        } else {
            birdNestMapper.updateById(summary);
        }
    }

    private boolean isLaterRecord(
            cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord.NestRecordDO candidate,
            cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord.NestRecordDO current) {
        if (candidate.getMonitorDate() != null && current.getMonitorDate() != null) {
            int compare = candidate.getMonitorDate().compareTo(current.getMonitorDate());
            if (compare != 0) {
                return compare > 0;
            }
        } else if (candidate.getMonitorDate() != null) {
            return true;
        } else if (current.getMonitorDate() != null) {
            return false;
        }
        return candidate.getId() != null && (current.getId() == null || candidate.getId() > current.getId());
    }
}
