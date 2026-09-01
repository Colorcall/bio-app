package cn.iocoder.yudao.module.plant.controller.admin.monitor;

import cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.PlantMonitorRecordDetailRespVO;
import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesHerbMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesShrubMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesTreeMapper;
import cn.iocoder.yudao.module.plant.service.monitor.PlantMonitorRecordService;
import cn.iocoder.yudao.module.plant.service.quadrat.PlantQuadratService;
import cn.iocoder.yudao.module.plant.service.site.PlantMonitorSiteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PlantMonitorRecordControllerTest {

    private MockMvc mockMvc;

    @InjectMocks
    private PlantMonitorRecordController controller;

    @Mock
    private PlantMonitorRecordService monitorRecordService;
    @Mock
    private PlantMonitorSiteService siteService;
    @Mock
    private PlantQuadratService quadratService;
    @Mock
    private PlantMonitorSpeciesTreeMapper speciesTreeMapper;
    @Mock
    private PlantMonitorSpeciesShrubMapper speciesShrubMapper;
    @Mock
    private PlantMonitorSpeciesHerbMapper speciesHerbMapper;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("创建接口 - 仅主表字段（不传 siteId/quadratId）应成功")
    void testCreate_minimalMainFields_success() throws Exception {
        // given
        given(monitorRecordService.createMonitorRecord(any())).willReturn(123L);
        String payload = "{" +
                "\"type\":1," +
                "\"monitorTime\":\"2025-09-11 12:00:00\"," +
                "\"monitorUser\":\"单测\"" +
                "}";

        // when & then
        mockMvc.perform(post("/plant/monitor-record/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(123));
    }

    @Test
    @DisplayName("详情接口 - 返回200并包含data")
    void testDetail_ok() throws Exception {
        // given
        PlantMonitorRecordDetailRespVO vo = new PlantMonitorRecordDetailRespVO();
        given(monitorRecordService.getMonitorRecordDetail(eq(321L))).willReturn(vo);

        // when & then
        mockMvc.perform(get("/plant/monitor-record/detail")
                        .param("id", "321"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").exists());
    }
}
