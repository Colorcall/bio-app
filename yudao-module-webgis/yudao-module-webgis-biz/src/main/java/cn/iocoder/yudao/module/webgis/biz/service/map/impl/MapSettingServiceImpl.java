package cn.iocoder.yudao.module.webgis.biz.service.map.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingCreateReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingImportExcelVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingImportRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingPageReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingUpdateReqVO;
import cn.iocoder.yudao.module.webgis.biz.convert.map.MapSettingConvert;
import cn.iocoder.yudao.module.webgis.biz.dal.dataobject.map.MapSettingDO;
import cn.iocoder.yudao.module.webgis.biz.dal.mysql.map.MapSettingMapper;
import cn.iocoder.yudao.module.webgis.biz.service.map.MapSettingService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.webgis.api.enums.ErrorCodeConstants.MAP_SETTING_IMPORT_LIST_IS_EMPTY;
import static cn.iocoder.yudao.module.webgis.api.enums.ErrorCodeConstants.MAP_SETTING_NOT_EXISTS;

/**
 * 地图设置 Service 实现类
 *
 * @author Cascade
 */
@Service
@Validated
@Slf4j
public class MapSettingServiceImpl implements MapSettingService {

    @Resource
    private MapSettingMapper mapSettingMapper;

    @Override
    public Long createMapSetting(MapSettingCreateReqVO createReqVO) {
        // 插入
        MapSettingDO mapSetting = MapSettingConvert.INSTANCE.convert(createReqVO);
        // 默认启用
        if (mapSetting.getEnabled() == null) {
            mapSetting.setEnabled(true);
        }
        
        // 如果设置为默认，则清除其他默认设置
        if (Boolean.TRUE.equals(mapSetting.getDefaultFlag())) {
            clearOtherDefaultSettings();
        }
        
        mapSettingMapper.insert(mapSetting);
        // 返回
        return mapSetting.getId();
    }

    @Override
    public void updateMapSetting(MapSettingUpdateReqVO updateReqVO) {
        // 校验存在
        validateMapSettingExists(updateReqVO.getId());
        
        log.info("Updating map setting #{} with data: {}", updateReqVO.getId(), updateReqVO);
        
        // 获取当前记录
        MapSettingDO currentSetting = mapSettingMapper.selectById(updateReqVO.getId());
        if (currentSetting == null) {
            throw exception(MAP_SETTING_NOT_EXISTS);
        }
        
        // 更新
        MapSettingDO updateObj = MapSettingConvert.INSTANCE.convert(updateReqVO);
        
        // 特别确认默认标志是否变化
        Boolean originalDefaultFlag = currentSetting.getDefaultFlag();
        Boolean newDefaultFlag = updateObj.getDefaultFlag();
        log.info("Default flag change for map setting #{}: {} -> {}", updateReqVO.getId(), originalDefaultFlag, newDefaultFlag);
        
        // 如果设置为默认，则清除其他默认设置
        if (Boolean.TRUE.equals(newDefaultFlag)) {
            log.info("Setting map setting #{} as default", updateReqVO.getId());
            clearOtherDefaultSettings(updateObj.getId());
            
            // 显式确保更新对象的默认标志为 true
            updateObj.setDefaultFlag(true);
        }
        
        // 执行更新
        int updated = mapSettingMapper.updateById(updateObj);
        log.info("Map setting #{} updated: {} rows affected", updateReqVO.getId(), updated);
        
        // 确认更新后的状态
        MapSettingDO afterUpdate = mapSettingMapper.selectById(updateReqVO.getId());
        log.info("Map setting #{} after update: defaultFlag={}", updateReqVO.getId(), afterUpdate.getDefaultFlag());
    }

    @Override
    public void deleteMapSetting(Long id) {
        // 校验存在
        validateMapSettingExists(id);
        // 删除
        mapSettingMapper.deleteById(id);
    }

