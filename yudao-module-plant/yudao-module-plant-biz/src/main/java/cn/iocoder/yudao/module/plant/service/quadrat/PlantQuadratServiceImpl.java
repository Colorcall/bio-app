package cn.iocoder.yudao.module.plant.service.quadrat;

import cn.hutool.core.util.StrUtil;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO;
import cn.iocoder.yudao.module.plant.dal.mysql.quadrat.PlantQuadratMapper;
import cn.iocoder.yudao.module.plant.service.site.PlantMonitorSiteService;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.plant.enums.ErrorCodeConstants.*;

/**
 * 植物样方 Service 实现类
 */
@Service
@Validated
public class PlantQuadratServiceImpl implements PlantQuadratService {

    private static final int QUADRAT_CODE_MAX_LENGTH = 50;

    @Resource
    private PlantQuadratMapper quadratMapper;
    
    @Resource
    private PlantMonitorSiteService siteService;

    @Override
    public Long createQuadrat(PlantQuadratCreateReqVO createReqVO) {
        // 校验编码在同一站点内的唯一性
        validateQuadratCodeUniqueInSite(createReqVO.getCode(), createReqVO.getSiteId(), null);
        // 校验监测点位存在
        validateSiteExists(createReqVO.getSiteId());

        // 插入
        PlantQuadratDO quadrat = new PlantQuadratDO();
        quadrat.setName(createReqVO.getName());
        quadrat.setCode(createReqVO.getCode());
        quadrat.setSiteId(createReqVO.getSiteId());
        quadrat.setType(createReqVO.getType());
        quadrat.setLength(createReqVO.getLength() != null ? BigDecimal.valueOf(createReqVO.getLength()) : null);
        quadrat.setWidth(createReqVO.getWidth() != null ? BigDecimal.valueOf(createReqVO.getWidth()) : null);
        quadrat.setArea(createReqVO.getArea() != null ? BigDecimal.valueOf(createReqVO.getArea()) : null);
        // 样方不再保存经纬度/海拔，坐标归属样地
        quadrat.setDescription(createReqVO.getDescription());
        quadratMapper.insert(quadrat);
        return quadrat.getId();
    }

    @Override
    public void updateQuadrat(@Valid PlantQuadratUpdateReqVO updateReqVO) {
        // 校验存在
        validateQuadratExists(updateReqVO.getId());
        // 校验在同一站点内编码唯一性（样方编码在同一样地内唯一，而非全局唯一）
        validateQuadratCodeUniqueInSite(updateReqVO.getCode(), updateReqVO.getSiteId(), updateReqVO.getId());
        // 校验监测点位存在
        validateSiteExists(updateReqVO.getSiteId());

        // 更新
        PlantQuadratDO updateObj = new PlantQuadratDO();
        updateObj.setId(updateReqVO.getId());
        updateObj.setName(updateReqVO.getName());
        updateObj.setCode(updateReqVO.getCode());
        updateObj.setSiteId(updateReqVO.getSiteId());
        updateObj.setType(updateReqVO.getType());
        updateObj.setLength(updateReqVO.getLength() != null ? BigDecimal.valueOf(updateReqVO.getLength()) : null);
        updateObj.setWidth(updateReqVO.getWidth() != null ? BigDecimal.valueOf(updateReqVO.getWidth()) : null);
        updateObj.setArea(updateReqVO.getArea() != null ? BigDecimal.valueOf(updateReqVO.getArea()) : null);
        // 样方不再保存经纬度/海拔，坐标归属样地
        updateObj.setDescription(updateReqVO.getDescription());
        quadratMapper.updateById(updateObj);
    }

    @Override
    public void deleteQuadrat(Long id) {
        // 校验存在
        validateQuadratExists(id);
        // TODO: 可以添加校验，例如是否被监测记录引用

        // 删除
        quadratMapper.deleteById(id);
    }

    private void validateQuadratExists(Long id) {
        if (quadratMapper.selectById(id) == null) {
            throw exception(PLANT_QUADRAT_NOT_EXISTS);
        }
    }
    
    private void validateSiteExists(Long siteId) {
        if (siteService.getSite(siteId) == null) {
            throw exception(PLANT_MONITOR_SITE_NOT_EXISTS);
        }
    }

    @Override
    public PlantQuadratDO getQuadrat(Long id) {
        return quadratMapper.selectById(id);
    }

