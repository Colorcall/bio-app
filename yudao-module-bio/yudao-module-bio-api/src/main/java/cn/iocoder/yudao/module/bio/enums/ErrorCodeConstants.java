package cn.iocoder.yudao.module.bio.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * Bio 错误码枚举类
 *
 * bio 系统，使用 1-019-000-000 段
 */
public interface ErrorCodeConstants {

    // ========== 生物分类相关 1-019-000-000 ==========
    ErrorCode KINGDOM_NOT_EXISTS = new ErrorCode(1_019_000_001, "生物界不存在");
    ErrorCode PHYLUM_NOT_EXISTS = new ErrorCode(1_019_000_002, "生物门不存在");
    ErrorCode CLASS_NOT_EXISTS = new ErrorCode(1_019_000_003, "生物纲不存在");
    ErrorCode ORDER_NOT_EXISTS = new ErrorCode(1_019_000_004, "生物目不存在");
    ErrorCode FAMILY_NOT_EXISTS = new ErrorCode(1_019_000_005, "生物科不存在");
    ErrorCode GENUS_NOT_EXISTS = new ErrorCode(1_019_000_006, "生物属不存在");
    
    // ========== 分类信息管理相关 1-019-000-100 ==========
    ErrorCode CLASSIFICATION_NOT_EXISTS = new ErrorCode(1_019_000_100, "分类信息不存在");
    ErrorCode CLASSIFICATION_NAME_DUPLICATE = new ErrorCode(1_019_000_101, "分类名称已存在");
    ErrorCode CLASSIFICATION_CHILDREN_EXISTS = new ErrorCode(1_019_000_102, "存在子分类，无法删除");
    ErrorCode CLASSIFICATION_PARENT_NOT_EXISTS = new ErrorCode(1_019_000_103, "父分类不存在");
    ErrorCode CLASSIFICATION_PARENT_ERROR = new ErrorCode(1_019_000_104, "不能设置自己为父分类");
    ErrorCode CLASSIFICATION_PARENT_IS_CHILD = new ErrorCode(1_019_000_105, "不能设置自己的子分类为父分类");

    // ========== 物种信息相关 1-019-001-000 ==========
    ErrorCode PLANTS_NOT_EXISTS = new ErrorCode(1_019_001_001, "植物不存在");
    ErrorCode ANIMAL_NOT_EXISTS = new ErrorCode(1_019_001_002, "动物不存在");
    ErrorCode FUNGI_NOT_EXISTS = new ErrorCode(1_019_001_003, "真菌不存在");

    // ========== 地理分布相关 1-019-002-000 ==========
    ErrorCode PLANT_DISTRIBUTION_NOT_EXISTS = new ErrorCode(1_019_002_001, "植物分布记录不存在");
    ErrorCode ANIMAL_DISTRIBUTION_NOT_EXISTS = new ErrorCode(1_019_002_002, "动物分布记录不存在");
    ErrorCode FUNGI_DISTRIBUTION_NOT_EXISTS = new ErrorCode(1_019_002_003, "真菌分布记录不存在");

    // ========== 媒体信息相关 1-019-003-000 ==========
    ErrorCode IMAGE_NOT_EXISTS = new ErrorCode(1_019_003_001, "图片不存在");
    ErrorCode VIDEO_NOT_EXISTS = new ErrorCode(1_019_003_002, "视频不存在");
}