    private void validateMapSettingExists(Long id) {
        if (mapSettingMapper.selectById(id) == null) {
            throw exception(MAP_SETTING_NOT_EXISTS);
        }
    }

    @Override
    public MapSettingRespVO getMapSetting(Long id) {
        MapSettingDO mapSetting = mapSettingMapper.selectById(id);
        return MapSettingConvert.INSTANCE.convert(mapSetting);
    }

    @Override
    public PageResult<MapSettingRespVO> getMapSettingPage(MapSettingPageReqVO pageReqVO) {
        PageResult<MapSettingDO> pageResult = mapSettingMapper.selectPage(pageReqVO);
        return MapSettingConvert.INSTANCE.convertPage(pageResult);
    }
    
    @Override
    public MapSettingRespVO getDefaultMapSetting() {
        // 创建更精确的查询条件
        LambdaQueryWrapper<MapSettingDO> queryWrapper = new LambdaQueryWrapper<MapSettingDO>()
                .eq(MapSettingDO::getDefaultFlag, true)
                .eq(MapSettingDO::getEnabled, true)
                .orderByDesc(MapSettingDO::getCreateTime);
        
        // 查询默认设置（使用 selectList 避免多个默认值导致的异常）
        java.util.List<MapSettingDO> list = mapSettingMapper.selectList(queryWrapper);
        MapSettingDO defaultSetting = list.isEmpty() ? null : list.get(0);
        
        // 如果没有默认设置，获取第一个启用的设置
        if (defaultSetting == null) {
            queryWrapper = new LambdaQueryWrapper<MapSettingDO>()
                    .eq(MapSettingDO::getEnabled, true)
                    .orderByDesc(MapSettingDO::getCreateTime);
            list = mapSettingMapper.selectList(queryWrapper);
            defaultSetting = list.isEmpty() ? null : list.get(0);
            
            // 如果找到启用的设置，自动将其设置为默认
            if (defaultSetting != null && !Boolean.TRUE.equals(defaultSetting.getDefaultFlag())) {
                log.info("No default map setting found. Setting map setting #{} as default.", defaultSetting.getId());
                defaultSetting.setDefaultFlag(true);
                mapSettingMapper.updateById(defaultSetting);
            }
        }
        
        log.info("Retrieved default map setting: {}", defaultSetting != null ? defaultSetting.getId() : "none");
        return MapSettingConvert.INSTANCE.convert(defaultSetting);
    }
    
    /**
     * 清除其他默认设置
     */
    private void clearOtherDefaultSettings() {
        clearOtherDefaultSettings(null);
    }
    
