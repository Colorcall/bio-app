package cn.iocoder.yudao.module.plant.service.quadrat;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioPlantsDO;
import cn.iocoder.yudao.module.bio.dal.mysql.species.BioPlantsMapper;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratSpeciesDO;
import cn.iocoder.yudao.module.plant.dal.mysql.quadrat.PlantQuadratSpeciesMapper;
import cn.iocoder.yudao.module.plant.enums.PlantMonitorTypeEnum;
import cn.iocoder.yudao.framework.common.util.validation.ValidationUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import javax.validation.ConstraintViolationException;
import javax.validation.Valid;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.plant.enums.ErrorCodeConstants.PLANT_QUADRAT_NOT_EXISTS;
import static cn.iocoder.yudao.module.plant.enums.ErrorCodeConstants.PLANT_QUADRAT_SPECIES_EXISTS;
import static cn.iocoder.yudao.module.plant.enums.ErrorCodeConstants.PLANT_QUADRAT_SPECIES_NOT_EXISTS;

@Service
@Validated
@Slf4j
public class PlantQuadratSpeciesServiceImpl implements PlantQuadratSpeciesService {

    @Resource
    private PlantQuadratSpeciesMapper quadratSpeciesMapper;

    @Resource
    private PlantQuadratService quadratService;

    @Resource
    private BioPlantsMapper bioPlantsMapper;

    @Override
    public Long createQuadratSpecies(@Valid PlantQuadratSpeciesCreateReqVO createReqVO) {
        validateQuadratExists(createReqVO.getQuadratId());
        validateType(createReqVO.getType());

        PlantInfo plantInfo = resolvePlantInfo(createReqVO.getPlantId(), createReqVO.getPlantNameCn(),
                createReqVO.getPlantNameLat());

        if (plantInfo.getPlantId() != null) {
            PlantQuadratSpeciesDO existed = quadratSpeciesMapper.selectNotDeletedByPlantId(createReqVO.getQuadratId(),
                    createReqVO.getType(), plantInfo.getPlantId());
            if (existed != null) {
                throw exception(PLANT_QUADRAT_SPECIES_EXISTS);
            }
            PlantQuadratSpeciesDO deleted = quadratSpeciesMapper.selectDeletedByPlantId(createReqVO.getQuadratId(),
                    createReqVO.getType(), plantInfo.getPlantId());
            if (deleted != null) {
                quadratSpeciesMapper.restoreDeletedById(deleted.getId(), plantInfo.getPlantId(),
                        plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat(), createReqVO.getRemark());
                return deleted.getId();
            }

            PlantQuadratSpeciesDO nameExisted = quadratSpeciesMapper.selectNotDeletedByNames(createReqVO.getQuadratId(),
                    createReqVO.getType(), plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat());
            if (nameExisted != null) {
                PlantQuadratSpeciesDO updateObj = new PlantQuadratSpeciesDO();
                updateObj.setId(nameExisted.getId());
                updateObj.setPlantId(plantInfo.getPlantId());
                updateObj.setPlantNameCn(plantInfo.getPlantNameCn());
                updateObj.setPlantNameLat(plantInfo.getPlantNameLat());
                updateObj.setRemark(createReqVO.getRemark());
                quadratSpeciesMapper.updateById(updateObj);
                return nameExisted.getId();
            }

            PlantQuadratSpeciesDO nameDeleted = quadratSpeciesMapper.selectDeletedByNames(createReqVO.getQuadratId(),
                    createReqVO.getType(), plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat());
            if (nameDeleted != null) {
                quadratSpeciesMapper.restoreDeletedById(nameDeleted.getId(), plantInfo.getPlantId(),
                        plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat(), createReqVO.getRemark());
                return nameDeleted.getId();
            }
        } else {
            PlantQuadratSpeciesDO existed = quadratSpeciesMapper.selectNotDeletedByNames(createReqVO.getQuadratId(),
                    createReqVO.getType(), plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat());
            if (existed != null) {
                throw exception(PLANT_QUADRAT_SPECIES_EXISTS);
            }
            PlantQuadratSpeciesDO deleted = quadratSpeciesMapper.selectDeletedByNames(createReqVO.getQuadratId(),
                    createReqVO.getType(), plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat());
            if (deleted != null) {
                quadratSpeciesMapper.restoreDeletedById(deleted.getId(), null, plantInfo.getPlantNameCn(),
                        plantInfo.getPlantNameLat(), createReqVO.getRemark());
                return deleted.getId();
            }
        }

        PlantQuadratSpeciesDO record = new PlantQuadratSpeciesDO();
        record.setQuadratId(createReqVO.getQuadratId());
        record.setType(createReqVO.getType());
        record.setPlantId(plantInfo.getPlantId());
        record.setPlantNameCn(plantInfo.getPlantNameCn());
        record.setPlantNameLat(plantInfo.getPlantNameLat());
        record.setRemark(createReqVO.getRemark());
        quadratSpeciesMapper.insert(record);
        return record.getId();
    }

