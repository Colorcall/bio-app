package cn.iocoder.yudao.module.plant.controller.admin.monitor;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 植物监测模板")
@RestController
@RequestMapping("/plant/monitor/template")
@Validated
public class PlantMonitorTemplateController {

    @GetMapping("/list-by-type")
    @Operation(summary = "获得指定类型的监测模板列表")
    @Parameter(name = "type", description = "监测类型", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:query')")
    public CommonResult<List<Map<String, Object>>> getTemplateListByType(@RequestParam("type") Integer type) {
        List<Map<String, Object>> templateList = new ArrayList<>();
        
        // 根据类型返回不同的模板数据
        if (type == 1) { // 乔木层
            Map<String, Object> template = new HashMap<>();
            template.put("id", 1);
            template.put("name", "乔木层监测模板");
            template.put("type", 1);
            template.put("typeName", "乔木层");
            template.put("status", 1);
            template.put("remark", "乔木层植物监测标准模板");
            templateList.add(template);
        } else if (type == 2) { // 灌木层
            Map<String, Object> template = new HashMap<>();
            template.put("id", 2);
            template.put("name", "灌木层监测模板");
            template.put("type", 2);
            template.put("typeName", "灌木层");
            template.put("status", 1);
            template.put("remark", "灌木层植物监测标准模板");
            templateList.add(template);
        } else if (type == 3) { // 草本层
            Map<String, Object> template = new HashMap<>();
            template.put("id", 3);
            template.put("name", "草本层监测模板");
            template.put("type", 3);
            template.put("typeName", "草本层");
            template.put("status", 1);
            template.put("remark", "草本层植物监测标准模板");
            templateList.add(template);
        }
        
        return success(templateList);
    }
}
