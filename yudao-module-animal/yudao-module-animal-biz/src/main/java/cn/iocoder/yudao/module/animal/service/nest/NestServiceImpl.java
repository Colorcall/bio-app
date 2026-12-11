package cn.iocoder.yudao.module.animal.service.nest;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import java.util.*;
import java.util.stream.Collectors;

import cn.iocoder.yudao.module.animal.controller.admin.nest.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.nest.NestDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord.NestRecordDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.animal.dal.mysql.nest.NestMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.nestrecord.NestRecordMapper;
import cn.iocoder.yudao.module.animal.service.birdnest.BirdNestService;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.animal.enums.ErrorCodeConstants_nest.*;

/**
 * 鸟巢档案 Service 实现类
 *
 * @author Antigravity
 */
@Service
@Validated
public class NestServiceImpl implements NestService {

    @Resource
    private NestMapper nestMapper;

    @Resource
    private NestRecordMapper nestRecordMapper;

    @Resource
    private BirdNestService birdNestService;

    @Override
    public Long createNest(NestSaveReqVO createReqVO) {
        validateNestCodeUnique(null, createReqVO.getNestCode(), createReqVO.getLocation());
        NestDO nest = BeanUtils.toBean(createReqVO, NestDO.class);
        if (createReqVO.getAttachmentUrls() != null) {
            nest.setAttachmentUrls(String.join(",", createReqVO.getAttachmentUrls()));
        }
        nestMapper.insert(nest);
        return nest.getId();
    }

    @Override
    public void updateNest(NestSaveReqVO updateReqVO) {
        validateNestExists(updateReqVO.getId());
        validateNestCodeUnique(updateReqVO.getId(), updateReqVO.getNestCode(), updateReqVO.getLocation());
        NestDO updateObj = BeanUtils.toBean(updateReqVO, NestDO.class);
        if (updateReqVO.getAttachmentUrls() != null) {
            updateObj.setAttachmentUrls(String.join(",", updateReqVO.getAttachmentUrls()));
        }
        nestMapper.updateById(updateObj);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteNest(Long id) {
        NestDO nest = nestMapper.selectById(id);
        if (nest == null) {
            throw exception(NEST_NOT_EXISTS);
        }
        // 收集受影响的年度，用于删除后刷新统计
        List<NestRecordDO> records = nestRecordMapper.selectListByNestId(id);
        Set<Integer> affectedYears = records.stream()
                .map(NestRecordDO::getMonitorYear).filter(Objects::nonNull).collect(Collectors.toSet());
        // 级联删除监测记录
        nestRecordMapper.deleteByNestId(id);
        // 删除档案
        nestMapper.deleteById(id);
        // 刷新该地点受影响年度的汇总统计
        for (Integer year : affectedYears) {
            birdNestService.refreshStatistics(nest.getLocation(), year);
        }
    }

    private void validateNestExists(Long id) {
        if (nestMapper.selectById(id) == null) {
            throw exception(NEST_NOT_EXISTS);
        }
    }

    private void validateNestCodeUnique(Long id, String nestCode, String location) {
        NestDO nest = nestMapper.selectByCodeAndLocation(nestCode, location);
        if (nest == null) {
            return;
        }
        if (id == null || !nest.getId().equals(id)) {
            throw exception(NEST_CODE_DUPLICATE);
        }
    }

    @Override
    public NestDO getNest(Long id) {
        return nestMapper.selectById(id);
    }

    @Override
    public NestDO getNestByCodeAndLocation(String nestCode, String location) {
        return nestMapper.selectByCodeAndLocation(nestCode, location);
    }

    @Override
    public PageResult<NestDO> getNestPage(NestPageReqVO pageReqVO) {
        return nestMapper.selectPage(pageReqVO);
    }

    @Override
    public List<NestDO> getNestList(NestPageReqVO pageReqVO) {
        return nestMapper.selectList(new cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX<NestDO>()
                .likeIfPresent(NestDO::getNestCode, pageReqVO.getNestCode())
                .likeIfPresent(NestDO::getLocation, pageReqVO.getLocation())
                .eqIfPresent(NestDO::getNestType, pageReqVO.getNestType())
                .eqIfPresent(NestDO::getStatus, pageReqVO.getStatus()));
    }

}
