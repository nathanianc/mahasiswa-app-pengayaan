package id.ac.stis.mahasiswa.repository;

import id.ac.stis.mahasiswa.dto.JurusanCount;
import id.ac.stis.mahasiswa.entity.Mahasiswa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MahasiswaRepository
        extends JpaRepository<Mahasiswa, String> {

    // Pencarian + pagination + sorting (Pageable membawa halaman, ukuran, dan urutan)
    Page<Mahasiswa> findByNimContainingIgnoreCaseOrNamaContainingIgnoreCase(
            String nim, String nama, Pageable pageable
    );

    // Dashboard: jumlah mahasiswa per jurusan (terbanyak dulu, seri diurut abjad)
    @Query("select new id.ac.stis.mahasiswa.dto.JurusanCount(m.jurusan, count(m)) "
            + "from Mahasiswa m group by m.jurusan "
            + "order by count(m) desc, m.jurusan asc")
    List<JurusanCount> countPerJurusan();
}
