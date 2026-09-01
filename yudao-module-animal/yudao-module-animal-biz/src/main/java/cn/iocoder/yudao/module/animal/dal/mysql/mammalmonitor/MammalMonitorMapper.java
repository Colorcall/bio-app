package cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor;

import cn.iocoder.yudao.framework.common.pojo.PageResult;

import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.controller.admin.mammalmonitor.vo.MammalMonitorPageReqVO;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalMonitorDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 兽类监测 Mapper
 *
 * 对应表 monitor_record_main
 */
@Mapper
public interface MammalMonitorMapper extends BaseMapperX<MammalMonitorDO> {

    default PageResult<MammalMonitorDO> selectPage(MammalMonitorPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<MammalMonitorDO>()
                .eqIfPresent(MammalMonitorDO::getId, reqVO.getId())
                .eqIfPresent(MammalMonitorDO::getRecordCode, reqVO.getRecordCode())
                .betweenIfPresent(MammalMonitorDO::getSurveyDate, reqVO.getSurveyDate())
                .eqIfPresent(MammalMonitorDO::getNoteTaker, reqVO.getNoteTaker())
                .eqIfPresent(MammalMonitorDO::getSurveyLocation, reqVO.getSurveyLocation())
                .eqIfPresent(MammalMonitorDO::getSampleLinenumber, reqVO.getSampleLinenumber())
                .eqIfPresent(MammalMonitorDO::getLongitudeLatitudeStartingPointSpline, reqVO.getLongitudeLatitudeStartingPointSpline())
                .eqIfPresent(MammalMonitorDO::getLongitudeLatitudeSampleLineStop, reqVO.getLongitudeLatitudeSampleLineStop())
                .eqIfPresent(MammalMonitorDO::getMonitoringArea, reqVO.getMonitoringArea())
                .eqIfPresent(MammalMonitorDO::getHabitat, reqVO.getHabitat())
                .eqIfPresent(MammalMonitorDO::getWeather, reqVO.getWeather())
                .eqIfPresent(MammalMonitorDO::getNotes, reqVO.getNotes())
                .betweenIfPresent(MammalMonitorDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(MammalMonitorDO::getId));
    }

    /**
     * 根据 recordCode 和 tenantId 查询记录（包含已逻辑删除的），绕过 @TableLogic 过滤
     */
    @Select("SELECT * FROM monitor_record_main " +
            "WHERE record_code = #{recordCode} " +
            "AND ((survey_type = #{surveyType}) OR (survey_type IS NULL AND #{surveyType} IS NULL)) " +
            "AND survey_date = #{surveyDate} " +
            "AND ((note_taker = #{noteTaker}) OR (note_taker IS NULL AND #{noteTaker} IS NULL)) " +
            "AND ((survey_location = #{surveyLocation}) OR (survey_location IS NULL AND #{surveyLocation} IS NULL)) " +
            "AND ((sample_linenumber = #{sampleLinenumber}) OR (sample_linenumber IS NULL AND #{sampleLinenumber} IS NULL)) " +
            "AND tenant_id = #{tenantId} LIMIT 1")
    MammalMonitorDO selectByCompositeKeyIncludeDeleted(@Param("recordCode") String recordCode,
                                                       @Param("surveyType") String surveyType,
                                                       @Param("surveyDate") java.time.LocalDateTime surveyDate,
                                                       @Param("noteTaker") String noteTaker,
                                                       @Param("surveyLocation") String surveyLocation,
                                                       @Param("sampleLinenumber") String sampleLinenumber,
                                                       @Param("tenantId") Long tenantId);

    /**
     * 恢复已逻辑删除的记录（将 deleted 置为 0）
     */
    @Update("UPDATE monitor_record_main SET deleted = 0 WHERE id = #{id}")
    int restoreDeletedById(@Param("id") Long id);

}