package cn.iocoder.yudao.module.plant.dal.mysql.species;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.plant.controller.admin.species.vo.PlantSpeciesDetailRespVO;
import cn.iocoder.yudao.module.plant.controller.admin.species.vo.PlantSpeciesRespVO;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * 植物物种 Mapper
 *
 * @author 系统
 */
@Mapper
@Repository
public interface PlantSpeciesMapper extends BaseMapperX<Object> {

    /**
     * 搜索植物物种（从视图查询）
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM PlantSearchView " +
            "WHERE chinese_name LIKE CONCAT('%', #{keyword}, '%') " +
            "OR latin_name LIKE CONCAT('%', #{keyword}, '%') " +
            "OR display_name LIKE CONCAT('%', #{keyword}, '%') " +
            "ORDER BY chinese_name LIMIT 20")
    List<PlantSpeciesRespVO> searchPlantSpecies(@Param("keyword") String keyword);

    /**
     * 调用存储过程查找或创建植物物种
     * 使用 Map 作为参数以支持 OUT 参数 plantId
     * 并忽略租户拦截器的 SQL 解析
     */
    @InterceptorIgnore(tenantLine = "true")
    void findOrCreatePlant(Map<String, Object> params);

    /**
     * 根据ID获取植物物种基本信息
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM PlantSearchView WHERE id = #{id}")
    PlantSpeciesRespVO getPlantSpeciesById(@Param("id") Long id);

    /**
     * 根据ID获取植物物种详细信息
     */
    @InterceptorIgnore(tenantLine = "true")
    PlantSpeciesDetailRespVO getPlantSpeciesDetailById(@Param("id") Long id);
}
