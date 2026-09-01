package cn.iocoder.yudao.module.meteorology.controller.admin;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordPageReqVO;
import cn.iocoder.yudao.module.meteorology.dal.dataobject.MeteorologyRecordDO;
import cn.iocoder.yudao.module.meteorology.service.MeteorologyRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 气象监测记录")
@RestController
@RequestMapping("/meteorology")
@Validated
public class MeteorologyGeneralController {

    @Resource
    private MeteorologyRecordService meteorologyRecordService;

    @GetMapping("/page")
    @Operation(summary = "获得气象监测记录分页")
    @PreAuthorize("@ss.hasPermission('meteorology:read')")
    public CommonResult<PageResult<MeteorologyRecordDO>> getPage(@Valid MeteorologyRecordPageReqVO pageReqVO) {
        PageResult<MeteorologyRecordDO> pageResult = meteorologyRecordService.getPage(pageReqVO);
        return success(pageResult);
    }

    @GetMapping("/list")
    @Operation(summary = "获得气象监测记录列表")
    @PreAuthorize("@ss.hasPermission('meteorology:read')")
    public CommonResult<List<MeteorologyRecordDO>> getList(@Valid MeteorologyRecordPageReqVO reqVO) {
        List<MeteorologyRecordDO> list = meteorologyRecordService.getList(reqVO);
        return success(list);
    }

    @PostMapping("/sync")
    @Operation(summary = "同步气象数据从外部API")
    @PreAuthorize("@ss.hasPermission('meteorology:sync')")
    public CommonResult<Integer> syncMeteorologyFromExternalApi(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        int count = meteorologyRecordService.syncMeteorologyFromExternalApi(startTime, endTime);
        return success(count);
    }
}
