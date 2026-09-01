package cn.iocoder.yudao.module.animal.service.epidemicrecord;

import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import cn.iocoder.yudao.module.animal.controller.admin.epidemicrecord.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.epidemicrecord.EpidemicRecordDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;

import cn.iocoder.yudao.module.animal.dal.mysql.epidemicrecord.EpidemicRecordMapper;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.animal.enums.ErrorCodeConstants_epidemic.*;

/**
 * 鐤簮鐤梾鐩戞祴璁板綍 Service 瀹炵幇绫?
 *
 * @author 鑺嬮亾婧愮爜
 */
@Service
@Validated
public class EpidemicRecordServiceImpl implements EpidemicRecordService {

    @Resource
    private EpidemicRecordMapper epidemicRecordMapper;

    @Override
    public Long createEpidemicRecord(EpidemicRecordSaveReqVO createReqVO) {
        // 插入
        EpidemicRecordDO epidemicRecord = BeanUtils.toBean(createReqVO, EpidemicRecordDO.class);
        if (createReqVO.getAttachmentUrls() != null) {
            epidemicRecord.setAttachmentUrls(String.join(",", createReqVO.getAttachmentUrls()));
        }
        epidemicRecordMapper.insert(epidemicRecord);
        // 返回
        return epidemicRecord.getId();
    }

    @Override
    public void updateEpidemicRecord(EpidemicRecordSaveReqVO updateReqVO) {
        // 校验存在
        validateEpidemicRecordExists(updateReqVO.getId());
        // 更新
        EpidemicRecordDO updateObj = BeanUtils.toBean(updateReqVO, EpidemicRecordDO.class);
        if (updateReqVO.getAttachmentUrls() != null) {
            updateObj.setAttachmentUrls(String.join(",", updateReqVO.getAttachmentUrls()));
        }
        epidemicRecordMapper.updateById(updateObj);
    }

    @Override
    public void deleteEpidemicRecord(Long id) {
        // 鏍￠獙瀛樺湪
        validateEpidemicRecordExists(id);
        // 鍒犻櫎
        epidemicRecordMapper.deleteById(id);
    }

    private void validateEpidemicRecordExists(Long id) {
        if (epidemicRecordMapper.selectById(id) == null) {
            throw exception(EPIDEMIC_RECORD_NOT_EXISTS);
        }
    }

    @Override
    public EpidemicRecordDO getEpidemicRecord(Long id) {
        return epidemicRecordMapper.selectById(id);
    }

    @Override
    public PageResult<EpidemicRecordDO> getEpidemicRecordPage(EpidemicRecordPageReqVO pageReqVO) {
        return epidemicRecordMapper.selectPage(pageReqVO);
    }

}
