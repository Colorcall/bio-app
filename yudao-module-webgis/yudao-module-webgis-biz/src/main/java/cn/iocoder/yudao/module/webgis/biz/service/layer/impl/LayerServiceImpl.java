package cn.iocoder.yudao.module.webgis.biz.service.layer.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerCreateReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerImportExcelVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerImportRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerPageReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerUpdateReqVO;
import cn.iocoder.yudao.module.webgis.biz.convert.layer.LayerConvert;
import cn.iocoder.yudao.module.webgis.biz.dal.dataobject.layer.LayerDO;
import cn.iocoder.yudao.module.webgis.biz.dal.mysql.layer.LayerMapper;
import cn.iocoder.yudao.module.webgis.biz.service.layer.LayerService;
import cn.iocoder.yudao.module.webgis.biz.service.datasource.DatasourceService;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.DatasourceRespVO;
import cn.iocoder.yudao.module.webgis.biz.util.GeoServerCapabilitiesParser;
import cn.iocoder.yudao.module.webgis.biz.util.GeoServerCapabilitiesParser.TimeDimension;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import static cn.iocoder.yudao.module.webgis.biz.framework.cache.WebGISCacheConstants.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.webgis.api.enums.ErrorCodeConstants.LAYER_IMPORT_LIST_IS_EMPTY;
import static cn.iocoder.yudao.module.webgis.api.enums.ErrorCodeConstants.LAYER_NAME_DUPLICATE;
import static cn.iocoder.yudao.module.webgis.api.enums.ErrorCodeConstants.LAYER_NOT_EXISTS;

/**
 * 图层 Service 实现类
 *
 * @author Cascade
 */
@Service
@Validated
@Slf4j
public class LayerServiceImpl implements LayerService {

    @Resource
    private LayerMapper layerMapper;

