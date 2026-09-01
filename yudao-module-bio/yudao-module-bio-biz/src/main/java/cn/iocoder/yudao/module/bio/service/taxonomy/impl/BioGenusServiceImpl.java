package cn.iocoder.yudao.module.bio.service.taxonomy.impl;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusUpdateReqVO;
import cn.iocoder.yudao.module.bio.convert.taxonomy.BioGenusConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy.BioGenusDO;
import cn.iocoder.yudao.module.bio.dal.mysql.taxonomy.BioGenusMapper;
import cn.iocoder.yudao.module.bio.service.taxonomy.BioGenusService;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.bio.enums.ErrorCodeConstants.GENUS_NOT_EXISTS;

/**
 * 生物属 Service 实现类
 */
@Service
@Validated
public class BioGenusServiceImpl implements BioGenusService {

    @Resource
    private BioGenusMapper genusMapper;

    @Override
    public Long createGenus(BioGenusCreateReqVO createReqVO) {
        // 转换为DO对象
        BioGenusDO genus = BioGenusConvert.INSTANCE.convert(createReqVO);
        // 插入数据库
        genusMapper.insert(genus);
        // 返回ID
        return genus.getGenusId();
    }

    @Override
    public void updateGenus(BioGenusUpdateReqVO updateReqVO) {
        // 校验存在
        validateGenusExists(updateReqVO.getGenusId());
        // 转换为DO对象
        BioGenusDO updateObj = BioGenusConvert.INSTANCE.convert(updateReqVO);
        // 更新数据库
        genusMapper.updateById(updateObj);
    }

    @Override
    public void deleteGenus(Long id) {
        // 校验存在
        validateGenusExists(id);
        // 删除数据库
        genusMapper.deleteById(id);
    }

    @Override
    public BioGenusDO getGenus(Long id) {
        return genusMapper.selectById(id);
    }
    
    private void validateGenusExists(Long id) {
        if (genusMapper.selectById(id) == null) {
            throw exception(GENUS_NOT_EXISTS);
        }
    }

    @Override
    public List<BioGenusDO> getGenusList(Collection<Long> ids) {
        return genusMapper.selectBatchIds(ids);
    }
    
    public List<BioGenusDO> getGenusList(BioGenusExportReqVO exportReqVO) {
        return genusMapper.selectList(exportReqVO);
    }

    @Override
    public PageResult<BioGenusDO> getGenusPage(BioGenusPageReqVO pageReqVO) {
        return genusMapper.selectPage(pageReqVO);
    }

    @Override
    public List<BioGenusDO> getGenusByFamilyId(Long familyId) {
        return genusMapper.selectListByFamilyId(familyId);
    }
}
