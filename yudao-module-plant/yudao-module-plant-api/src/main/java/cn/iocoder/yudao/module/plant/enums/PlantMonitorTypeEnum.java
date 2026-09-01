package cn.iocoder.yudao.module.plant.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 植物监测类型枚举
 */
@Getter
@AllArgsConstructor
public enum PlantMonitorTypeEnum {

    TREE(1, "乔木层"),
    SHRUB(2, "灌木层"),
    HERB(3, "草本层");

    /**
     * 类型
     */
    private final Integer type;
    /**
     * 描述
     */
    private final String description;

}
