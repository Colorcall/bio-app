package cn.iocoder.yudao.module.bio.service.taxonomy;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusUpdateReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy.BioGenusDO;

import javax.validation.Valid;
import java.util.Collection;
import java.util.List;

/**
 * 生物属 Service 接口
 */
public interface BioGenusService {

    /**
     * 创建生物属
     *
     * @param createReqVO 创建信息
     * @return 生物属编号
     */
    Long createGenus(BioGenusCreateReqVO createReqVO);

    /**
     * 更新生物属
     *
     * @param updateReqVO 更新信息
     */
    void updateGenus(BioGenusUpdateReqVO updateReqVO);

    /**
     * 删除生物属
     *
     * @param id 生物属编号
     */
    void deleteGenus(Long id);

    /**
     * 获得生物属
     *
     * @param id 生物属编号
     * @return 生物属
     */
    BioGenusDO getGenus(Long id);

    /**
     * 获得生物属列表
     *
     * @param ids 生物属编号
     * @return 生物属列表
     */
    List<BioGenusDO> getGenusList(Collection<Long> ids);

    /**
     * 获得生物属分页
     *
     * @param pageReqVO 分页查询
     * @return 生物属分页
     */
    PageResult<BioGenusDO> getGenusPage(BioGenusPageReqVO pageReqVO);
    
    /**
     * 获得生物属列表，用于导出
     *
     * @param exportReqVO 导出条件
     * @return 生物属列表
     */
    List<BioGenusDO> getGenusList(BioGenusExportReqVO exportReqVO);

    /**
     * 获得指定科下的所有属
     * 
     * @param familyId 科ID
     * @return 生物属列表
     */
    List<BioGenusDO> getGenusByFamilyId(Long familyId);
}
