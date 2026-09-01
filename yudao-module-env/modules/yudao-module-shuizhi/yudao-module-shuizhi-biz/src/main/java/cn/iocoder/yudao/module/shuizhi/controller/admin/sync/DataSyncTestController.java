package cn.iocoder.yudao.module.shuizhi.controller.admin.sync;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.shuizhi.service.sync.DataSyncTestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 数据同步测试控制器 - 用于解决数据同步问题
 */
@Tag(name = "数据同步测试")
@RestController
@RequestMapping("/shuizhi/sync-test")
@Validated
@Slf4j
public class DataSyncTestController {

    @Resource
    private DataSyncTestService dataSyncTestService;

    @PostMapping("/generate-test-data")
    @Operation(summary = "生成测试数据")
    public CommonResult<String> generateTestData() {
        log.info("开始生成测试数据...");
        String result = dataSyncTestService.generateAndSyncTestData();
        return success(result);
    }

    @GetMapping("/check-status")
    @Operation(summary = "检查数据同步状态")
    public CommonResult<String> checkSyncStatus() {
        log.info("检查数据同步状态...");
        String result = dataSyncTestService.checkSyncStatus();
        return success(result);
    }

    @PostMapping("/clean-test-data")
    @Operation(summary = "清理测试数据")
    public CommonResult<String> cleanTestData() {
        log.info("清理测试数据...");
        String result = dataSyncTestService.cleanTestData();
        return success(result);
    }
}
