package id.ac.stis.mahasiswa.repository;

import id.ac.stis.mahasiswa.dto.JurusanCount;
import id.ac.stis.mahasiswa.entity.Mahasiswa;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tes query yang baru ditulis (group by & pagination) ke database H2 sungguhan.
 * @Transactional: data tiap tes otomatis di-rollback.
 */
@SpringBootTest
@Transactional
class MahasiswaRepositoryTest {

    @Autowired
    private MahasiswaRepository repository;

    private Mahasiswa buat(String nim, String nama, String jurusan) {
        Mahasiswa m = new Mahasiswa();
        m.setNim(nim);
        m.setNama(nama);
        m.setJurusan(jurusan);
        m.setTanggalLahir(LocalDate.of(2003, 1, 1));
        return m;
    }

    @BeforeEach
    void isiData() {
        repository.saveAll(List.of(
                buat("001", "Andi", "Statistika"),
                buat("002", "Budi", "Statistika"),
                buat("003", "Citra", "Komputasi"),
                buat("004", "Dina", "Statistika"),
                buat("005", "Eka", "Komputasi"),
                buat("006", "Fajar", "Ekonomi")));
        repository.flush();
    }

    @Test
    void countPerJurusan_dikelompokkanDanTerbanyakDulu() {
        List<JurusanCount> hasil = repository.countPerJurusan();

        assertEquals(3, hasil.size());
        assertEquals("Statistika", hasil.get(0).getJurusan());
        assertEquals(3L, hasil.get(0).getJumlah());
        assertEquals("Komputasi", hasil.get(1).getJurusan());
        assertEquals(2L, hasil.get(1).getJumlah());
        assertEquals("Ekonomi", hasil.get(2).getJurusan());
        assertEquals(1L, hasil.get(2).getJumlah());
    }

    @Test
    void findAll_denganPageable_terbagiDanTerurut() {
        Page<Mahasiswa> halaman2 = repository.findAll(PageRequest.of(1, 4, Sort.by("nama")));

        assertEquals(6, halaman2.getTotalElements());
        assertEquals(2, halaman2.getTotalPages());
        assertEquals(2, halaman2.getContent().size());
        assertEquals("Eka", halaman2.getContent().get(0).getNama());
    }

    @Test
    void cari_denganPageable_cocokNamaTanpaPeduliHurufBesarKecil() {
        Page<Mahasiswa> hasil = repository.findByNimContainingIgnoreCaseOrNamaContainingIgnoreCase(
                "BU", "BU", PageRequest.of(0, 10));

        assertEquals(1, hasil.getTotalElements());
        assertEquals("Budi", hasil.getContent().get(0).getNama());
    }
}
