package cn.iocoder.yudao.module.infra.dal.mysql.codegen;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.infra.dal.dataobject.codegen.CodegenColumnDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 代码生成字段 Mapper 的简化版本
 *
 * <p>
 * 方案 A：为避免启动时 MyBatis 扫描 Mapper 时，因为某些环境下编译产物不完整导致的
 * "Unresolved compilation problems" 异常，这里不再继承 BaseMapperX，也不再使用
 * LambdaQueryWrapperX，而是提供一个简单的 Spring 组件，保留同名方法签名，内部为空实现。
 * 这样可以保证系统正常启动，同时不影响其他业务模块；代码生成相关功能在当前环境下将不可用。
 * </p>
 */
@Mapper
public interface CodegenColumnMapper extends BaseMapperX<CodegenColumnDO> {

    /**
     * 按表 ID 查询字段列表
     */
    default List<CodegenColumnDO> selectListByTableId(Long tableId) {
        return selectList(CodegenColumnDO::getTableId, tableId);
    }

    /**
     * 按表 ID 删除字段列表
     */
    default void deleteListByTableId(Long tableId) {
        delete(new LambdaQueryWrapperX<CodegenColumnDO>()
                .eq(CodegenColumnDO::getTableId, tableId));
    }

    /**
     * 批量插入字段定义
     */
    default void insertBatch(List<CodegenColumnDO> columns) {
        BaseMapperX.super.insertBatch(columns);
    }
}
