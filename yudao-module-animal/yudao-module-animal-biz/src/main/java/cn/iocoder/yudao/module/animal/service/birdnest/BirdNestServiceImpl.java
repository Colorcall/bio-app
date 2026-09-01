package cn.iocoder.yudao.module.animal.service.birdnest;

import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import java.util.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import cn.iocoder.yudao.module.animal.controller.admin.birdnest.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdnest.BirdNestDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.animal.dal.mysql.birdnest.BirdNestMapper;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.animal.enums.ErrorCodeConstants_birdnest.*;

/**
 * 鸟巢监测统计 Service 实现类
 *
 * @author Antigravity
 */
@Service
@Validated
public class BirdNestServiceImpl implements BirdNestService {

    @Resource
    private BirdNestMapper birdNestMapper;

    @Override
    public Long createBirdNest(BirdNestSaveReqVO createReqVO) {
        // 计算逻辑
        calculateRates(createReqVO);
        // 插入
        BirdNestDO birdNest = BeanUtils.toBean(createReqVO, BirdNestDO.class);
        if (createReqVO.getAttachmentUrls() != null) {
            birdNest.setAttachmentUrls(String.join(",", createReqVO.getAttachmentUrls()));
        }
        birdNestMapper.insert(birdNest);
        // 返回
        return birdNest.getId();
    }

    @Override
    public void updateBirdNest(BirdNestSaveReqVO updateReqVO) {
        // 校验存在
        validateBirdNestExists(updateReqVO.getId());
        // 计算逻辑
        calculateRates(updateReqVO);
        // 更新
        BirdNestDO updateObj = BeanUtils.toBean(updateReqVO, BirdNestDO.class);
        if (updateReqVO.getAttachmentUrls() != null) {
            updateObj.setAttachmentUrls(String.join(",", updateReqVO.getAttachmentUrls()));
        }
        birdNestMapper.updateById(updateObj);
    }

    private void calculateRates(BirdNestSaveReqVO vo) {
        // 1. 初始营巢率
        if (vo.getTotalNests() != null && vo.getActiveNests() != null && vo.getTotalNests() > 0) {
            vo.setNestingRate(BigDecimal.valueOf(vo.getActiveNests())
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(vo.getTotalNests()), 2, RoundingMode.HALF_UP));
        }

        // 2. 巢均幼鸟
        if (vo.getChickCount() != null && vo.getActiveNests() != null && vo.getActiveNests() > 0) {
            vo.setAvgChicksPerNest(BigDecimal.valueOf(vo.getChickCount())
                    .divide(BigDecimal.valueOf(vo.getActiveNests()), 1, RoundingMode.HALF_UP));
        }

        // 3. 累计数据
        int totalCumuNests = (vo.getTotalNests() != null ? vo.getTotalNests() : 0) + (vo.getWinterSupplement() != null ? vo.getWinterSupplement() : 0);
        int totalCumuActive = (vo.getActiveNests() != null ? vo.getActiveNests() : 0) + (vo.getWinterActiveNests() != null ? vo.getWinterActiveNests() : 0);
        
        vo.setTotalCumulativeNests(totalCumuNests);
        vo.setTotalCumulativeActive(totalCumuActive);

        // 4. 总营巢率
        if (totalCumuNests > 0) {
            vo.setTotalNestingRate(BigDecimal.valueOf(totalCumuActive)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(totalCumuNests), 2, RoundingMode.HALF_UP));
        }
    }

    @Override
    public void deleteBirdNest(Long id) {
        // 校验存在
        validateBirdNestExists(id);
        // 删除
        birdNestMapper.deleteById(id);
    }

    private void validateBirdNestExists(Long id) {
        if (birdNestMapper.selectById(id) == null) {
            throw exception(BIRD_NEST_NOT_EXISTS);
        }
    }

    @Override
    public BirdNestDO getBirdNest(Long id) {
        return birdNestMapper.selectById(id);
    }

    @Override
    public PageResult<BirdNestDO> getBirdNestPage(BirdNestPageReqVO pageReqVO) {
        return birdNestMapper.selectPage(pageReqVO);
    }

    @Override
    public List<BirdNestDO> getBirdNestList(BirdNestPageReqVO pageReqVO) {
        return birdNestMapper.selectList(new cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX<BirdNestDO>()
                .likeIfPresent(BirdNestDO::getLocation, pageReqVO.getLocation())
                .eqIfPresent(BirdNestDO::getMonitorYear, pageReqVO.getMonitorYear()));
    }
}
