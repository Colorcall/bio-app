package cn.iocoder.yudao.module.env.service.station;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationPageReqVO;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationSaveReqVO;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationImportVO;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationImportRespVO;
import cn.iocoder.yudao.module.env.convert.station.EnvironmentalMonitoringStationConvert;
import cn.iocoder.yudao.module.env.dal.dataobject.station.EnvironmentalMonitoringStationDO;
import cn.iocoder.yudao.module.env.dal.mysql.station.EnvironmentalMonitoringStationMapper;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.env.enums.ErrorCodeConstants.ENVIRONMENTAL_MONITORING_STATION_NOT_EXISTS;

/**
 * 环境监测站点 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class EnvironmentalMonitoringStationServiceImpl implements EnvironmentalMonitoringStationService {

    @Resource
    private EnvironmentalMonitoringStationMapper environmentalMonitoringStationMapper;

    @Override
    public Long createEnvironmentalMonitoringStation(EnvironmentalMonitoringStationSaveReqVO createReqVO) {
        // 插入
        EnvironmentalMonitoringStationDO environmentalMonitoringStation = EnvironmentalMonitoringStationConvert.INSTANCE.convert(createReqVO);
        environmentalMonitoringStationMapper.insert(environmentalMonitoringStation);
        // 返回
        return environmentalMonitoringStation.getId();
    }

    @Override
    public void updateEnvironmentalMonitoringStation(EnvironmentalMonitoringStationSaveReqVO updateReqVO) {
        // 校验存在
        validateEnvironmentalMonitoringStationExists(updateReqVO.getId());
        // 更新
        EnvironmentalMonitoringStationDO updateObj = EnvironmentalMonitoringStationConvert.INSTANCE.convert(updateReqVO);
        environmentalMonitoringStationMapper.updateById(updateObj);
    }

    @Override
    public void deleteEnvironmentalMonitoringStation(Long id) {
        // 校验存在
        validateEnvironmentalMonitoringStationExists(id);
        // 删除
        environmentalMonitoringStationMapper.deleteById(id);
    }

    @Override
    public void deleteEnvironmentalMonitoringStationBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        environmentalMonitoringStationMapper.deleteBatchIds(ids);
    }

    private void validateEnvironmentalMonitoringStationExists(Long id) {
        if (environmentalMonitoringStationMapper.selectById(id) == null) {
            throw exception(ENVIRONMENTAL_MONITORING_STATION_NOT_EXISTS);
        }
    }

    @Override
    public EnvironmentalMonitoringStationDO getEnvironmentalMonitoringStation(Long id) {
        return environmentalMonitoringStationMapper.selectById(id);
    }

    @Override
    public PageResult<EnvironmentalMonitoringStationDO> getEnvironmentalMonitoringStationPage(EnvironmentalMonitoringStationPageReqVO pageReqVO) {
        return environmentalMonitoringStationMapper.selectPage(pageReqVO);
    }

    @Override
    public List<EnvironmentalMonitoringStationDO> getEnvironmentalMonitoringStationList(EnvironmentalMonitoringStationPageReqVO exportReqVO) {
        return environmentalMonitoringStationMapper.selectList(exportReqVO);
    }

    @Override
    public EnvironmentalMonitoringStationImportRespVO importEnvironmentalMonitoringStationList(List<EnvironmentalMonitoringStationImportVO> list, Boolean updateSupport) {
        int createCount = 0;
        int updateCount = 0;
        int failureCount = 0;
        List<String> warnings = new ArrayList<>();

        if (list == null || list.isEmpty()) {
            EnvironmentalMonitoringStationImportRespVO resp = new EnvironmentalMonitoringStationImportRespVO();
            resp.setCreateCount(0);
            resp.setUpdateCount(0);
            resp.setFailureCount(0);
            resp.setWarnings(warnings);
            return resp;
        }

        for (int i = 0; i < list.size(); i++) {
            EnvironmentalMonitoringStationImportVO vo = list.get(i);
            // 规整空格与特殊空白符，并做空值判断
            String name = normalize(vo == null ? null : vo.getName());
            String stationType = normalize(vo == null ? null : vo.getStationType());
            if (isBlank(name) || isBlank(stationType)) {
                failureCount++;
                String rawName = vo == null ? null : String.valueOf(vo.getName());
                String rawType = vo == null ? null : String.valueOf(vo.getStationType());
                warnings.add("第" + (i + 1) + "行名称或监测类型为空，已跳过" +
                        "（读取值：name='" + safePreview(rawName) + "', type='" + safePreview(rawType) + "'）");
                continue;
            }
            // 同义纠正（如：水质检测 -> 水质监测）
            stationType = normalizeStationTypeAlias(stationType);

            EnvironmentalMonitoringStationDO existed = environmentalMonitoringStationMapper.selectByNameAndType(name, stationType);
            if (existed == null) {
                EnvironmentalMonitoringStationDO create = new EnvironmentalMonitoringStationDO();
                create.setName(name);
                create.setStationType(stationType);
                create.setLocation(normalize(vo.getLocation()));
                create.setMaintenanceFrequency(vo.getMaintenanceFrequency());
                create.setUsageDate(vo.getUsageDate());
                create.setAttachment(normalize(vo.getAttachment()));
                create.setLongitude(vo.getLongitude());
                create.setLatitude(vo.getLatitude());
                create.setStatus(vo.getStatus());
                create.setRemark(normalize(vo.getRemark()));
                environmentalMonitoringStationMapper.insert(create);
                createCount++;
            } else {
                if (Boolean.TRUE.equals(updateSupport)) {
                    EnvironmentalMonitoringStationDO update = new EnvironmentalMonitoringStationDO();
                    update.setId(existed.getId());
                    update.setName(name);
                    update.setStationType(stationType);
                    update.setLocation(normalize(vo.getLocation()));
                    update.setMaintenanceFrequency(vo.getMaintenanceFrequency());
                    update.setUsageDate(vo.getUsageDate());
                    update.setAttachment(normalize(vo.getAttachment()));
                    update.setLongitude(vo.getLongitude());
                    update.setLatitude(vo.getLatitude());
                    update.setStatus(vo.getStatus());
                    update.setRemark(normalize(vo.getRemark()));
                    environmentalMonitoringStationMapper.updateById(update);
                    updateCount++;
                } else {
                    warnings.add("已存在未更新：" + name + "-" + stationType);
                }
            }
        }

        EnvironmentalMonitoringStationImportRespVO resp = new EnvironmentalMonitoringStationImportRespVO();
        resp.setCreateCount(createCount);
        resp.setUpdateCount(updateCount);
        resp.setFailureCount(failureCount);
        resp.setWarnings(warnings);
        return resp;
    }

    private static String normalize(String s) {
        if (s == null) return null;
        // 替换常见的非可见空白为普通空格，然后 trim
        String v = s.replace('\u00A0', ' ') // NBSP
                .replace('\u2007', ' ') // figure space
                .replace('\u2009', ' ') // thin space
                .replace('\u3000', ' '); // 全角空格
        v = v.trim();
        // 将形如 "—"、"-" 等误填的横线视为空
        if ("-".equals(v) || "—".equals(v) || "——".equals(v)) return "";
        return v;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String safePreview(String v) {
        if (v == null) return "null";
        String s = normalize(v);
        if (s.length() > 30) s = s.substring(0, 30) + "...";
        return s + "|len=" + (v == null ? 0 : v.length());
    }

    private static String normalizeStationTypeAlias(String type) {
        if (type == null) return null;
        String t = normalize(type);
        if ("水质检测".equals(t)) return "水质监测";
        return t;
    }

}
