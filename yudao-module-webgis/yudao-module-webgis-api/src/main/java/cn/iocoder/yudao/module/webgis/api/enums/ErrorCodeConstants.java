package cn.iocoder.yudao.module.webgis.api.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * WebGIS 错误码枚举类
 *
 * WebGIS 系统，使用 1-015-000-000 段
 */
public interface ErrorCodeConstants {

    // ========== 地图设置 1-015-000-000 ==========
    ErrorCode MAP_SETTING_NOT_EXISTS = new ErrorCode(1_015_000_001, "地图设置不存在");
    
    // ========== 图层配置 1-015-001-000 ==========
    ErrorCode LAYER_NOT_EXISTS = new ErrorCode(1_015_001_001, "图层不存在");
    ErrorCode LAYER_NAME_DUPLICATE = new ErrorCode(1_015_001_002, "图层名称已存在");

    // ========== 数据源管理 1-015-002-000 ==========
    ErrorCode DATASOURCE_NOT_EXISTS = new ErrorCode(1_015_002_001, "数据源不存在");
    ErrorCode DATASOURCE_CONNECT_FAILED = new ErrorCode(1_015_002_002, "数据源连接失败");
    ErrorCode DATASOURCE_NAME_DUPLICATE = new ErrorCode(1_015_002_003, "数据源名称已存在");
    ErrorCode DATASOURCE_IMPORT_LIST_IS_EMPTY = new ErrorCode(1_015_002_004, "导入数据源列表不能为空");

    // ========== 图层模块 1_015_003_000 ==========
    ErrorCode LAYER_IMPORT_LIST_IS_EMPTY = new ErrorCode(1_015_003_001, "导入图层列表不能为空");

    // ========== 地图设置模块 1_015_004_000 ==========
    ErrorCode MAP_SETTING_IMPORT_LIST_IS_EMPTY = new ErrorCode(1_015_004_001, "导入地图设置列表不能为空");

    // ========== GeoServer 代理 1-015-003-000 ==========
    ErrorCode GEOSERVER_LAYER_PARAMETER_MISSING = new ErrorCode(1_015_003_001, "缺少图层参数");
    ErrorCode GEOSERVER_LAYER_NOT_FOUND = new ErrorCode(1_015_003_002, "图层不存在或无权限访问");
    ErrorCode GEOSERVER_DATASOURCE_NOT_CONFIGURED = new ErrorCode(1_015_003_003, "图层未配置数据源");
    ErrorCode GEOSERVER_TENANT_MISMATCH = new ErrorCode(1_015_003_004, "租户ID不匹配，无权访问该图层");
    ErrorCode GEOSERVER_INVALID_TENANT = new ErrorCode(1_015_003_005, "无效的租户ID");

    // ========== CQL 安全验证 1-015-005-000 ==========
    ErrorCode CQL_FILTER_INVALID = new ErrorCode(1_015_005_001, "CQL过滤条件格式无效");
    ErrorCode CQL_FILTER_TOO_LONG = new ErrorCode(1_015_005_002, "CQL过滤条件过长，最大支持4000字符");
    ErrorCode CQL_FILTER_INJECTION_DETECTED = new ErrorCode(1_015_005_003, "检测到潜在的CQL注入攻击");

    // ========== 文件上传安全 1-015-006-000 ==========
    ErrorCode FILE_TYPE_NOT_ALLOWED = new ErrorCode(1_015_006_001, "不允许的文件类型");
    ErrorCode FILE_SIGNATURE_INVALID = new ErrorCode(1_015_006_002, "文件签名不匹配，可能为伪造文件");
    ErrorCode FILE_NAME_INVALID = new ErrorCode(1_015_006_003, "文件名包含非法字符");

}