    @Resource
    private DatasourceService datasourceService;

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    @CacheEvict(value = LAYER_LIST, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId()")
    public Long createLayer(LayerCreateReqVO createReqVO) {
        // 校验同名图层
        validateLayerNameUnique(null, createReqVO.getName());
        
        // 插入
        LayerDO layer = LayerConvert.INSTANCE.convert(createReqVO);
        // 默认可见
        if (layer.getVisible() == null) {
            layer.setVisible(true);
        }
        // 默认顺序为0
        if (layer.getOrder() == null) {
            layer.setOrder(0);
        }
        layerMapper.insert(layer);
        log.debug("[createLayer] Created layer id={}, evicted list cache for tenant={}", 
                layer.getId(), TenantContextHolder.getTenantId());
        // 返回
        return layer.getId();
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = LAYER_BY_ID, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId() + ':' + #updateReqVO.id"),
            @CacheEvict(value = LAYER_BY_NAME, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId() + ':' + #updateReqVO.name"),
            @CacheEvict(value = LAYER_LIST, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId()")
    })
    public void updateLayer(LayerUpdateReqVO updateReqVO) {
        // 校验存在
        validateLayerExists(updateReqVO.getId());
        // 校验同名图层
        validateLayerNameUnique(updateReqVO.getId(), updateReqVO.getName());
        
        // 更新
        LayerDO updateObj = LayerConvert.INSTANCE.convert(updateReqVO);
        layerMapper.updateById(updateObj);
        log.debug("[updateLayer] Updated layer id={}, evicted caches for tenant={}", 
                updateReqVO.getId(), TenantContextHolder.getTenantId());
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = LAYER_BY_ID, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId() + ':' + #id"),
            @CacheEvict(value = LAYER_LIST, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId()")
    })
    public void deleteLayer(Long id) {
        // 校验存在
        validateLayerExists(id);
        // 删除
        layerMapper.deleteById(id);
        log.debug("[deleteLayer] Deleted layer id={}, evicted caches for tenant={}", 
                id, TenantContextHolder.getTenantId());
    }

    private void validateLayerExists(Long id) {
        if (layerMapper.selectById(id) == null) {
            throw exception(LAYER_NOT_EXISTS);
        }
    }
    
    private void validateLayerNameUnique(Long id, String name) {
        // 查询图层
        LayerDO layer = layerMapper.selectOne(LayerDO::getName, name);
        if (layer == null) {
            return;
        }
        // 如果 id 为空，说明不用比较是否为相同 id
        if (id == null) {
            throw exception(LAYER_NAME_DUPLICATE);
        }
        if (!layer.getId().equals(id)) {
            throw exception(LAYER_NAME_DUPLICATE);
        }
    }

    @Override
    @Cacheable(value = LAYER_BY_ID, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId() + ':' + #id", unless = "#result == null")
    public LayerRespVO getLayer(Long id) {
        log.debug("[getLayer] Cache miss, loading layer id={} from DB", id);
        LayerDO layer = layerMapper.selectById(id);
        return LayerConvert.INSTANCE.convert(layer);
    }

    @Override
    public PageResult<LayerRespVO> getLayerPage(LayerPageReqVO pageReqVO) {
        PageResult<LayerDO> pageResult = layerMapper.selectPage(pageReqVO);
        return LayerConvert.INSTANCE.convertPage(pageResult);
    }

    @Override
    @Cacheable(value = LAYER_LIST, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId()", unless = "#result == null || #result.isEmpty()")
    public List<LayerRespVO> getLayerList() {
        log.debug("[getLayerList] Cache miss, loading layer list from DB for tenant={}", TenantContextHolder.getTenantId());
        List<LayerDO> list = layerMapper.selectList();
        // 按照order升序排序
        list.sort((o1, o2) -> {
            if (o1.getOrder() == null) {
                return -1;
            }
            if (o2.getOrder() == null) {
                return 1;
            }
            return o1.getOrder().compareTo(o2.getOrder());
        });
        return LayerConvert.INSTANCE.convertList(list);
    }

    @Override
    @Cacheable(value = LAYER_BY_NAME, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId() + ':' + #name", unless = "#result == null")
    public LayerRespVO getLayerByName(String name) {
        log.debug("[getLayerByName] Cache miss, loading layer name={} from DB", name);
        LayerDO layer = layerMapper.selectOne(LayerDO::getName, name);
        return LayerConvert.INSTANCE.convert(layer);
    }

    @Override
    public LayerRespVO getLayerByWorkspaceAndLayerName(String workspace, String layerName) {
        LayerDO layer;
        if (workspace != null && !workspace.isEmpty()) {
            layer = layerMapper.selectByWorkspaceAndLayerName(workspace, layerName);
            if (layer != null) {
                log.debug("[getLayerByWorkspaceAndLayerName] Found via composite key workspace={}, layerName={}", workspace, layerName);
                return LayerConvert.INSTANCE.convert(layer);
            }
        }
        // Fallback: search by layerName field only
        layer = layerMapper.selectByLayerName(layerName);
        if (layer != null) {
            log.debug("[getLayerByWorkspaceAndLayerName] Found via layerName fallback: {}", layerName);
        }
        return LayerConvert.INSTANCE.convert(layer);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = LAYER_LIST, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId()")
    public LayerImportRespVO importLayerList(List<LayerImportExcelVO> importLayers, boolean isUpdateSupport) {
        if (CollUtil.isEmpty(importLayers)) {
            throw exception(LAYER_IMPORT_LIST_IS_EMPTY);
        }

        LayerImportRespVO respVO = LayerImportRespVO.builder()
                .createNames(new ArrayList<>())
                .updateNames(new ArrayList<>())
                .failureNames(new LinkedHashMap<>())
                .build();

        for (LayerImportExcelVO importLayer : importLayers) {
            try {
                // 判断是否存在
                LayerDO existLayer = layerMapper.selectOne(LayerDO::getName, importLayer.getName());

                if (existLayer == null) {
                    // 不存在，创建
                    LayerDO layer = LayerDO.builder()
                            .name(importLayer.getName())
                            .type(importLayer.getType())
                            .providerType(importLayer.getProviderType())
                            .serviceType(importLayer.getServiceType())
                            .workspace(importLayer.getWorkspace())
                            .layerName(importLayer.getLayerName())
                            .url(importLayer.getUrl())
                            .order(importLayer.getOrder() != null ? importLayer.getOrder() : 0)
                            .config(importLayer.getConfig())
                            .datasourceId(importLayer.getDatasourceId())
                            .build();

                    // 处理可见性
                    if (StrUtil.equalsAnyIgnoreCase(importLayer.getVisible(), "true", "是", "可见", "1")) {
                        layer.setVisible(true);
                    } else if (StrUtil.equalsAnyIgnoreCase(importLayer.getVisible(), "false", "否", "隐藏", "0")) {
                        layer.setVisible(false);
                    } else {
                        layer.setVisible(true); // 默认可见
                    }

                    layerMapper.insert(layer);
                    respVO.getCreateNames().add(importLayer.getName());
                } else {
                    // 存在，判断是否更新
                    if (isUpdateSupport) {
                        LayerDO updateObj = LayerDO.builder()
                                .id(existLayer.getId())
                                .name(importLayer.getName())
                                .type(importLayer.getType())
                                .providerType(importLayer.getProviderType())
                                .serviceType(importLayer.getServiceType())
                                .workspace(importLayer.getWorkspace())
                                .layerName(importLayer.getLayerName())
                                .url(importLayer.getUrl())
                                .order(importLayer.getOrder())
                                .config(importLayer.getConfig())
                                .datasourceId(importLayer.getDatasourceId())
                                .build();

                        // 处理可见性
                        if (StrUtil.equalsAnyIgnoreCase(importLayer.getVisible(), "true", "是", "可见", "1")) {
                            updateObj.setVisible(true);
                        } else if (StrUtil.equalsAnyIgnoreCase(importLayer.getVisible(), "false", "否", "隐藏", "0")) {
                            updateObj.setVisible(false);
                        }

                        layerMapper.updateById(updateObj);
                        respVO.getUpdateNames().add(importLayer.getName());
                    } else {
                        respVO.getFailureNames().put(importLayer.getName(), "图层已存在");
                    }
                }
            } catch (Exception e) {
                respVO.getFailureNames().put(importLayer.getName(), e.getMessage());
            }
        }
        return respVO;
    }

    // ==================== Temporal Layer Support ====================

    @Override
    public List<LayerRespVO> getTemporalLayers() {
        List<LayerDO> layers = layerMapper.selectList("time_enabled", true);
        return LayerConvert.INSTANCE.convertList(layers);
    }

    @Override
    public LayerRespVO getLayerTemporalExtent(Long layerId) {
        LayerDO layer = layerMapper.selectById(layerId);
        if (layer == null) {
            throw exception(LAYER_NOT_EXISTS);
        }
        return LayerConvert.INSTANCE.convert(layer);
    }

    @Override
    @CacheEvict(value = LAYER_LIST, key = "T(cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder).getTenantId()")
    public void syncTemporalInfoFromGeoServer(Long layerId) {
        LayerDO layer = layerMapper.selectById(layerId);
        if (layer == null) {
            throw exception(LAYER_NOT_EXISTS);
        }

        // Only sync for GeoServer WMS layers
        if (!"geoserver".equalsIgnoreCase(layer.getProviderType()) || 
            !"wms".equalsIgnoreCase(layer.getServiceType())) {
            log.warn("[syncTemporalInfo] Layer {} is not a GeoServer WMS layer", layerId);
            return;
        }

        try {
            // Get datasource credentials
            DatasourceRespVO datasource = null;
            String username = null;
            String password = null;
            
            if (layer.getDatasourceId() != null) {
                datasource = datasourceService.getDatasource(layer.getDatasourceId());
                if (datasource != null) {
                    username = datasource.getUsername();
                    password = datasource.getPassword();
                }
            }
            
            // Build GetCapabilities URL
            String baseUrl = layer.getUrl();
            if (baseUrl == null || baseUrl.isEmpty()) {
                log.warn("[syncTemporalInfo] Layer {} has no URL", layerId);
                return;
            }
            
            // Ensure URL ends with proper separator
            if (!baseUrl.contains("?")) {
                baseUrl += "?";
            } else if (!baseUrl.endsWith("&") && !baseUrl.endsWith("?")) {
                baseUrl += "&";
            }
            
            String capabilitiesUrl = baseUrl + "service=WMS&version=1.3.0&request=GetCapabilities";
            log.info("[syncTemporalInfo] Fetching capabilities from: {}", capabilitiesUrl);
            
            // Parse GetCapabilities XML
            String layerNameToSearch = layer.getLayerName();
            if (layerNameToSearch == null || layerNameToSearch.isEmpty()) {
                layerNameToSearch = layer.getName();
            }
            
            TimeDimension timeDim = GeoServerCapabilitiesParser.parseTimeDimension(
                    capabilitiesUrl, layerNameToSearch, username, password);
            
            if (timeDim == null) {
                log.warn("[syncTemporalInfo] No TIME dimension found for layer {}", layerId);
                // Set time_enabled to false
                LayerDO updateObj = LayerDO.builder()
                        .id(layerId)
                        .timeEnabled(false)
                        .build();
                layerMapper.updateById(updateObj);
                return;
            }
            
            // Extract time extent
            java.time.LocalDateTime timeStart = null;
            java.time.LocalDateTime timeEnd = null;
            java.time.LocalDateTime timeDefault = null;
            
            if (timeDim.getExtent() != null && timeDim.getExtent().size() >= 2) {
                timeStart = GeoServerCapabilitiesParser.parseISO8601(timeDim.getExtent().get(0));
                timeEnd = GeoServerCapabilitiesParser.parseISO8601(timeDim.getExtent().get(1));
            }
            
            if (timeDim.getDefaultValue() != null && !timeDim.getDefaultValue().isEmpty()) {
                timeDefault = GeoServerCapabilitiesParser.parseISO8601(timeDim.getDefaultValue());
            }
            
            // Convert extent list to JSON
            String timeStepsJson = null;
            if (timeDim.getExtent() != null && !timeDim.getExtent().isEmpty()) {
                try {
                    timeStepsJson = objectMapper.writeValueAsString(timeDim.getExtent());
                } catch (Exception e) {
                    log.error("[syncTemporalInfo] Failed to serialize time steps", e);
                }
            }
            
            // Update layer with temporal info
            LayerDO updateObj = LayerDO.builder()
                    .id(layerId)
                    .timeEnabled(true)
                    .timeDimensionName(timeDim.getName())
                    .timeUnits(timeDim.getUnits())
                    .timeStart(timeStart)
                    .timeEnd(timeEnd)
                    .timeDefault(timeDefault)
                    .timeSteps(timeStepsJson)
                    .timeResolution("day") // Default resolution
                    .build();
            
            layerMapper.updateById(updateObj);
            
            log.info("[syncTemporalInfo] Successfully synced temporal info for layer {}: start={}, end={}", 
                    layerId, timeStart, timeEnd);
            
        } catch (Exception e) {
            log.error("[syncTemporalInfo] Failed to sync temporal info for layer {}", layerId, e);
            throw new RuntimeException("同步时序信息失败: " + e.getMessage());
        }
    }
}
