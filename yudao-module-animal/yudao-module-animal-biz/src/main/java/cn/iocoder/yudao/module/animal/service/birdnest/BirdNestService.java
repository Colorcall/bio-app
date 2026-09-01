package cn.iocoder.yudao.module.animal.service.birdnest;

import java.util.*;
import javax.validation.*;
import cn.iocoder.yudao.module.animal.controller.admin.birdnest.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdnest.BirdNestDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;

/**
 * 鸟巢监测统计 Service 接口
 *
 * @author Antigravity
 */
public interface BirdNestService {

    /**
     * 创建鸟巢监测统计
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createBirdNest(@Valid BirdNestSaveReqVO createReqVO);

    /**
     * 更新鸟巢监测统计
     *
     * @param updateReqVO 更新信息
     */
    void updateBirdNest(@Valid BirdNestSaveReqVO updateReqVO);

    /**
     * 删除鸟巢监测统计
     *
     * @param id 编号
     */
    void deleteBirdNest(Long id);

    /**
     * 获得鸟巢监测统计
     *
     * @param id 编号
     * @return 鸟巢监测统计
     */
    BirdNestDO getBirdNest(Long id);

    /**
     * 获得鸟巢监测统计分页
     *
     * @param pageReqVO 分页查询
     * @return 鸟巢监测统计分页
     */
    PageResult<BirdNestDO> getBirdNestPage(BirdNestPageReqVO pageReqVO);

    /**
     * 导出鸟巢监测统计
     * 
     * @param pageReqVO 分页查询
     * @return 列表
     */
    List<BirdNestDO> getBirdNestList(BirdNestPageReqVO pageReqVO);

}
