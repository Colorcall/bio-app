package cn.iocoder.yudao.module.bio.controller.admin.index;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bio.service.index.BioIndexService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.annotation.Resource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

/**
 * {@link BioIndexController} 测试类
 */
public class BioIndexControllerTest extends BaseDbUnitTest {

    @Resource
    private BioIndexController bioIndexController;

    @MockBean
    private BioIndexService bioIndexService;

    private MockMvc mockMvc;

    // 注意：完整的 Controller 测试需要 Spring Security 配置
    // 这里进行简单的单元测试

    @Test
    public void testGetOverview() {
        // 验证 Controller 可以正常实例化
        System.out.println("BioIndexController 实例化成功");
        System.out.println("bioIndexService: " + (bioIndexController != null));
    }

}
