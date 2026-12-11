package cn.iocoder.yudao.module.animal.service.nest;

import java.util.*;
import javax.validation.*;
import cn.iocoder.yudao.module.animal.controller.admin.nest.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.nest.NestDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;

/**
 * 鸟巢档案 Service 接口
 *
 * @author Antigravity
 */
public interface NestService {

    /**
     * 创建鸟巢档案
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createNest(@Valid NestSaveReqVO createReqVO);

    /**
     * 更新鸟巢档案
     *
     * @param updateReqVO 更新信息
     */
    void updateNest(@Valid NestSaveReqVO updateReqVO);

    /**
     * 删除鸟巢档案（同时级联删除其监测记录）
     *
     * @param id 编号
     */
    void deleteNest(Long id);

    /**
     * 获得鸟巢档案
     *
     * @param id 编号
     * @return 鸟巢档案
     */
    NestDO getNest(Long id);

    /**
     * 根据巢编号 + 地点获得鸟巢档案（用于导入定位）
     *
     * @param nestCode 巢编号
     * @param location 地点
     * @return 鸟巢档案
     */
    NestDO getNestByCodeAndLocation(String nestCode, String location);

    /**
     * 获得鸟巢档案分页
     *
     * @param pageReqVO 分页查询
     * @return 鸟巢档案分页
     */
    PageResult<NestDO> getNestPage(NestPageReqVO pageReqVO);

    /**
     * 获得鸟巢档案列表（用于导出/下拉）
     *
     * @param pageReqVO 查询条件
     * @return 列表
     */
    List<NestDO> getNestList(NestPageReqVO pageReqVO);

}
