package cn.iocoder.yudao.module.env.service.hydrology;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.hydrology.vo.*;
import cn.iocoder.yudao.module.env.dal.dataobject.hydrology.EnvHydrologyRecordDO;

import javax.validation.Valid;
import java.util.List;

public interface EnvHydrologyRecordService {

    Long create(@Valid EnvHydrologyRecordCreateReqVO createReqVO);

    void update(@Valid EnvHydrologyRecordUpdateReqVO updateReqVO);

    void delete(Long id);

    void deleteBatch(List<Long> ids);

    EnvHydrologyRecordDO get(Long id);

    PageResult<EnvHydrologyRecordDO> getPage(EnvHydrologyRecordPageReqVO pageReqVO);

    List<EnvHydrologyRecordDO> getListForExport(EnvHydrologyRecordPageReqVO exportReqVO);

    EnvHydrologyRecordImportRespVO importList(List<EnvHydrologyRecordImportExcelVO> importList, boolean isUpdateSupport);

    /**
     * 去重查询水文监测记录中的站点名称列表（可选关键字模糊匹配）
     */
    List<String> getDistinctStationNames(String keyword);
}
