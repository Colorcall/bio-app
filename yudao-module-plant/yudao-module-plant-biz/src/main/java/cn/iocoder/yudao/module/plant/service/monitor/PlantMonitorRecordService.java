package cn.iocoder.yudao.module.plant.service.monitor;

import java.util.*;
import javax.validation.*;

import cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.monitor.PlantMonitorRecordDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;

/**
 * 植物监测记录 Service 接口
 */
public interface PlantMonitorRecordService {

    /**
     * 创建监测记录
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createMonitorRecord(PlantMonitorRecordCreateReqVO createReqVO);

    /**
     * 更新监测记录
     *
     * @param updateReqVO 更新信息
     */
    void updateMonitorRecord(@Valid PlantMonitorRecordUpdateReqVO updateReqVO);

    /**
     * 删除监测记录
     *
     * @param id 编号
     */
    void deleteMonitorRecord(Long id);

    /**
     * 获得监测记录
     *
     * @param id 编号
     * @return 监测记录
     */
    PlantMonitorRecordDO getMonitorRecord(Long id);

    /**
     * 获得监测记录列表
     *
     * @param ids 编号
     * @return 监测记录列表
     */
    List<PlantMonitorRecordDO> getMonitorRecordList(Collection<Long> ids);

    /**
     * 获得监测记录分页
     *
     * @param pageReqVO 分页查询
     * @return 监测记录分页
     */
    PageResult<PlantMonitorRecordDO> getMonitorRecordPage(PlantMonitorRecordPageReqVO pageReqVO);

    /**
     * 获得监测记录分页（包含基于 monitorData 解析的物种统计信息）
     *
     * @param pageReqVO 分页查询
     * @return 监测记录分页（响应 VO）
     */
    PageResult<PlantMonitorRecordRespVO> getMonitorRecordPageWithStats(PlantMonitorRecordPageReqVO pageReqVO);

    /**
     * 获得监测记录列表, 用于 Excel 导出
     *
     * @param exportReqVO 查询条件
     * @return 监测记录列表
     */
    List<PlantMonitorRecordDO> getMonitorRecordList(PlantMonitorRecordExportReqVO exportReqVO);

    /**
     * 根据监测点位ID获取监测记录列表
     *
     * @param siteId 监测点位ID
     * @return 监测记录列表
     */
    List<PlantMonitorRecordDO> getMonitorRecordListBySiteId(Long siteId);

    /**
     * 根据样方ID获取监测记录列表
     *
     * @param quadratId 样方ID
     * @return 监测记录列表
     */
    List<PlantMonitorRecordDO> getMonitorRecordListByQuadratId(Long quadratId);
    
    /**
     * 根据监测类型获取监测记录
     * 
     * @param type 监测类型
     * @return 监测记录列表
     */
    List<PlantMonitorRecordDO> getMonitorRecordListByType(Integer type);
    
    
    
    /**
     * 获取植物监测记录树结构
     *
     * @param type 监测类型
     * @return 监测记录树结构
     */
    List<PlantMonitorRecordTreeVO> getMonitorRecordTree(Integer type);
    
    /**
     * 生成批量导入模板
     *
     * @param type 监测类型
     * @return Excel模板类
     */
    Class<?> generateBatchImportTemplate(Integer type);
    
    /**
     * 批量导入植物监测记录
     *
     * @param importVOList 导入的监测记录列表
     * @return 导入统计结果
     */
    cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.PlantMonitorRecordImportStatsVO batchImportMonitorRecords(List<PlantMonitorRecordImportVO> importVOList);

    PlantMonitorRecordFixUnboundSiteRespVO fixUnboundRecordSites(@Valid PlantMonitorRecordFixUnboundSiteReqVO reqVO);

    /**
     * 按类型转换监测记录为导出VO
     *
     * @param records 监测记录列表
     * @param type 监测类型
     * @return 导出VO列表
     */
    List<?> convertToExportVOByType(List<PlantMonitorRecordDO> records, Integer type);

    /**
     * 生成动态导出表头
     *
     * @param type 监测类型
     * @param selectedFields 字段编码列表
     * @return EasyExcel 动态表头
     */
    List<List<String>> buildDynamicExportHead(Integer type, List<String> selectedFields);

    /**
     * 生成动态导出数据行
     *
     * @param records 监测记录
     * @param type 监测类型
     * @param selectedFields 字段编码列表
     * @return EasyExcel 动态数据行
     */
    List<List<Object>> buildDynamicExportRows(List<PlantMonitorRecordDO> records, Integer type, List<String> selectedFields);

    /**
     * 按监测类型分组监测记录，用于多 Sheet 导出
     *
     * @param exportReqVO 导出条件
     * @return key 为监测类型，value 为对应记录列表
     */
    Map<Integer, List<PlantMonitorRecordDO>> groupMonitorRecordsForExport(PlantMonitorRecordExportReqVO exportReqVO);

    /**
     * 获取监测记录详情（包含三层从表拼装的 speciesData，用于前端表单回显）
     *
     * @param id 监测记录ID
     * @return 详情响应
     */
    PlantMonitorRecordDetailRespVO getMonitorRecordDetail(Long id);
    
}
