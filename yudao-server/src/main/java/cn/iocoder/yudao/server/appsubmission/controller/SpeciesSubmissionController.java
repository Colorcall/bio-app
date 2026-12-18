package cn.iocoder.yudao.server.appsubmission.controller.admin;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.server.appsubmission.service.SpeciesCatalog;
import cn.iocoder.yudao.server.appsubmission.service.SpeciesPhotos;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/** Query and upload only. Neither operation changes a formal species record. */
@Tag(name = "App 物种名录申请")
@RestController
@RequestMapping("/app/submission/species")
public class SpeciesSubmissionController {
    @Resource private SpeciesCatalog catalog;
    @Resource private SpeciesPhotos photos;

    @GetMapping("/source")
    public CommonResult<Map<String, Object>> source(@RequestParam("kind") String kind, @RequestParam("id") long id) {
        return success(catalog.source(kind, id));
    }

    @GetMapping("/genera")
    public CommonResult<List<Map<String, Object>>> genera(@RequestParam("kind") String kind,
                                                          @RequestParam(value = "q", defaultValue = "") String q) {
        return success(catalog.genera(kind, q));
    }

    @PostMapping("/photo")
    public CommonResult<String> upload(@RequestParam("kind") String kind,
                                       @RequestParam("file") MultipartFile file) throws IOException {
        return success(photos.upload(catalog.readableKind(kind), file));
    }
}
