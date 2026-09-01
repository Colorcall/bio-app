package cn.iocoder.yudao.module.bio.service.taxonomy.impl;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomUpdateReqVO;
import cn.iocoder.yudao.module.bio.convert.taxonomy.BioKingdomConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy.BioKingdomDO;
import cn.iocoder.yudao.module.bio.dal.mysql.taxonomy.BioKingdomMapper;
import cn.iocoder.yudao.module.bio.service.taxonomy.BioKingdomService;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.bio.enums.ErrorCodeConstants.KINGDOM_NOT_EXISTS;

/**
 * 生物界 Service 实现类
 */
@Service
@Validated
public class BioKingdomServiceImpl implements BioKingdomService {

    @Resource
    private BioKingdomMapper kingdomMapper;

    @Override
    public Long createKingdom(BioKingdomCreateReqVO createReqVO) {
        // 插入
        BioKingdomDO kingdom = BioKingdomConvert.INSTANCE.convert(createReqVO);
        kingdomMapper.insert(kingdom);
        // 返回
        return kingdom.getKingdomId();
    }

    @Override
    public void updateKingdom(BioKingdomUpdateReqVO updateReqVO) {
        // 校验存在
        validateKingdomExists(updateReqVO.getKingdomId());
        // 更新
        BioKingdomDO updateObj = BioKingdomConvert.INSTANCE.convert(updateReqVO);
        kingdomMapper.updateById(updateObj);
    }

    @Override
    public void deleteKingdom(Long id) {
        // 校验存在
        validateKingdomExists(id);
        // 删除
        kingdomMapper.deleteById(id);
    }

    private void validateKingdomExists(Long id) {
        if (kingdomMapper.selectById(id) == null) {
            throw exception(KINGDOM_NOT_EXISTS);
        }
    }

    @Override
    public BioKingdomDO getKingdom(Long id) {
        return kingdomMapper.selectById(id);
    }

    @Override
    public List<BioKingdomDO> getKingdomList(Collection<Long> ids) {
        return kingdomMapper.selectBatchIds(ids);
    }

    @Override
    public PageResult<BioKingdomDO> getKingdomPage(BioKingdomPageReqVO pageReqVO) {
        return kingdomMapper.selectPage(pageReqVO);
    }

    @Override
    public List<BioKingdomDO> getKingdomList(BioKingdomExportReqVO exportReqVO) {
        return kingdomMapper.selectList(exportReqVO);
    }

}
