package cn.iocoder.yudao.module.animal.service.epidemicstation;

import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import cn.iocoder.yudao.module.animal.controller.admin.epidemicstation.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.epidemicstation.EpidemicStationDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;

import cn.iocoder.yudao.module.animal.dal.mysql.epidemicstation.EpidemicStationMapper;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.animal.enums.ErrorCodeConstants_epidemic.*;

/**
 * 鐤簮鐤梾鐩戞祴绔欎俊鎭?Service 瀹炵幇绫?
 *
 * @author 鑺嬮亾婧愮爜
 */
@Service
@Validated
public class EpidemicStationServiceImpl implements EpidemicStationService {

    @Resource
    private EpidemicStationMapper epidemicStationMapper;

    @Override
    public Long createEpidemicStation(EpidemicStationSaveReqVO createReqVO) {
        // 插入
        EpidemicStationDO epidemicStation = BeanUtils.toBean(createReqVO, EpidemicStationDO.class);
        if (createReqVO.getAttachmentUrls() != null) {
            epidemicStation.setAttachmentUrls(String.join(",", createReqVO.getAttachmentUrls()));
        }
        epidemicStationMapper.insert(epidemicStation);
        // 返回
        return epidemicStation.getId();
    }

    @Override
    public void updateEpidemicStation(EpidemicStationSaveReqVO updateReqVO) {
        // 校验存在
        validateEpidemicStationExists(updateReqVO.getId());
        // 更新
        EpidemicStationDO updateObj = BeanUtils.toBean(updateReqVO, EpidemicStationDO.class);
        if (updateReqVO.getAttachmentUrls() != null) {
            updateObj.setAttachmentUrls(String.join(",", updateReqVO.getAttachmentUrls()));
        }
        epidemicStationMapper.updateById(updateObj);
    }

    @Override
    public void deleteEpidemicStation(Long id) {
        // 鏍￠獙瀛樺湪
        validateEpidemicStationExists(id);
        // 鍒犻櫎
        epidemicStationMapper.deleteById(id);
    }

    private void validateEpidemicStationExists(Long id) {
        if (epidemicStationMapper.selectById(id) == null) {
            throw exception(EPIDEMIC_STATION_NOT_EXISTS);
        }
    }

    @Override
    public EpidemicStationDO getEpidemicStation(Long id) {
        return epidemicStationMapper.selectById(id);
    }

    @Override
    public PageResult<EpidemicStationDO> getEpidemicStationPage(EpidemicStationPageReqVO pageReqVO) {
        return epidemicStationMapper.selectPage(pageReqVO);
    }

    @Override
    public List<EpidemicStationDO> getEpidemicStationList() {
        return epidemicStationMapper.selectList();
    }

}
