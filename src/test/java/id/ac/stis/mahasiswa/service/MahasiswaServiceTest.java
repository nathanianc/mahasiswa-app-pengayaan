package id.ac.stis.mahasiswa.service;

import id.ac.stis.mahasiswa.dto.JurusanCount;
import id.ac.stis.mahasiswa.entity.Mahasiswa;
import id.ac.stis.mahasiswa.repository.MahasiswaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MahasiswaServiceTest {

    @Mock
    private MahasiswaRepository repository;

    @InjectMocks
    private MahasiswaService service;

    private Mahasiswa buat(String nim, String nama, String jurusan) {
        Mahasiswa m = new Mahasiswa();
        m.setNim(nim);
        m.setNama(nama);
        m.setJurusan(jurusan);
        m.setTanggalLahir(LocalDate.of(2003, 5, 17));
        return m;
    }

    // ---------- findByNim ----------

    @Test
    void findByNim_ditemukan_mengembalikanData() {
        Mahasiswa m = buat("222313001", "Budi", "Statistika");
        when(repository.findById("222313001")).thenReturn(Optional.of(m));

        assertSame(m, service.findByNim("222313001"));
    }

    @Test
    void findByNim_tidakAda_melemparNotFound() {
        when(repository.findById("999")).thenReturn(Optional.empty());

        MahasiswaNotFoundException ex = assertThrows(MahasiswaNotFoundException.class,
                () -> service.findByNim("999"));
        assertTrue(ex.getMessage().contains("999"));
    }

    // ---------- existsByNim ----------

    @Test
    void existsByNim_spasiDiabaikan() {
        when(repository.existsById("222313001")).thenReturn(true);

        assertTrue(service.existsByNim("  222313001 "));
    }

    // ---------- create (keunikan NIM) ----------

    @Test
    void create_nimBelumAda_tersimpanDanDirapikan() {
        Mahasiswa m = buat("  222313001 ", " Budi ", " Statistika ");
        when(repository.existsById("222313001")).thenReturn(false);
        when(repository.saveAndFlush(m)).thenReturn(m);

        Mahasiswa hasil = service.create(m);

        assertEquals("222313001", hasil.getNim());
        assertEquals("Budi", hasil.getNama());
        assertEquals("Statistika", hasil.getJurusan());
        verify(repository).saveAndFlush(m);
    }

    @Test
    void create_nimSudahAda_melemparDuplicateDanTidakMenyimpan() {
        when(repository.existsById("222313001")).thenReturn(true);

        assertThrows(DuplicateNimException.class,
                () -> service.create(buat("222313001", "Budi", "Statistika")));

        verify(repository, never()).saveAndFlush(any(Mahasiswa.class));
    }

    @Test
    void create_nimDenganSpasiTetapTerdeteksiGanda() {
        // " 222313001" setelah dirapikan sama dengan NIM yang sudah ada
        when(repository.existsById("222313001")).thenReturn(true);

        assertThrows(DuplicateNimException.class,
                () -> service.create(buat(" 222313001", "Budi", "Statistika")));
    }

    @Test
    void create_requestBalapan_errorDatabaseDiubahJadiDuplicate() {
        when(repository.existsById("222313001")).thenReturn(false);
        when(repository.saveAndFlush(any(Mahasiswa.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key"));

        assertThrows(DuplicateNimException.class,
                () -> service.create(buat("222313001", "Budi", "Statistika")));
    }

    // ---------- save (update) ----------

    @Test
    void save_merapikanSpasiLaluMenyimpan() {
        Mahasiswa m = buat("222313001", " Budi ", " Statistika ");
        when(repository.save(m)).thenReturn(m);

        Mahasiswa hasil = service.save(m);

        assertEquals("Budi", hasil.getNama());
        assertEquals("Statistika", hasil.getJurusan());
        verify(repository).save(m);
    }

    // ---------- delete ----------

    @Test
    void deleteByNim_adaData_menghapus() {
        Mahasiswa m = buat("222313001", "Budi", "Statistika");
        when(repository.findById("222313001")).thenReturn(Optional.of(m));

        service.deleteByNim("222313001");

        verify(repository).delete(m);
    }

    @Test
    void deleteByNim_tidakAda_melemparNotFoundDanTidakMenghapus() {
        when(repository.findById("999")).thenReturn(Optional.empty());

        assertThrows(MahasiswaNotFoundException.class, () -> service.deleteByNim("999"));

        verify(repository, never()).delete(any(Mahasiswa.class));
    }

    // ---------- pagination, pencarian, dashboard ----------

    @Test
    void findAll_meneruskanPageableKeRepository() {
        Pageable pageable = PageRequest.of(1, 5);
        Page<Mahasiswa> halaman = new PageImpl<>(List.of(buat("1", "A", "S")), pageable, 6);
        when(repository.findAll(pageable)).thenReturn(halaman);

        assertSame(halaman, service.findAll(pageable));
    }

    @Test
    void search_memakaiKeywordUntukNimDanNama() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Mahasiswa> halaman = new PageImpl<>(List.of(buat("1", "Budi", "S")), pageable, 1);
        when(repository.findByNimContainingIgnoreCaseOrNamaContainingIgnoreCase("bud", "bud", pageable))
                .thenReturn(halaman);

        assertSame(halaman, service.search("bud", pageable));
    }

    @Test
    void countPerJurusan_meneruskanHasilRepository() {
        List<JurusanCount> data = List.of(new JurusanCount("Statistika", 3L), new JurusanCount("Komputasi", 2L));
        when(repository.countPerJurusan()).thenReturn(data);

        assertSame(data, service.countPerJurusan());
    }
}
