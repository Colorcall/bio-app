package cn.iocoder.yudao.module.env.service.waterquality;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.waterquality.vo.*;
import cn.iocoder.yudao.module.env.dal.dataobject.waterquality.EnvWaterQualityRecordDO;

import javax.validation.Valid;
import java.util.List;

public interface EnvWaterQualityRecordService {

    Long create(@Valid EnvWaterQualityRecordCreateReqVO createReqVO);

    void update(@Valid EnvWaterQualityRecordUpdateReqVO updateReqVO);

    void delete(Long id);

    void deleteBatch(List<Long> ids);

    EnvWaterQualityRecordDO get(Long id);

    PageResult<EnvWaterQualityRecordDO> getPage(EnvWaterQualityRecordPageReqVO pageReqVO);

    List<EnvWaterQualityRecordDO> getListForExport(EnvWaterQualityRecordPageReqVO exportReqVO);

    EnvWaterQualityRecordImportRespVO importList(List<EnvWaterQualityRecordImportExcelVO> importList, boolean isUpdateSupport);

    /**
     * 去重查询水质监测记录中的站点名称列表（可选关键字模糊匹配）
     */
    List<String> getDistinctStationNames(String keyword);
}
