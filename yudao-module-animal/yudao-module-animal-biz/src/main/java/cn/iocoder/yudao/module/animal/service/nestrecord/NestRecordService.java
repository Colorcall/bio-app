package cn.iocoder.yudao.module.animal.service.nestrecord;

import java.util.*;
import javax.validation.*;
import cn.iocoder.yudao.module.animal.controller.admin.nestrecord.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord.NestRecordDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;

/**
 * 单巢监测记录 Service 接口
 *
 * @author Antigravity
 */
public interface NestRecordService {

    /**
     * 创建单巢监测记录
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createNestRecord(@Valid NestRecordSaveReqVO createReqVO);

    /**
     * 更新单巢监测记录
     *
     * @param updateReqVO 更新信息
     */
    void updateNestRecord(@Valid NestRecordSaveReqVO updateReqVO);

    /**
     * 删除单巢监测记录
     *
     * @param id 编号
     */
    void deleteNestRecord(Long id);

    /**
     * 获得单巢监测记录
     *
     * @param id 编号
     * @return 单巢监测记录
     */
    NestRecordDO getNestRecord(Long id);

    /**
     * 获得单巢监测记录分页
     *
     * @param pageReqVO 分页查询
     * @return 单巢监测记录分页
     */
    PageResult<NestRecordDO> getNestRecordPage(NestRecordPageReqVO pageReqVO);

    /**
     * 获得单巢监测记录列表
     *
     * @param pageReqVO 查询条件
     * @return 列表
     */
    List<NestRecordDO> getNestRecordList(NestRecordPageReqVO pageReqVO);

}
