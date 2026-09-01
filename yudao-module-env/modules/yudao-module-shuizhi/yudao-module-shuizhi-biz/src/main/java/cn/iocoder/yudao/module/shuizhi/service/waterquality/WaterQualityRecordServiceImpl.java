package cn.iocoder.yudao.module.shuizhi.service.waterquality;

import cn.hutool.core.bean.BeanUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.shuizhi.controller.admin.waterquality.vo.*;
import cn.iocoder.yudao.module.shuizhi.convert.waterquality.WaterQualityRecordConvert;
import cn.iocoder.yudao.module.shuizhi.dal.dataobject.waterquality.WaterQualityRecordDO;
import cn.iocoder.yudao.module.shuizhi.dal.mysql.waterquality.WaterQualityRecordMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@Service
public class WaterQualityRecordServiceImpl implements WaterQualityRecordService {

    @Resource
    private WaterQualityRecordMapper mapper;

    @Override
    public Long create(WaterQualityRecordCreateReqVO createReqVO) {
        WaterQualityRecordDO bean = WaterQualityRecordConvert.INSTANCE.convert(createReqVO);
        mapper.insert(bean);
        return bean.getId();
    }

    @Override
    public void update(WaterQualityRecordUpdateReqVO updateReqVO) {
        WaterQualityRecordDO bean = WaterQualityRecordConvert.INSTANCE.convert(updateReqVO);
        mapper.updateById(bean);
    }

    @Override
    public void delete(Long id) {
        mapper.deleteById(id);
    }

    @Override
    public WaterQualityRecordDO get(Long id) {
        return mapper.selectById(id);
    }

    @Override
    public PageResult<WaterQualityRecordDO> getPage(WaterQualityRecordPageReqVO pageReqVO) {
        return mapper.selectPage(pageReqVO);
    }

    @Override
    public void deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        // 使用 MyBatis-Plus 提供的批量删除
        mapper.deleteBatchIds(ids);
    }

    @Override
    public List<WaterQualityRecordDO> getListForExport(WaterQualityRecordExportReqVO exportReqVO) {
        WaterQualityRecordPageReqVO req = new WaterQualityRecordPageReqVO();
        req.setRecordDate(exportReqVO.getRecordDate());
        // 不分页，直接查询全部满足条件的数据
        return mapper.selectList(req);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WaterQualityRecordImportRespVO importWaterQualityRecordList(List<WaterQualityRecordImportExcelVO> importList, boolean isUpdateSupport) {
        if (importList == null || importList.isEmpty()) {
            return WaterQualityRecordImportRespVO.builder()
                    .createCount(0)
                    .updateCount(0)
                    .failureRows(new HashMap<>())
                    .createIds(new ArrayList<>())
                    .updateIds(new ArrayList<>())
                    .build();
        }

        WaterQualityRecordImportRespVO respVO = WaterQualityRecordImportRespVO.builder()
                .createCount(0)
                .updateCount(0)
                .failureRows(new HashMap<>())
                .createIds(new ArrayList<>())
                .updateIds(new ArrayList<>())
                .build();

        for (int i = 0; i < importList.size(); i++) {
            WaterQualityRecordImportExcelVO importRecord = importList.get(i);
            int rowIndex = i + 2; // Excel行号从2开始（第1行是表头）

            try {
                // 数据验证
                if (importRecord.getRecordDate() == null) {
                    respVO.getFailureRows().put(rowIndex, "日期不能为空");
                    continue;
                }

                // 检查是否存在相同日期的记录
                WaterQualityRecordDO existingRecord = mapper.selectOne(
                    new LambdaQueryWrapper<WaterQualityRecordDO>()
                        .eq(WaterQualityRecordDO::getRecordDate, importRecord.getRecordDate())
                );

                if (existingRecord == null) {
                    // 创建新记录
                    WaterQualityRecordDO newRecord = WaterQualityRecordConvert.INSTANCE.convert(importRecord);
                    mapper.insert(newRecord);
                    respVO.getCreateIds().add(newRecord.getId());
                    respVO.setCreateCount(respVO.getCreateCount() + 1);
                } else {
                    // 更新现有记录
                    if (isUpdateSupport) {
                        WaterQualityRecordDO updateRecord = WaterQualityRecordConvert.INSTANCE.convert(importRecord);
                        updateRecord.setId(existingRecord.getId());
                        mapper.updateById(updateRecord);
                        respVO.getUpdateIds().add(existingRecord.getId());
                        respVO.setUpdateCount(respVO.getUpdateCount() + 1);
                    } else {
                        respVO.getFailureRows().put(rowIndex, "记录已存在，且不支持更新");
                    }
                }
            } catch (Exception e) {
                respVO.getFailureRows().put(rowIndex, "导入失败：" + e.getMessage());
            }
        }

        return respVO;
    }
}