    @Override
    public void updateQuadratSpecies(@Valid PlantQuadratSpeciesUpdateReqVO updateReqVO) {
        validateQuadratSpeciesExists(updateReqVO.getId());
        validateQuadratExists(updateReqVO.getQuadratId());
        validateType(updateReqVO.getType());

        PlantInfo plantInfo = resolvePlantInfo(updateReqVO.getPlantId(), updateReqVO.getPlantNameCn(),
                updateReqVO.getPlantNameLat());

        validateUniqueForUpdate(updateReqVO.getId(), updateReqVO.getQuadratId(), updateReqVO.getType(),
                plantInfo.getPlantId(), plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat());

        PlantQuadratSpeciesDO updateObj = new PlantQuadratSpeciesDO();
        updateObj.setId(updateReqVO.getId());
        updateObj.setQuadratId(updateReqVO.getQuadratId());
        updateObj.setType(updateReqVO.getType());
        updateObj.setPlantId(plantInfo.getPlantId());
        updateObj.setPlantNameCn(plantInfo.getPlantNameCn());
        updateObj.setPlantNameLat(plantInfo.getPlantNameLat());
        updateObj.setRemark(updateReqVO.getRemark());
        quadratSpeciesMapper.updateById(updateObj);
    }

    @Override
    public void deleteQuadratSpecies(Long id) {
        validateQuadratSpeciesExists(id);
        quadratSpeciesMapper.deleteById(id);
    }

    @Override
    public PlantQuadratSpeciesDO getQuadratSpecies(Long id) {
        return quadratSpeciesMapper.selectById(id);
    }

    @Override
    public List<PlantQuadratSpeciesDO> getQuadratSpeciesList(Collection<Long> ids) {
        return quadratSpeciesMapper.selectList(PlantQuadratSpeciesDO::getId, ids);
    }

    @Override
    public PageResult<PlantQuadratSpeciesDO> getQuadratSpeciesPage(PlantQuadratSpeciesPageReqVO pageReqVO) {
        return quadratSpeciesMapper.selectPage(pageReqVO);
    }

