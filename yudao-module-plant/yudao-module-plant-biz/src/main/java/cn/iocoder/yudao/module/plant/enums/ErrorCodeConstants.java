package cn.iocoder.yudao.module.plant.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * 植物监测模块的错误码枚举类
 *
 * 植物监测模块，使用 1-024-000-000 段
 */
public interface ErrorCodeConstants {

    // ========== 监测点位相关 ==========
    ErrorCode PLANT_MONITOR_SITE_NOT_EXISTS = new ErrorCode(1024000001, "监测点位不存在");
    ErrorCode PLANT_MONITOR_SITE_CODE_DUPLICATE = new ErrorCode(1024000002, "监测点位编码已存在");
    ErrorCode PLANT_MONITOR_SITE_TYPE_CHANGE_FORBIDDEN = new ErrorCode(1024000003, "该样地已有监测记录，不允许修改监测类型");
    ErrorCode PLANT_MONITOR_RECORD_TYPE_MISMATCH_SITE = new ErrorCode(1024000004, "监测记录类型与样地类型不一致");
    ErrorCode PLANT_MONITOR_SITE_HAS_QUADRATS = new ErrorCode(1024000005, "该样地下已有样方，请确认是否同步删除样方");

    // ========== 样方相关 ==========
    ErrorCode PLANT_QUADRAT_NOT_EXISTS = new ErrorCode(1024000101, "样方不存在");
    ErrorCode PLANT_QUADRAT_CODE_DUPLICATE = new ErrorCode(1024000102, "样方编码已存在");
    ErrorCode PLANT_QUADRAT_SPECIES_NOT_EXISTS = new ErrorCode(1024000103, "样方物种清单不存在");
    ErrorCode PLANT_QUADRAT_SPECIES_EXISTS = new ErrorCode(1024000104, "样方物种清单已存在");

    // ========== 监测任务相关 ==========
    ErrorCode PLANT_MONITOR_TASK_NOT_EXISTS = new ErrorCode(1024000201, "监测任务不存在");
    ErrorCode PLANT_MONITOR_TASK_CODE_DUPLICATE = new ErrorCode(1024000202, "监测任务编码已存在");
    ErrorCode PLANT_MONITOR_TASK_HAS_RECORDS = new ErrorCode(1024000203, "监测任务已有执行记录，不能删除");
    ErrorCode PLANT_MONITOR_TASK_STATUS_ERROR = new ErrorCode(1024000204, "监测任务状态错误");

    // ========== 监测任务记录相关 ==========
    ErrorCode PLANT_MONITOR_TASK_RECORD_NOT_EXISTS = new ErrorCode(1024000301, "监测任务记录不存在");
    ErrorCode PLANT_MONITOR_TASK_RECORD_CANNOT_UPDATE = new ErrorCode(1024000302, "监测任务记录已完成，不能修改");
    ErrorCode PLANT_MONITOR_TASK_RECORD_CANNOT_DELETE = new ErrorCode(1024000303, "监测任务记录已完成，不能删除");

    // ========== 监测记录相关 ==========
    ErrorCode PLANT_MONITOR_RECORD_NOT_EXISTS = new ErrorCode(1024000401, "监测记录不存在");
    ErrorCode PLANT_MONITOR_RECORD_SITE_QUADRAT_MISMATCH = new ErrorCode(1024000402, "监测点位与样方不匹配");
    ErrorCode PLANT_MONITOR_RECORD_CANNOT_DELETE = new ErrorCode(1024000403, "监测记录已关联任务，不能删除");
    ErrorCode PLANT_MONITOR_RECORD_DATA_INVALID = new ErrorCode(1024000404, "监测数据格式不正确");

    // ========== 植物相关 ==========
    ErrorCode PLANT_NOT_EXISTS = new ErrorCode(1024000501, "植物不存在");

    // ========== 分层物种监测数据相关 ==========
    ErrorCode PLANT_MONITOR_SPECIES_TREE_NOT_EXISTS = new ErrorCode(1024000601, "乔木层物种监测数据不存在");
    ErrorCode PLANT_MONITOR_SPECIES_SHRUB_NOT_EXISTS = new ErrorCode(1024000602, "灌木层物种监测数据不存在");
    ErrorCode PLANT_MONITOR_SPECIES_HERB_NOT_EXISTS = new ErrorCode(1024000603, "草本层物种监测数据不存在");
    
}
