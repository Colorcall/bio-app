package cn.iocoder.yudao.module.bio.service.taxonomy;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomUpdateReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy.BioKingdomDO;

import javax.validation.Valid;
import java.util.Collection;
import java.util.List;

/**
 * 生物界 Service 接口
 */
public interface BioKingdomService {

    /**
     * 创建生物界
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createKingdom(@Valid BioKingdomCreateReqVO createReqVO);

    /**
     * 更新生物界
     *
     * @param updateReqVO 更新信息
     */
    void updateKingdom(@Valid BioKingdomUpdateReqVO updateReqVO);

    /**
     * 删除生物界
     *
     * @param id 编号
     */
    void deleteKingdom(Long id);

    /**
     * 获得生物界
     *
     * @param id 编号
     * @return 生物界
     */
    BioKingdomDO getKingdom(Long id);

    /**
     * 获得生物界列表
     *
     * @param ids 编号
     * @return 生物界列表
     */
    List<BioKingdomDO> getKingdomList(Collection<Long> ids);

    /**
     * 获得生物界分页
     *
     * @param pageReqVO 分页查询
     * @return 生物界分页
     */
    PageResult<BioKingdomDO> getKingdomPage(BioKingdomPageReqVO pageReqVO);

    /**
     * 获得生物界列表, 用于 Excel 导出
     *
     * @param exportReqVO 查询条件
     * @return 生物界列表
     */
    List<BioKingdomDO> getKingdomList(BioKingdomExportReqVO exportReqVO);

}