    @Override
    public List<PlantQuadratSpeciesDO> getQuadratSpeciesList(PlantQuadratSpeciesExportReqVO exportReqVO) {
        return quadratSpeciesMapper.selectList(exportReqVO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PlantQuadratSpeciesImportRespVO importQuadratSpeciesList(List<PlantQuadratSpeciesImportExcelVO> importList,
                                                                    boolean updateSupport) {
        if (CollUtil.isEmpty(importList)) {
            throw exception(BAD_REQUEST, "导入数据不能为空");
        }

        List<String> createKeys = new ArrayList<>();
        List<String> updateKeys = new ArrayList<>();
        Map<String, String> failureKeys = new LinkedHashMap<>();

        for (PlantQuadratSpeciesImportExcelVO row : importList) {
            String key = buildKey(row);
            try {
                ValidationUtils.validate(row);
                validateQuadratExists(row.getQuadratId());
                validateType(row.getType());

                PlantInfo plantInfo = resolvePlantInfo(row.getPlantId(), row.getPlantNameCn(), row.getPlantNameLat());

                if (plantInfo.getPlantId() != null) {
                    PlantQuadratSpeciesDO notDeleted = quadratSpeciesMapper.selectNotDeletedByPlantId(row.getQuadratId(),
                            row.getType(), plantInfo.getPlantId());
                    if (notDeleted != null) {
                        if (!updateSupport) {
                            failureKeys.put(key, "记录已存在");
                            continue;
                        }
                        PlantQuadratSpeciesDO updateObj = new PlantQuadratSpeciesDO();
                        updateObj.setId(notDeleted.getId());
                        updateObj.setPlantNameCn(plantInfo.getPlantNameCn());
                        updateObj.setPlantNameLat(plantInfo.getPlantNameLat());
                        updateObj.setRemark(row.getRemark());
                        quadratSpeciesMapper.updateById(updateObj);
                        updateKeys.add(key);
                        continue;
                    }

                    PlantQuadratSpeciesDO deleted = quadratSpeciesMapper.selectDeletedByPlantId(row.getQuadratId(),
                            row.getType(), plantInfo.getPlantId());
                    if (deleted != null) {
                        if (!updateSupport) {
                            failureKeys.put(key, "记录已存在(已删除)");
                            continue;
                        }
                        quadratSpeciesMapper.restoreDeletedById(deleted.getId(), plantInfo.getPlantId(),
                                plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat(), row.getRemark());
                        updateKeys.add(key);
                        continue;
                    }

                    PlantQuadratSpeciesDO nameNotDeleted = quadratSpeciesMapper.selectNotDeletedByNames(row.getQuadratId(),
                            row.getType(), plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat());
                    if (nameNotDeleted != null) {
                        if (!updateSupport) {
                            failureKeys.put(key, "记录已存在");
                            continue;
                        }
                        PlantQuadratSpeciesDO updateObj = new PlantQuadratSpeciesDO();
                        updateObj.setId(nameNotDeleted.getId());
                        updateObj.setPlantId(plantInfo.getPlantId());
                        updateObj.setPlantNameCn(plantInfo.getPlantNameCn());
                        updateObj.setPlantNameLat(plantInfo.getPlantNameLat());
                        updateObj.setRemark(row.getRemark());
                        quadratSpeciesMapper.updateById(updateObj);
                        updateKeys.add(key);
                        continue;
                    }

                    PlantQuadratSpeciesDO nameDeleted = quadratSpeciesMapper.selectDeletedByNames(row.getQuadratId(),
                            row.getType(), plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat());
                    if (nameDeleted != null) {
                        if (!updateSupport) {
                            failureKeys.put(key, "记录已存在(已删除)");
                            continue;
                        }
                        quadratSpeciesMapper.restoreDeletedById(nameDeleted.getId(), plantInfo.getPlantId(),
                                plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat(), row.getRemark());
                        updateKeys.add(key);
                        continue;
                    }
                } else {
                    PlantQuadratSpeciesDO notDeleted = quadratSpeciesMapper.selectNotDeletedByNames(row.getQuadratId(),
                            row.getType(), plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat());
                    if (notDeleted != null) {
                        if (!updateSupport) {
                            failureKeys.put(key, "记录已存在");
                            continue;
                        }
                        PlantQuadratSpeciesDO updateObj = new PlantQuadratSpeciesDO();
                        updateObj.setId(notDeleted.getId());
                        updateObj.setRemark(row.getRemark());
                        quadratSpeciesMapper.updateById(updateObj);
                        updateKeys.add(key);
                        continue;
                    }

                    PlantQuadratSpeciesDO deleted = quadratSpeciesMapper.selectDeletedByNames(row.getQuadratId(),
                            row.getType(), plantInfo.getPlantNameCn(), plantInfo.getPlantNameLat());
                    if (deleted != null) {
                        if (!updateSupport) {
                            failureKeys.put(key, "记录已存在(已删除)");
                            continue;
                        }
                        quadratSpeciesMapper.restoreDeletedById(deleted.getId(), null, plantInfo.getPlantNameCn(),
                                plantInfo.getPlantNameLat(), row.getRemark());
                        updateKeys.add(key);
                        continue;
                    }
                }

                PlantQuadratSpeciesDO insertObj = new PlantQuadratSpeciesDO();
                insertObj.setQuadratId(row.getQuadratId());
                insertObj.setType(row.getType());
                insertObj.setPlantId(plantInfo.getPlantId());
                insertObj.setPlantNameCn(plantInfo.getPlantNameCn());
                insertObj.setPlantNameLat(plantInfo.getPlantNameLat());
                insertObj.setRemark(row.getRemark());
                quadratSpeciesMapper.insert(insertObj);
                createKeys.add(key);
            } catch (ConstraintViolationException ex) {
                failureKeys.put(key, ex.getMessage());
            } catch (ServiceException ex) {
                failureKeys.put(key, ex.getMessage());
            } catch (Exception ex) {
                failureKeys.put(key, ex.getMessage());
            }
        }

        return PlantQuadratSpeciesImportRespVO.builder()
                .createKeys(createKeys)
                .updateKeys(updateKeys)
                .failureKeys(failureKeys)
                .build();
    }

    private void validateQuadratExists(Long quadratId) {
        if (quadratService.getQuadrat(quadratId) == null) {
            throw exception(PLANT_QUADRAT_NOT_EXISTS);
        }
    }

    private PlantQuadratSpeciesDO validateQuadratSpeciesExists(Long id) {
        PlantQuadratSpeciesDO record = quadratSpeciesMapper.selectById(id);
        if (record == null) {
            throw exception(PLANT_QUADRAT_SPECIES_NOT_EXISTS);
        }
        return record;
    }

    private void validateType(Integer type) {
        if (type == null) {
            throw exception(BAD_REQUEST, "类型不能为空");
        }
        boolean ok = false;
        for (PlantMonitorTypeEnum e : PlantMonitorTypeEnum.values()) {
            if (e.getType().equals(type)) {
                ok = true;
                break;
            }
        }
        if (!ok) {
            throw exception(BAD_REQUEST, "类型不合法: " + type);
        }
    }

    private void validateUniqueForUpdate(Long id, Long quadratId, Integer type, Integer plantId,
                                         String plantNameCn, String plantNameLat) {
        if (plantId != null) {
            PlantQuadratSpeciesDO existed = quadratSpeciesMapper.selectNotDeletedByPlantId(quadratId, type, plantId);
            if (existed != null && !existed.getId().equals(id)) {
                throw exception(PLANT_QUADRAT_SPECIES_EXISTS);
            }
            return;
        }
        PlantQuadratSpeciesDO existed = quadratSpeciesMapper.selectNotDeletedByNames(quadratId, type, plantNameCn,
                plantNameLat);
        if (existed != null && !existed.getId().equals(id)) {
            throw exception(PLANT_QUADRAT_SPECIES_EXISTS);
        }
    }

    private PlantInfo resolvePlantInfo(Integer plantId, String plantNameCn, String plantNameLat) {
        String cn = StrUtil.trimToNull(plantNameCn);
        String lat = StrUtil.trimToNull(plantNameLat);
        Integer resolvedId = plantId;

        if (resolvedId != null) {
            BioPlantsDO plant = bioPlantsMapper.selectById(resolvedId);
            if (plant != null) {
                if (StrUtil.isBlank(cn)) {
                    cn = plant.getChineseName();
                }
                if (StrUtil.isBlank(lat)) {
                    lat = plant.getSpeciesNameLatin();
                }
            }
            return new PlantInfo(resolvedId, cn, lat);
        }

        if (StrUtil.isNotBlank(cn)) {
            BioPlantsDO match = bioPlantsMapper.selectOne(new LambdaQueryWrapper<BioPlantsDO>()
                    .eq(BioPlantsDO::getChineseName, cn)
                    .last("LIMIT 1"));
            if (match != null && match.getPlantId() != null) {
                resolvedId = match.getPlantId();
                if (StrUtil.isBlank(lat)) {
                    lat = match.getSpeciesNameLatin();
                }
            }
        }
        if (resolvedId == null && StrUtil.isNotBlank(lat)) {
            BioPlantsDO match = bioPlantsMapper.selectOne(new LambdaQueryWrapper<BioPlantsDO>()
                    .eq(BioPlantsDO::getSpeciesNameLatin, lat)
                    .last("LIMIT 1"));
            if (match != null && match.getPlantId() != null) {
                resolvedId = match.getPlantId();
                if (StrUtil.isBlank(cn)) {
                    cn = match.getChineseName();
                }
            }
        }

        if (resolvedId == null && StrUtil.isBlank(cn) && StrUtil.isBlank(lat)) {
            throw exception(BAD_REQUEST, "植物ID/中文名/拉丁名至少填写一个");
        }

        return new PlantInfo(resolvedId, cn, lat);
    }

    private String buildKey(PlantQuadratSpeciesImportExcelVO row) {
        if (row == null) {
            return "";
        }
        String plantKey;
        if (row.getPlantId() != null) {
            plantKey = String.valueOf(row.getPlantId());
        } else {
            plantKey = String.valueOf(row.getPlantNameCn()) + "|" + String.valueOf(row.getPlantNameLat());
        }
        return row.getQuadratId() + ":" + row.getType() + ":" + plantKey;
    }

    private static class PlantInfo {
        private final Integer plantId;
        private final String plantNameCn;
        private final String plantNameLat;

        private PlantInfo(Integer plantId, String plantNameCn, String plantNameLat) {
            this.plantId = plantId;
            this.plantNameCn = plantNameCn;
            this.plantNameLat = plantNameLat;
        }

        public Integer getPlantId() {
            return plantId;
        }

        public String getPlantNameCn() {
            return plantNameCn;
        }

        public String getPlantNameLat() {
            return plantNameLat;
        }
    }
}
