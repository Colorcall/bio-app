package cn.iocoder.yudao.framework.mybatis.core.handler;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 通用参数填充实现类
 *
 * 如果没有显式的对通用参数进行赋值，这里会对通用参数进行填充、赋值
 *
 * @author hexiaowu
 */
public class DefaultDBFieldHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        if (Objects.nonNull(metaObject) && metaObject.getOriginalObject() instanceof BaseDO) {
            BaseDO baseDO = (BaseDO) metaObject.getOriginalObject();

            LocalDateTime current = LocalDateTime.now();
            // 创建时间为空，则以当前时间为插入时间
            if (Objects.isNull(baseDO.getCreateTime())) {
                baseDO.setCreateTime(current);
            }
            // 更新时间为空，则以当前时间为更新时间
            if (Objects.isNull(baseDO.getUpdateTime())) {
                baseDO.setUpdateTime(current);
            }

            // 创建者为空，则以当前登录用户为创建者
            String userIdStr = getLoginUserIdStr();
            if (Objects.isNull(baseDO.getCreator())) {
                baseDO.setCreator(userIdStr);
            }
            // 更新者为空，则以当前登录用户为更新者
            if (Objects.isNull(baseDO.getUpdater())) {
                baseDO.setUpdater(userIdStr);
            }
        }
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        // 更新时间为空，则以当前时间为更新时间
        Object modifyTime = getFieldValByName("updateTime", metaObject);
        if (Objects.isNull(modifyTime)) {
            setFieldValByName("updateTime", LocalDateTime.now(), metaObject);
        }
        // 更新者为空，则以当前登录用户为更新者
        Object updater = getFieldValByName("updater", metaObject);
        if (Objects.isNull(updater)) {
            setFieldValByName("updater", getLoginUserIdStr(), metaObject);
        }
    }

    private static String getLoginUserIdStr() {
        try {
            Long userId = WebFrameworkUtils.getLoginUserId();
            return userId != null ? String.valueOf(userId) : "0";
        } catch (Exception e) {
            return "0";
        }
    }
}
