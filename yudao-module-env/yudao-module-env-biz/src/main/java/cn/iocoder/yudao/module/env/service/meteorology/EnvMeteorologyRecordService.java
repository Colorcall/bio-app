package cn.iocoder.yudao.module.env.service.meteorology;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.meteorology.vo.*;
import cn.iocoder.yudao.module.env.dal.dataobject.meteorology.EnvMeteorologyRecordDO;

import javax.validation.Valid;
import java.util.List;

public interface EnvMeteorologyRecordService {

    Long create(@Valid EnvMeteorologyRecordCreateReqVO createReqVO);

    void update(@Valid EnvMeteorologyRecordUpdateReqVO updateReqVO);

    void delete(Long id);

    void deleteBatch(List<Long> ids);

    EnvMeteorologyRecordDO get(Long id);

    PageResult<EnvMeteorologyRecordDO> getPage(EnvMeteorologyRecordPageReqVO pageReqVO);

    List<EnvMeteorologyRecordDO> getListForExport(EnvMeteorologyRecordPageReqVO exportReqVO);

    EnvMeteorologyRecordImportRespVO importList(List<EnvMeteorologyRecordImportExcelVO> importList, boolean isUpdateSupport);

    /**
     * 去重查询气象记录中的站点名称列表（可选关键字模糊匹配）
     */
    List<String> getDistinctStationNames(String keyword);
}
