package cn.iocoder.yudao.module.sw.service.hydrology;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sw.controller.admin.hydrology.vo.*;
import cn.iocoder.yudao.module.sw.dal.dataobject.hydrology.HydrologyRecordDO;

import javax.validation.Valid;
import java.util.List;

/**
 * 水文监测记录 Service 接口
 */
public interface HydrologyRecordService {

    /**
     * 创建水文监测记录
     */
    Long create(@Valid HydrologyRecordCreateReqVO createReqVO);

    /**
     * 更新水文监测记录
     */
    void update(@Valid HydrologyRecordUpdateReqVO updateReqVO);

    /**
     * 删除水文监测记录
     */
    void delete(Long id);

    /**
     * 批量删除水文监测记录
     */
    void deleteBatch(List<Long> ids);

    /**
     * 获得水文监测记录
     */
    HydrologyRecordDO get(Long id);

    /**
     * 获得水文监测记录分页
     */
    PageResult<HydrologyRecordDO> getPage(HydrologyRecordPageReqVO pageReqVO);

    /**
     * 获得水文监测记录列表
     */
    List<HydrologyRecordDO> getList(HydrologyRecordPageReqVO reqVO);

    /**
     * 批量导入水文监测记录
     */
    HydrologyRecordImportRespVO importHydrologyRecordList(List<HydrologyRecordImportExcelVO> importList, boolean isUpdateSupport);
}
