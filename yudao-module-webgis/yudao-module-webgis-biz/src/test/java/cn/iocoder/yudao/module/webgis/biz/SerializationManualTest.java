package cn.iocoder.yudao.module.webgis.biz;

import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.DatasourceRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingRespVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * WebGIS模块序列化测试
 * 
 * 此类可以通过main方法直接运行，无需依赖完整的Spring环境
 * 用于验证我们对VO类的Serializable实现和Jackson配置是否有效
 */
public class SerializationManualTest {

    private static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    public static void main(String[] args) {
        try {
            System.out.println("===== 开始WebGIS模块序列化测试 =====");
            
            // 测试Java序列化
            testJavaSerialization();
            
            // 测试JSON序列化
            testJsonSerialization();
            
            System.out.println("===== WebGIS模块序列化测试完成 =====");
        } catch (Exception e) {
            System.err.println("测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 测试Java原生序列化 - 验证Serializable接口实现
     */
    private static void testJavaSerialization() throws Exception {
        System.out.println("\n=== 测试Java原生序列化 ===");
        
        // 创建测试对象
        MapSettingRespVO mapSetting = createTestMapSetting();
        LayerRespVO layer = createTestLayer();
        DatasourceRespVO datasource = createTestDatasource();
        
        // 测试序列化
        testSerializable(mapSetting, "MapSettingRespVO");
        testSerializable(layer, "LayerRespVO");
        testSerializable(datasource, "DatasourceRespVO");
    }
    
    /**
     * 测试JSON序列化 - 验证Jackson配置
     */
    private static void testJsonSerialization() throws Exception {
        System.out.println("\n=== 测试JSON序列化 ===");
        
        // 创建测试对象
        MapSettingRespVO mapSetting = createTestMapSetting();
        LayerRespVO layer = createTestLayer();
        DatasourceRespVO datasource = createTestDatasource();
        
        // 配置ObjectMapper - 模拟我们的JacksonConfig
        ObjectMapper objectMapper = createConfiguredMapper();
        
        // 测试序列化和日期格式
        String mapJson = objectMapper.writeValueAsString(mapSetting);
        System.out.println("MapSettingRespVO JSON: " + mapJson);
        validateDateFormat(mapJson);
        
        String layerJson = objectMapper.writeValueAsString(layer);
        System.out.println("LayerRespVO JSON: " + layerJson);
        validateDateFormat(layerJson);
        
        String datasourceJson = objectMapper.writeValueAsString(datasource);
        System.out.println("DatasourceRespVO JSON: " + datasourceJson);
        validateDateFormat(datasourceJson);
    }
    
    /**
     * 测试对象是否可序列化
     */
    private static void testSerializable(Serializable obj, String className) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(obj);
        oos.close();
        
        byte[] serializedData = baos.toByteArray();
        System.out.println(className + " 可以成功序列化，大小: " + serializedData.length + " 字节");
    }
    
    /**
     * 验证日期格式是否正确
     */
    private static void validateDateFormat(String json) {
        // 期望的日期格式: "yyyy-MM-dd HH:mm:ss"
        String expected = "2025-04-20 15:30:45";
        if (json.contains(expected)) {
            System.out.println("✅ 日期格式正确: " + expected);
        } else {
            System.out.println("❌ 日期格式错误，未找到: " + expected);
        }
    }
    
    /**
     * 创建配置好的ObjectMapper
     */
    private static ObjectMapper createConfiguredMapper() {
        ObjectMapper mapper = new ObjectMapper();
        
        // 配置LocalDateTime序列化
        JavaTimeModule timeModule = new JavaTimeModule();
        timeModule.addSerializer(LocalDateTime.class, 
                new LocalDateTimeSerializer(DateTimeFormatter.ofPattern(DATE_TIME_PATTERN)));
        timeModule.addDeserializer(LocalDateTime.class, 
                new LocalDateTimeDeserializer(DateTimeFormatter.ofPattern(DATE_TIME_PATTERN)));
        
        mapper.registerModule(timeModule);
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        
        return mapper;
    }
    
    /**
     * 创建测试用的MapSettingRespVO对象
     */
    private static MapSettingRespVO createTestMapSetting() {
        MapSettingRespVO vo = new MapSettingRespVO();
        vo.setId(1L);
        vo.setName("测试地图");
        vo.setCenterLongitude(116.3);
        vo.setCenterLatitude(39.9);
        vo.setZoomLevel(10);
        vo.setBasemapType("streets");
        vo.setEnabled(true);
        vo.setRemark("测试备注");
        vo.setCreateTime(LocalDateTime.of(2025, 4, 20, 15, 30, 45));
        return vo;
    }
    
    /**
     * 创建测试用的LayerRespVO对象
     */
    private static LayerRespVO createTestLayer() {
        LayerRespVO vo = new LayerRespVO();
        vo.setId(1L);
        vo.setName("测试图层");
        vo.setType("feature");
        vo.setUrl("https://services.arcgisonline.com/arcgis/rest/services/World_Street_Map/MapServer");
        vo.setOrder(1);
        vo.setVisible(true);
        vo.setDatasourceId(1L);
        vo.setCreateTime(LocalDateTime.of(2025, 4, 20, 15, 30, 45));
        return vo;
    }
    
    /**
     * 创建测试用的DatasourceRespVO对象
     */
    private static DatasourceRespVO createTestDatasource() {
        DatasourceRespVO vo = new DatasourceRespVO();
        vo.setId(1L);
        vo.setName("测试数据源");
        vo.setType("postgis");
        vo.setUrl("jdbc:postgresql://localhost:5432/postgis");
        vo.setUsername("postgres");
        vo.setPassword("postgres");
        vo.setEnabled(true);
        vo.setTestQuery("SELECT 1");
        vo.setCreateTime(LocalDateTime.of(2025, 4, 20, 15, 30, 45));
        return vo;
    }
}
