package cn.iocoder.yudao.module.shuizhi.dal.mysql.sync;

import cn.iocoder.yudao.module.shuizhi.dal.dataobject.waterquality.WaterQualityRecordDO;
import cn.iocoder.yudao.module.sw.dal.dataobject.hydrology.HydrologyRecordDO;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 外部数据查询 Mapper
 * 用于从外部数据库查询监测数据
 */
@Mapper
@DS("external-water-quality")
public interface ExternalDataMapper {

    /**
     * 查询外部水质监测数据
     * @param tableName 表名
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param timeField 时间字段名
     * @return 数据列表
     */
    @Select("SELECT * FROM ${tableName} WHERE ${timeField} BETWEEN #{startTime} AND #{endTime} ORDER BY ${timeField}")
    List<Map<String, Object>> selectExternalWaterQualityData(
            @Param("tableName") String tableName,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("timeField") String timeField
    );

    /**
     * 查询外部水文监测数据
     * @param tableName 表名
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param timeField 时间字段名
     * @return 数据列表
     */
    @Select("SELECT * FROM ${tableName} WHERE ${timeField} BETWEEN #{startTime} AND #{endTime} ORDER BY ${timeField}")
    List<Map<String, Object>> selectExternalHydrologyData(
            @Param("tableName") String tableName,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("timeField") String timeField
    );

    /**
     * 测试外部数据库连接
     * @return 测试结果
     */
    @Select("SELECT 1 as test_result")
    Integer testConnection();

    /**
     * 获取外部数据库表结构信息
     * @param tableName 表名
     * @return 表结构信息
     */
    @Select("DESCRIBE ${tableName}")
    List<Map<String, Object>> getTableStructure(@Param("tableName") String tableName);
}
