package cn.iocoder.yudao.module.plant.util;

import cn.hutool.json.JSONUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * 植物监测数据转换工具类
 */
public class PlantMonitorDataConvertUtil {

    /**
     * 将Map类型的监测数据转换为JSON字符串
     *
     * @param dataMap 监测数据Map
     * @return JSON字符串
     */
    public static String convertMapToString(Map<String, Object> dataMap) {
        if (dataMap == null) {
            return null;
        }
        return JSONUtil.toJsonStr(dataMap);
    }

    /**
     * 将JSON字符串转换为Map类型的监测数据
     *
     * @param dataString JSON字符串
     * @return 监测数据Map
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> convertStringToMap(String dataString) {
        if (dataString == null || dataString.isEmpty()) {
            return new HashMap<>();
        }
        try {
            return JSONUtil.toBean(dataString, Map.class);
        } catch (Exception e) {
            return new HashMap<>();
        }
    }
}
