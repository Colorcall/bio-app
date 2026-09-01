package cn.iocoder.yudao.module.shuizhi.service.waterquality;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.shuizhi.controller.admin.waterquality.vo.*;
import cn.iocoder.yudao.module.shuizhi.dal.dataobject.waterquality.WaterQualityRecordDO;
import java.util.List;

public interface WaterQualityRecordService {

    Long create(WaterQualityRecordCreateReqVO createReqVO);

    void update(WaterQualityRecordUpdateReqVO updateReqVO);

    void delete(Long id);

    void deleteBatch(List<Long> ids);

    WaterQualityRecordDO get(Long id);

    PageResult<WaterQualityRecordDO> getPage(WaterQualityRecordPageReqVO pageReqVO);

    List<WaterQualityRecordDO> getListForExport(WaterQualityRecordExportReqVO exportReqVO);

    WaterQualityRecordImportRespVO importWaterQualityRecordList(List<WaterQualityRecordImportExcelVO> importList, boolean isUpdateSupport);
}
