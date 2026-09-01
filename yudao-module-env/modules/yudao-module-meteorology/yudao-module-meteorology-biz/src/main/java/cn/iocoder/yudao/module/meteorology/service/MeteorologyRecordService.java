package cn.iocoder.yudao.module.meteorology.service;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordPageReqVO;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordCreateReqVO;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordUpdateReqVO;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordRespVO;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordImportExcelVO;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordImportRespVO;
import cn.iocoder.yudao.module.meteorology.dal.dataobject.MeteorologyRecordDO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 气象监测记录 Service 接口
 */
public interface MeteorologyRecordService {

    /**
     * 创建气象监测记录
     */
    Long create(MeteorologyRecordCreateReqVO createReqVO);

    /**
     * 更新气象监测记录
     */
    void update(MeteorologyRecordUpdateReqVO updateReqVO);

    /**
     * 删除气象监测记录
     */
    void delete(Long id);

    /**
     * 批量删除气象监测记录
     */
    void deleteBatch(List<Long> ids);

    /**
     * 获得气象监测记录
     */
    MeteorologyRecordDO get(Long id);

    /**
     * 获得气象监测记录分页
     */
    PageResult<MeteorologyRecordDO> getPage(MeteorologyRecordPageReqVO pageReqVO);

    /**
     * 获得气象监测记录列表
     */
    List<MeteorologyRecordDO> getList(MeteorologyRecordPageReqVO reqVO);

    /**
     * 批量导入气象监测记录
     */
    MeteorologyRecordImportRespVO importMeteorologyRecordList(List<MeteorologyRecordImportExcelVO> importList, boolean isUpdateSupport);

    /**
     * 同步气象数据从外部API
     */
    int syncMeteorologyFromExternalApi(LocalDateTime startTime, LocalDateTime endTime);
}
