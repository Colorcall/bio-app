package cn.iocoder.yudao.module.plant.controller.admin.quadrat;

import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratSpeciesDO;
import cn.iocoder.yudao.module.plant.service.quadrat.PlantQuadratSpeciesService;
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
class PlantQuadratSpeciesControllerTest {

    private MockMvc mockMvc;

    @InjectMocks
    private PlantQuadratSpeciesController controller;

    @Mock
    private PlantQuadratSpeciesService quadratSpeciesService;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("创建接口 - 最小必填字段应成功")
    void testCreate_minimal_success() throws Exception {
        given(quadratSpeciesService.createQuadratSpecies(any())).willReturn(123L);
        String payload = "{" +
                "\"quadratId\":1," +
                "\"type\":1" +
                "}";

        mockMvc.perform(post("/plant/quadrat-species/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(123));
    }

    @Test
    @DisplayName("查询接口 - 返回200并包含data")
    void testGet_ok() throws Exception {
        PlantQuadratSpeciesDO data = new PlantQuadratSpeciesDO();
        data.setId(321L);
        given(quadratSpeciesService.getQuadratSpecies(eq(321L))).willReturn(data);

        mockMvc.perform(get("/plant/quadrat-species/get")
                        .param("id", "321"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").exists());
    }
}
