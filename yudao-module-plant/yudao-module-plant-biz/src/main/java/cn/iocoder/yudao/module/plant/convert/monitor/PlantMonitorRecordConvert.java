package cn.iocoder.yudao.module.plant.convert.monitor;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.monitor.PlantMonitorRecordDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 植物监测记录 Convert
 */
@Mapper
public interface PlantMonitorRecordConvert {

    PlantMonitorRecordConvert INSTANCE = Mappers.getMapper(PlantMonitorRecordConvert.class);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "monitorData", ignore = true)
    PlantMonitorRecordDO convert(PlantMonitorRecordCreateReqVO bean);

    @Mapping(target = "monitorData", ignore = true)
    PlantMonitorRecordDO convert(PlantMonitorRecordUpdateReqVO bean);

    @Mapping(target = "monitorUserName", ignore = true)
    @Mapping(target = "plantName", ignore = true) 
    @Mapping(target = "quadratName", ignore = true)
    @Mapping(target = "siteName", ignore = true)
    @Mapping(target = "sampleCode", source = "placeCode")
    PlantMonitorRecordRespVO convert(PlantMonitorRecordDO bean);
    
    /**
     * 按需转换：仅回显主表字段，不再解析 monitorData JSON。
     * 注意：额外的 boolean 参数用于避免被 MapStruct 作为常规映射方法，从而规避歧义报错。
     */
    default PlantMonitorRecordRespVO convertWithMonitorData(PlantMonitorRecordDO bean, boolean parseMonitorData) {
        // 仅基于主表 DO → VO 的映射进行返回，不从 monitorData JSON 中回填任何字段，
        // 避免覆盖主表已有值或出现字符串 "null" 的情况。
        return convert(bean);
    }

    List<PlantMonitorRecordRespVO> convertList(List<PlantMonitorRecordDO> list);

    PageResult<PlantMonitorRecordRespVO> convertPage(PageResult<PlantMonitorRecordDO> page);
    
    /**
     * 批量转换并解析 monitorData
     * 注意：额外的 boolean 参数用于避免被 MapStruct 作为常规集合映射方法，从而规避歧义报错。
     */
    default List<PlantMonitorRecordRespVO> convertListWithMonitorData(List<PlantMonitorRecordDO> list, boolean parseMonitorData) {
        if (list == null) return java.util.Collections.emptyList();
        java.util.List<PlantMonitorRecordRespVO> result = new java.util.ArrayList<>(list.size());
        for (PlantMonitorRecordDO item : list) {
            result.add(convertWithMonitorData(item, parseMonitorData));
        }
        return result;
    }

    @Mapping(target = "monitorUserName", ignore = true)
    @Mapping(target = "plantName", ignore = true)
    @Mapping(target = "quadratName", ignore = true)
    @Mapping(target = "scientificName", ignore = true)
    @Mapping(target = "siteName", ignore = true)
    @Mapping(target = "monitorUserId", ignore = true)
    @Mapping(target = "plantId", ignore = true)
    @Mapping(target = "taskId", ignore = true)
    @Mapping(target = "taskRecordId", ignore = true)
    @Mapping(target = "templateId", ignore = true)
    @Mapping(target = "taskName", ignore = true)
    @Mapping(target = "templateName", ignore = true)
    PlantMonitorRecordExcelVO convertExcel(PlantMonitorRecordDO bean);
    
    List<PlantMonitorRecordExcelVO> convertList02(List<PlantMonitorRecordDO> list);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "monitorUser", source = "surveyPerson")
    @Mapping(target = "monitorTime", source = "surveyDate")
    @Mapping(target = "placeName", ignore = true)
    @Mapping(target = "placeCode", ignore = true)
    @Mapping(target = "quadratCode", ignore = true)
    @Mapping(target = "quadratSize", ignore = true)
    @Mapping(target = "plotArea", ignore = true)
    @Mapping(target = "longitude", ignore = true)
    @Mapping(target = "latitude", ignore = true)
    @Mapping(target = "altitude", ignore = true)
    @Mapping(target = "quadratId", ignore = true)
    @Mapping(target = "samplePhoto", ignore = true)
    @Mapping(target = "siteId", ignore = true)
    @Mapping(target = "weather", source = "weather")
    @Mapping(target = "monitorData", ignore = true)
    PlantMonitorRecordDO convert(PlantMonitorRecordImportVO bean);
    
    @Mapping(target = "monitorUser", source = "surveyPerson")
    @Mapping(target = "monitorTime", source = "surveyDate")
    @Mapping(target = "weather", source = "weather")
    @Mapping(target = "placeName", ignore = true)
    @Mapping(target = "placeCode", ignore = true)
    @Mapping(target = "quadratCode", ignore = true)
    @Mapping(target = "quadratSize", ignore = true)
    @Mapping(target = "plotArea", ignore = true)
    @Mapping(target = "longitude", ignore = true)
    @Mapping(target = "latitude", ignore = true)
    @Mapping(target = "altitude", ignore = true)
    @Mapping(target = "quadratId", ignore = true)
    @Mapping(target = "samplePhoto", ignore = true)
    @Mapping(target = "siteId", ignore = true)
    @Mapping(target = "monitorData", ignore = true)
    @Mapping(target = "monitorDataObj", ignore = true)
    PlantMonitorRecordCreateReqVO convertImportVO(PlantMonitorRecordImportVO bean);
    
    List<PlantMonitorRecordDO> convertList03(List<PlantMonitorRecordImportVO> list);
    

}