    /**
     * 清除除了指定 ID 以外的所有默认设置
     * 
     * @param excludeId 排除的 ID，可以为 null
     */
    private void clearOtherDefaultSettings(Long excludeId) {
        MapSettingDO updateObj = new MapSettingDO();
        updateObj.setDefaultFlag(false);
        
        // 创建条件构造器
        com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<MapSettingDO> wrapper = 
                new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<>();
        wrapper.eq(MapSettingDO::getDefaultFlag, true);
        if (excludeId != null) {
            wrapper.ne(MapSettingDO::getId, excludeId);
            log.info("Clearing default flag from all map settings except ID #{}", excludeId);
        } else {
            log.info("Clearing default flag from all map settings");
        }
        
        // 保证多租户支持，只清除当前租户的默认设置
        // 注意：这里不需要显式指定租户ID，MyBatis-Plus会自动处理
        int affected = mapSettingMapper.update(updateObj, wrapper);
        log.info("Cleared default flag from {} map settings", affected);
        log.info("Cleared {} other default map settings", affected);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MapSettingImportRespVO importMapSettingList(List<MapSettingImportExcelVO> importMapSettings, boolean isUpdateSupport) {
        if (CollUtil.isEmpty(importMapSettings)) {
            throw exception(MAP_SETTING_IMPORT_LIST_IS_EMPTY);
        }

        MapSettingImportRespVO respVO = MapSettingImportRespVO.builder()
                .createNames(new ArrayList<>())
                .updateNames(new ArrayList<>())
                .failureNames(new LinkedHashMap<>())
                .build();

        for (MapSettingImportExcelVO importMapSetting : importMapSettings) {
            try {
                // 判断是否存在
                MapSettingDO existMapSetting = mapSettingMapper.selectOne(
                        new LambdaQueryWrapper<MapSettingDO>().eq(MapSettingDO::getName, importMapSetting.getName()));

                if (existMapSetting == null) {
                    // 不存在，创建
                    MapSettingDO mapSetting = MapSettingDO.builder()
                            .name(importMapSetting.getName())
                            .centerLongitude(importMapSetting.getCenterLongitude())
                            .centerLatitude(importMapSetting.getCenterLatitude())
                            .zoomLevel(importMapSetting.getZoomLevel())
                            .basemapType(importMapSetting.getBasemapType())
                            .engineType(importMapSetting.getEngineType())
                            .remark(importMapSetting.getRemark())
                            .build();

                    // 处理启用状态
                    if (StrUtil.equalsAnyIgnoreCase(importMapSetting.getEnabled(), "true", "是", "启用", "1")) {
                        mapSetting.setEnabled(true);
                    } else if (StrUtil.equalsAnyIgnoreCase(importMapSetting.getEnabled(), "false", "否", "禁用", "0")) {
                        mapSetting.setEnabled(false);
                    } else {
                        mapSetting.setEnabled(true); // 默认启用
                    }

                    // 处理默认标志
                    if (StrUtil.equalsAnyIgnoreCase(importMapSetting.getDefaultFlag(), "true", "是", "默认", "1")) {
                        mapSetting.setDefaultFlag(true);
                        clearOtherDefaultSettings();
                    } else {
                        mapSetting.setDefaultFlag(false);
                    }

                    mapSettingMapper.insert(mapSetting);
                    respVO.getCreateNames().add(importMapSetting.getName());
                } else {
                    // 存在，判断是否更新
                    if (isUpdateSupport) {
                        MapSettingDO updateObj = MapSettingDO.builder()
                                .id(existMapSetting.getId())
                                .name(importMapSetting.getName())
                                .centerLongitude(importMapSetting.getCenterLongitude())
                                .centerLatitude(importMapSetting.getCenterLatitude())
                                .zoomLevel(importMapSetting.getZoomLevel())
                                .basemapType(importMapSetting.getBasemapType())
                                .engineType(importMapSetting.getEngineType())
                                .remark(importMapSetting.getRemark())
                                .build();

                        // 处理启用状态
                        if (StrUtil.equalsAnyIgnoreCase(importMapSetting.getEnabled(), "true", "是", "启用", "1")) {
                            updateObj.setEnabled(true);
                        } else if (StrUtil.equalsAnyIgnoreCase(importMapSetting.getEnabled(), "false", "否", "禁用", "0")) {
                            updateObj.setEnabled(false);
                        }

                        // 处理默认标志
                        if (StrUtil.equalsAnyIgnoreCase(importMapSetting.getDefaultFlag(), "true", "是", "默认", "1")) {
                            updateObj.setDefaultFlag(true);
                            clearOtherDefaultSettings(updateObj.getId());
                        } else if (StrUtil.equalsAnyIgnoreCase(importMapSetting.getDefaultFlag(), "false", "否", "0")) {
                            updateObj.setDefaultFlag(false);
                        }

                        mapSettingMapper.updateById(updateObj);
                        respVO.getUpdateNames().add(importMapSetting.getName());
                    } else {
                        respVO.getFailureNames().put(importMapSetting.getName(), "地图设置已存在");
                    }
                }
            } catch (Exception e) {
                respVO.getFailureNames().put(importMapSetting.getName(), e.getMessage());
            }
        }
        return respVO;
    }
}
