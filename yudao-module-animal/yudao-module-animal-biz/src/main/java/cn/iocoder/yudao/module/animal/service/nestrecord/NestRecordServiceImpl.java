package cn.iocoder.yudao.module.animal.service.nestrecord;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import java.util.*;

import cn.iocoder.yudao.module.animal.controller.admin.nestrecord.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord.NestRecordDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.nest.NestDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.animal.dal.mysql.nestrecord.NestRecordMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.nest.NestMapper;
import cn.iocoder.yudao.module.animal.service.birdnest.BirdNestService;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.animal.enums.ErrorCodeConstants_nest.*;

/**
 * 单巢监测记录 Service 实现类
 *
 * @author Antigravity
 */
@Service
@Validated
public class NestRecordServiceImpl implements NestRecordService {

    @Resource
    private NestRecordMapper nestRecordMapper;

    @Resource
    private NestMapper nestMapper;

    @Resource
    private BirdNestService birdNestService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createNestRecord(NestRecordSaveReqVO createReqVO) {
        // 校验所属鸟巢存在
        NestDO nest = validateNestExists(createReqVO.getNestId());
        // 插入
        NestRecordDO record = BeanUtils.toBean(createReqVO, NestRecordDO.class);
        if (createReqVO.getAttachmentUrls() != null) {
            record.setAttachmentUrls(String.join(",", createReqVO.getAttachmentUrls()));
        }
        nestRecordMapper.insert(record);
        // 刷新年度地点汇总
        birdNestService.refreshStatistics(nest.getLocation(), createReqVO.getMonitorYear());
        return record.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateNestRecord(NestRecordSaveReqVO updateReqVO) {
        NestRecordDO oldRecord = validateNestRecordExists(updateReqVO.getId());
        NestDO nest = validateNestExists(updateReqVO.getNestId());
        // 使用 UpdateWrapper 显式更新所有字段（避免 MyBatis-Plus 默认跳过 false/0 值）
        com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<NestRecordDO> wrapper =
                new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<>();
        wrapper.eq("id", updateReqVO.getId());
        wrapper.set("nest_id", updateReqVO.getNestId());
        wrapper.set("monitor_year", updateReqVO.getMonitorYear());
        wrapper.set("monitor_date", updateReqVO.getMonitorDate());
        wrapper.set("is_occupied", updateReqVO.getIsOccupied());
        wrapper.set("species", updateReqVO.getSpecies());
        wrapper.set("egg_count", updateReqVO.getEggCount());
        wrapper.set("chick_count", updateReqVO.getChickCount());
        wrapper.set("fledge_count", updateReqVO.getFledgeCount());
        wrapper.set("breeding_result", updateReqVO.getBreedingResult());
        wrapper.set("observer", updateReqVO.getObserver());
        wrapper.set("notes", updateReqVO.getNotes());
        // 附件：空列表时写 null，非空时拼接
        String urls = (updateReqVO.getAttachmentUrls() != null && !updateReqVO.getAttachmentUrls().isEmpty())
                ? String.join(",", updateReqVO.getAttachmentUrls()) : null;
        wrapper.set("attachment_urls", urls);
        nestRecordMapper.update(null, wrapper);
        // 刷新统计（年度可能变化，旧年与新年都刷新）
        if (oldRecord.getMonitorYear() != null && !oldRecord.getMonitorYear().equals(updateReqVO.getMonitorYear())) {
            birdNestService.refreshStatistics(nest.getLocation(), oldRecord.getMonitorYear());
        }
        birdNestService.refreshStatistics(nest.getLocation(), updateReqVO.getMonitorYear());
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteNestRecord(Long id) {
        NestRecordDO record = validateNestRecordExists(id);
        nestRecordMapper.deleteById(id);
        // 刷新统计
        NestDO nest = nestMapper.selectById(record.getNestId());
        if (nest != null) {
            birdNestService.refreshStatistics(nest.getLocation(), record.getMonitorYear());
        }
    }

    private NestDO validateNestExists(Long nestId) {
        NestDO nest = nestMapper.selectById(nestId);
        if (nest == null) {
            throw exception(NEST_NOT_EXISTS);
        }
        return nest;
    }

    private NestRecordDO validateNestRecordExists(Long id) {
        NestRecordDO record = nestRecordMapper.selectById(id);
        if (record == null) {
            throw exception(NEST_RECORD_NOT_EXISTS);
        }
        return record;
    }

    @Override
    public NestRecordDO getNestRecord(Long id) {
        return nestRecordMapper.selectById(id);
    }

    @Override
    public PageResult<NestRecordDO> getNestRecordPage(NestRecordPageReqVO pageReqVO) {
        return nestRecordMapper.selectPage(pageReqVO);
    }

    @Override
    public List<NestRecordDO> getNestRecordList(NestRecordPageReqVO pageReqVO) {
        return nestRecordMapper.selectList(new cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX<NestRecordDO>()
                .eqIfPresent(NestRecordDO::getNestId, pageReqVO.getNestId())
                .eqIfPresent(NestRecordDO::getMonitorYear, pageReqVO.getMonitorYear())
                .likeIfPresent(NestRecordDO::getSpecies, pageReqVO.getSpecies())
                .eqIfPresent(NestRecordDO::getBreedingResult, pageReqVO.getBreedingResult())
                .orderByDesc(NestRecordDO::getMonitorYear));
    }

}
