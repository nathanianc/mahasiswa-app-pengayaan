package id.ac.stis.mahasiswa.controller;

import id.ac.stis.mahasiswa.entity.Mahasiswa;
import id.ac.stis.mahasiswa.service.DuplicateNimException;
import id.ac.stis.mahasiswa.service.MahasiswaNotFoundException;
import id.ac.stis.mahasiswa.service.MahasiswaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Test controller tanpa menjalankan seluruh aplikasi: service di-mock,
 * MockMvc "standalone" cuma memuat controller + exception handler.
 */
@ExtendWith(MockitoExtension.class)
class MahasiswaControllerTest {

    @Mock
    private MahasiswaService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MahasiswaController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setViewResolvers(new InternalResourceViewResolver("/WEB-INF/views/", ".html"))
                .build();
    }

    private Mahasiswa buat(String nim, String nama, String jurusan) {
        Mahasiswa m = new Mahasiswa();
        m.setNim(nim);
        m.setNama(nama);
        m.setJurusan(jurusan);
        m.setTanggalLahir(LocalDate.of(2003, 5, 17));
        return m;
    }

    private Pageable tangkapPageableFindAll() {
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(service).findAll(captor.capture());
        return captor.getValue();
    }

    // ================= daftar: pagination & sorting =================

    @Test
    void daftar_default_urutNimAscHalamanPertamaUkuran10() throws Exception {
        Page<Mahasiswa> halaman = new PageImpl<>(
                List.of(buat("1", "Ani", "S"), buat("2", "Budi", "S")), PageRequest.of(0, 10), 2);
        when(service.findAll(any(Pageable.class))).thenReturn(halaman);

        mockMvc.perform(get("/mahasiswa"))
                .andExpect(status().isOk())
                .andExpect(view().name("mahasiswa/list"))
                .andExpect(model().attribute("mahasiswaList", hasSize(2)))
                .andExpect(model().attribute("sort", "nim"))
                .andExpect(model().attribute("dir", "asc"))
                .andExpect(model().attribute("size", 10))
                .andExpect(model().attribute("currentPage", 0))
                .andExpect(model().attribute("totalPages", 1))
                .andExpect(model().attribute("totalItems", 2L))
                .andExpect(model().attribute("fromItem", 1))
                .andExpect(model().attribute("toItem", 2));

        Pageable pageable = tangkapPageableFindAll();
        assertEquals(0, pageable.getPageNumber());
        assertEquals(10, pageable.getPageSize());
        assertEquals(Sort.by(Sort.Direction.ASC, "nim"), pageable.getSort());
    }

    @Test
    void daftar_sortNamaDesc_nimJadiUrutanKedua() throws Exception {
        when(service.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(buat("1", "Ani", "S")), PageRequest.of(2, 5), 11));

        mockMvc.perform(get("/mahasiswa")
                        .param("sort", "nama").param("dir", "desc")
                        .param("size", "5").param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("sort", "nama"))
                .andExpect(model().attribute("dir", "desc"))
                .andExpect(model().attribute("currentPage", 2))
                .andExpect(model().attribute("totalPages", 3));

        Pageable pageable = tangkapPageableFindAll();
        assertEquals(2, pageable.getPageNumber());
        assertEquals(5, pageable.getPageSize());
        assertEquals(Sort.by(Sort.Direction.DESC, "nama").and(Sort.by(Sort.Direction.ASC, "nim")),
                pageable.getSort());
    }

    @Test
    void daftar_parameterAneh_kembaliKeDefault() throws Exception {
        when(service.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.<Mahasiswa>of(), PageRequest.of(0, 10), 0));

        mockMvc.perform(get("/mahasiswa")
                        .param("sort", "password; DROP TABLE mahasiswa")
                        .param("size", "9999")
                        .param("page", "-3"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("sort", "nim"))
                .andExpect(model().attribute("size", 10));

        Pageable pageable = tangkapPageableFindAll();
        assertEquals(0, pageable.getPageNumber());
        assertEquals(10, pageable.getPageSize());
        assertEquals(Sort.by(Sort.Direction.ASC, "nim"), pageable.getSort());
    }

    @Test
    void daftar_denganKeyword_memanggilSearch() throws Exception {
        when(service.search(eq("bud"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(buat("2", "Budi", "S")), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/mahasiswa").param("keyword", "  bud "))
                .andExpect(status().isOk())
                .andExpect(model().attribute("keyword", "bud"))
                .andExpect(model().attribute("mahasiswaList", hasSize(1)));

        verify(service, never()).findAll(any(Pageable.class));
    }

    @Test
    void daftar_halamanMelebihiBatas_menampilkanHalamanTerakhir() throws Exception {
        Page<Mahasiswa> kosong = new PageImpl<Mahasiswa>(List.of(), PageRequest.of(9, 10), 12);
        Page<Mahasiswa> terakhir = new PageImpl<>(
                List.of(buat("11", "K", "S"), buat("12", "L", "S")), PageRequest.of(1, 10), 12);
        when(service.findAll(any(Pageable.class))).thenReturn(kosong, terakhir);

        mockMvc.perform(get("/mahasiswa").param("page", "9"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("currentPage", 1))
                .andExpect(model().attribute("mahasiswaList", hasSize(2)))
                .andExpect(model().attribute("fromItem", 11))
                .andExpect(model().attribute("toItem", 12));

        verify(service, times(2)).findAll(any(Pageable.class));
    }

    // ================= tambah: validasi & keunikan NIM =================

    @Test
    void tambah_dataValid_redirectDenganPesanSukses() throws Exception {
        mockMvc.perform(post("/mahasiswa")
                        .param("nim", "222313001").param("nama", "Budi")
                        .param("jurusan", "Statistika").param("tanggalLahir", "2003-05-17"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mahasiswa"))
                .andExpect(flash().attributeExists("success"));

        verify(service).create(any(Mahasiswa.class));
    }

    @Test
    void tambah_nimSudahDipakai_kembaliKeFormDenganPesanError() throws Exception {
        when(service.existsByNim("222313001")).thenReturn(true);

        mockMvc.perform(post("/mahasiswa")
                        .param("nim", "222313001").param("nama", "Budi")
                        .param("jurusan", "Statistika").param("tanggalLahir", "2003-05-17"))
                .andExpect(status().isOk())
                .andExpect(view().name("mahasiswa/form"))
                .andExpect(model().attributeHasFieldErrorCode("mahasiswa", "nim", "duplicate"))
                .andExpect(model().attribute("isEdit", false));

        verify(service, never()).create(any(Mahasiswa.class));
    }

    @Test
    void tambah_nimKeburuDipakaiRequestLain_tetapDitolakDenganBaik() throws Exception {
        // Lolos cek awal, tapi service.create menemukan NIM ganda (kasus balapan)
        when(service.create(any(Mahasiswa.class))).thenThrow(new DuplicateNimException("222313001"));

        mockMvc.perform(post("/mahasiswa")
                        .param("nim", "222313001").param("nama", "Budi")
                        .param("jurusan", "Statistika").param("tanggalLahir", "2003-05-17"))
                .andExpect(status().isOk())
                .andExpect(view().name("mahasiswa/form"))
                .andExpect(model().attributeHasFieldErrorCode("mahasiswa", "nim", "duplicate"));
    }

    @Test
    void tambah_dataTidakLengkap_kembaliKeFormDenganErrorValidasi() throws Exception {
        mockMvc.perform(post("/mahasiswa")
                        .param("nim", "222313001").param("nama", "")
                        .param("jurusan", "Statistika").param("tanggalLahir", "2003-05-17"))
                .andExpect(status().isOk())
                .andExpect(view().name("mahasiswa/form"))
                .andExpect(model().attributeHasFieldErrors("mahasiswa", "nama"));

        verify(service, never()).create(any(Mahasiswa.class));
    }

    @Test
    void tambah_nimKosong_tidakMengecekDuplikasi() throws Exception {
        mockMvc.perform(post("/mahasiswa")
                        .param("nim", "").param("nama", "Budi")
                        .param("jurusan", "Statistika").param("tanggalLahir", "2003-05-17"))
                .andExpect(model().attributeHasFieldErrors("mahasiswa", "nim"));

        verify(service, never()).existsByNim(any());
    }

    @Test
    void formTambah_menampilkanFormKosong() throws Exception {
        mockMvc.perform(get("/mahasiswa/baru"))
                .andExpect(status().isOk())
                .andExpect(view().name("mahasiswa/form"))
                .andExpect(model().attribute("isEdit", false));
    }

    // ================= detail, edit, hapus =================

    @Test
    void detail_ditemukan_menampilkanHalamanDetail() throws Exception {
        when(service.findByNim("222313001")).thenReturn(buat("222313001", "Budi", "Statistika"));

        mockMvc.perform(get("/mahasiswa/222313001"))
                .andExpect(status().isOk())
                .andExpect(view().name("mahasiswa/detail"))
                .andExpect(model().attributeExists("mahasiswa"));
    }

    @Test
    void detail_tidakAda_menampilkan404() throws Exception {
        when(service.findByNim("999"))
                .thenThrow(new MahasiswaNotFoundException("Mahasiswa tidak ditemukan: 999"));

        mockMvc.perform(get("/mahasiswa/999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(model().attribute("message", "Mahasiswa tidak ditemukan: 999"));
    }

    @Test
    void formEdit_menampilkanFormModeEdit() throws Exception {
        when(service.findByNim("222313001")).thenReturn(buat("222313001", "Budi", "Statistika"));

        mockMvc.perform(get("/mahasiswa/222313001/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("mahasiswa/form"))
                .andExpect(model().attribute("isEdit", true));
    }

    @Test
    void edit_nimDiambilDariUrlBukanDariForm() throws Exception {
        mockMvc.perform(post("/mahasiswa/222313001")
                        .param("nim", "NIM-PALSU").param("nama", "Budi Baru")
                        .param("jurusan", "Statistika").param("tanggalLahir", "2003-05-17"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mahasiswa"))
                .andExpect(flash().attributeExists("success"));

        ArgumentCaptor<Mahasiswa> captor = ArgumentCaptor.forClass(Mahasiswa.class);
        verify(service).save(captor.capture());
        assertEquals("222313001", captor.getValue().getNim());
        assertEquals("Budi Baru", captor.getValue().getNama());
    }

    @Test
    void edit_dataTidakValid_kembaliKeFormModeEdit() throws Exception {
        mockMvc.perform(post("/mahasiswa/222313001")
                        .param("nama", "").param("jurusan", "Statistika")
                        .param("tanggalLahir", "2003-05-17"))
                .andExpect(status().isOk())
                .andExpect(view().name("mahasiswa/form"))
                .andExpect(model().attribute("isEdit", true))
                .andExpect(model().attributeHasFieldErrors("mahasiswa", "nama"));

        verify(service, never()).save(any(Mahasiswa.class));
    }

    @Test
    void hapus_memanggilServiceLaluRedirect() throws Exception {
        mockMvc.perform(post("/mahasiswa/222313001/hapus"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mahasiswa"))
                .andExpect(flash().attributeExists("success"));

        verify(service).deleteByNim("222313001");
    }

    @Test
    void hapus_nimTidakAda_menampilkan404() throws Exception {
        doThrow(new MahasiswaNotFoundException("Mahasiswa tidak ditemukan: 999"))
                .when(service).deleteByNim("999");

        mockMvc.perform(post("/mahasiswa/999/hapus"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }
}
