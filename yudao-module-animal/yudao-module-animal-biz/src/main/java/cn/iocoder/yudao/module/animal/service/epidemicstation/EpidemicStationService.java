package cn.iocoder.yudao.module.animal.service.epidemicstation;

import java.util.*;
import javax.validation.*;
import cn.iocoder.yudao.module.animal.controller.admin.epidemicstation.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.epidemicstation.EpidemicStationDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;

/**
 * 鐤簮鐤梾鐩戞祴绔欎俊鎭?Service 鎺ュ彛
 *
 * @author 鑺嬮亾婧愮爜
 */
public interface EpidemicStationService {

    /**
     * 鍒涘缓鐤簮鐤梾鐩戞祴绔欎俊鎭?
     *
     * @param createReqVO 鍒涘缓淇℃伅
     * @return 缂栧彿
     */
    Long createEpidemicStation(@Valid EpidemicStationSaveReqVO createReqVO);

    /**
     * 鏇存柊鐤簮鐤梾鐩戞祴绔欎俊鎭?
     *
     * @param updateReqVO 鏇存柊淇℃伅
     */
    void updateEpidemicStation(@Valid EpidemicStationSaveReqVO updateReqVO);

    /**
     * 鍒犻櫎鐤簮鐤梾鐩戞祴绔欎俊鎭?
     *
     * @param id 缂栧彿
     */
    void deleteEpidemicStation(Long id);

    /**
     * 鑾峰緱鐤簮鐤梾鐩戞祴绔欎俊鎭?
     *
     * @param id 缂栧彿
     * @return 鐤簮鐤梾鐩戞祴绔欎俊鎭?
     */
    EpidemicStationDO getEpidemicStation(Long id);

    /**
     * 鑾峰緱鐤簮鐤梾鐩戞祴绔欎俊鎭垎椤?
     *
     * @param pageReqVO 鍒嗛〉鏌ヨ
     * @return 鐤簮鐤梾鐩戞祴绔欎俊鎭垎椤?
     */
    PageResult<EpidemicStationDO> getEpidemicStationPage(EpidemicStationPageReqVO pageReqVO);

    /**
     * 获得疫源疫病监测站信息列表
     *
     * @return 疫源疫病监测站信息列表
     */
    List<EpidemicStationDO> getEpidemicStationList();

}
