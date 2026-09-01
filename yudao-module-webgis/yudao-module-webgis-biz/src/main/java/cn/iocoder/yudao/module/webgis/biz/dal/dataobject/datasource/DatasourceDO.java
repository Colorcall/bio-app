package cn.iocoder.yudao.module.webgis.biz.dal.dataobject.datasource;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

/**
 * WebGIS 数据源 DO，支持多租户隔离
 * 
 * @author Cascade
 */
@TableName("webgis_datasource")
@KeySequence("webgis_datasource_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DatasourceDO extends TenantBaseDO {

    /**
     * 数据源编号
     */
    @TableId
    private Long id;
    
    /**
     * 数据源名称
     */
    private String name;
    
    /**
     * 数据源类型
     */
    private String type;
    
    /**
     * 连接URL
     */
    private String url;
    
    /**
     * 用户名
     */
    private String username;
    
    /**
     * 密码
     */
    private String password;
    
    /**
     * 其他配置，JSON格式
     */
    private String config;
    
    /**
     * 是否启用
     */
    private Boolean enabled;
    
    /**
     * 测试连接的查询语句
     */
    private String testQuery;
}
