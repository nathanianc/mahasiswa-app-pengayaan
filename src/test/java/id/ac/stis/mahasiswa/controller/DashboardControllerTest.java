package id.ac.stis.mahasiswa.controller;

import id.ac.stis.mahasiswa.dto.JurusanCount;
import id.ac.stis.mahasiswa.service.MahasiswaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class DashboardControllerTest {

    @Mock
    private MahasiswaService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DashboardController(service))
                .setViewResolvers(new InternalResourceViewResolver("/WEB-INF/views/", ".html"))
                .build();
    }

    @Test
    void dashboard_menampilkanJumlahPerJurusanDanTotal() throws Exception {
        when(service.countPerJurusan()).thenReturn(List.of(
                new JurusanCount("Statistika", 5L),
                new JurusanCount("Komputasi", 3L)));

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard"))
                .andExpect(model().attribute("rows", hasSize(2)))
                .andExpect(model().attribute("totalMahasiswa", 8L))
                .andExpect(model().attribute("totalJurusan", 2));
    }

    @Test
    void dashboard_belumAdaData_totalNol() throws Exception {
        when(service.countPerJurusan()).thenReturn(List.of());

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalMahasiswa", 0L))
                .andExpect(model().attribute("totalJurusan", 0));
    }
}