    @Override
    public List<PlantQuadratDO> getQuadratList(Collection<Long> ids) {
        return quadratMapper.selectBatchIds(ids);
    }
    
    @Override
    public List<PlantQuadratDO> getQuadratListBySiteId(Long siteId) {
        return quadratMapper.selectListBySiteId(siteId);
    }

    @Override
    public PageResult<PlantQuadratDO> getQuadratPage(PlantQuadratPageReqVO pageReqVO) {
        return quadratMapper.selectPage(pageReqVO);
    }

    @Override
    public List<PlantQuadratDO> getQuadratList(PlantQuadratExportReqVO exportReqVO) {
        return quadratMapper.selectList(exportReqVO);
    }

    @Override
    public Map<String, String> getNextQuadratCode(String prefix, Integer type) {
        if (StrUtil.isBlank(prefix)) {
            throw ServiceExceptionUtil.invalidParamException("样方编号前缀不能为空");
        }
        if (type == null) {
            throw ServiceExceptionUtil.invalidParamException("监测类型不能为空");
        }
        String normalizedPrefix = prefix.trim();
        if (normalizedPrefix.length() >= QUADRAT_CODE_MAX_LENGTH) {
            throw ServiceExceptionUtil.invalidParamException("样方编号前缀过长");
        }

        List<PlantQuadratDO> quadrats = quadratMapper.selectListByCodePrefixAndType(normalizedPrefix, type);
        Pattern exactPattern = Pattern.compile("^" + Pattern.quote(normalizedPrefix) + "-(\\d{1,10})$");
        long maxSerial = 0L;
        int serialWidth = 2;
        for (PlantQuadratDO quadrat : quadrats) {
            if (quadrat == null || StrUtil.isBlank(quadrat.getCode())) {
                continue;
            }
            Matcher matcher = exactPattern.matcher(quadrat.getCode().trim());
            if (!matcher.matches()) {
                continue;
            }
            String serialText = matcher.group(1);
            try {
                long serialValue = Long.parseLong(serialText);
                if (serialValue > maxSerial) {
                    maxSerial = serialValue;
                    serialWidth = Math.max(2, serialText.length());
                }
            } catch (NumberFormatException ignored) {
            }
        }

        long nextSerial = maxSerial + 1;
        if (String.valueOf(nextSerial).length() > 10) {
            throw ServiceExceptionUtil.invalidParamException("样方编号序列号长度不能超过 10 位");
        }
        String serial = String.format("%0" + serialWidth + "d", nextSerial);
        String fullCode = normalizedPrefix + "-" + serial;
        if (fullCode.length() > QUADRAT_CODE_MAX_LENGTH) {
            throw ServiceExceptionUtil.invalidParamException("样方编号长度不能超过 50 位");
        }

        Map<String, String> result = new HashMap<>();
        result.put("prefix", normalizedPrefix);
        result.put("serial", serial);
        result.put("fullCode", fullCode);
        return result;
    }
    
    @Override
    public PlantQuadratDO getQuadratByCode(String code) {
        return quadratMapper.selectByCode(code);
    }
    
    @Override
    public PlantQuadratDO getQuadratByCode(String code, Long siteId) {
        return quadratMapper.selectByCodeAndSiteId(code, siteId);
    }
    
    @Override
    public void validateQuadratCodeUnique(String code, Long id) {
        // 检查是否存在相同编码的样方
        PlantQuadratDO quadrat = quadratMapper.selectByCode(code);
        if (quadrat == null) {
            return;
        }
        // 如果 id 为空，说明不用比较是否为相同 id
        if (id == null) {
            throw exception(PLANT_QUADRAT_CODE_DUPLICATE);
        }
        if (!quadrat.getId().equals(id)) {
            throw exception(PLANT_QUADRAT_CODE_DUPLICATE);
        }
    }
    
    /**
     * 校验样方编码在同一站点内的唯一性
     */
    private void validateQuadratCodeUniqueInSite(String code, Long siteId, Long id) {
        // 检查在同一站点内是否存在相同编码的样方
        PlantQuadratDO quadrat = quadratMapper.selectByCodeAndSiteId(code, siteId);
        if (quadrat == null) {
            return;
        }
        // 如果 id 为空，说明不用比较是否为相同 id
        if (id == null) {
            throw exception(PLANT_QUADRAT_CODE_DUPLICATE);
        }
        if (!quadrat.getId().equals(id)) {
            throw exception(PLANT_QUADRAT_CODE_DUPLICATE);
        }
    }
}
