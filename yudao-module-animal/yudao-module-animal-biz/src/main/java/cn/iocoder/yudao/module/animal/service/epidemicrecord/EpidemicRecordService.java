package cn.iocoder.yudao.module.animal.service.epidemicrecord;

import java.util.*;
import javax.validation.*;
import cn.iocoder.yudao.module.animal.controller.admin.epidemicrecord.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.epidemicrecord.EpidemicRecordDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;

/**
 * 鐤簮鐤梾鐩戞祴璁板綍 Service 鎺ュ彛
 *
 * @author 鑺嬮亾婧愮爜
 */
public interface EpidemicRecordService {

    /**
     * 鍒涘缓鐤簮鐤梾鐩戞祴璁板綍
     *
     * @param createReqVO 鍒涘缓淇℃伅
     * @return 缂栧彿
     */
    Long createEpidemicRecord(@Valid EpidemicRecordSaveReqVO createReqVO);

    /**
     * 鏇存柊鐤簮鐤梾鐩戞祴璁板綍
     *
     * @param updateReqVO 鏇存柊淇℃伅
     */
    void updateEpidemicRecord(@Valid EpidemicRecordSaveReqVO updateReqVO);

    /**
     * 鍒犻櫎鐤簮鐤梾鐩戞祴璁板綍
     *
     * @param id 缂栧彿
     */
    void deleteEpidemicRecord(Long id);

    /**
     * 鑾峰緱鐤簮鐤梾鐩戞祴璁板綍
     *
     * @param id 缂栧彿
     * @return 鐤簮鐤梾鐩戞祴璁板綍
     */
    EpidemicRecordDO getEpidemicRecord(Long id);

    /**
     * 鑾峰緱鐤簮鐤梾鐩戞祴璁板綍鍒嗛〉
     *
     * @param pageReqVO 鍒嗛〉鏌ヨ
     * @return 鐤簮鐤梾鐩戞祴璁板綍鍒嗛〉
     */
    PageResult<EpidemicRecordDO> getEpidemicRecordPage(EpidemicRecordPageReqVO pageReqVO);

}
