package id.ac.stis.mahasiswa.service;

import id.ac.stis.mahasiswa.dto.JurusanCount;
import id.ac.stis.mahasiswa.entity.Mahasiswa;
import id.ac.stis.mahasiswa.repository.MahasiswaRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class MahasiswaService {

    private final MahasiswaRepository repository;

    public MahasiswaService(MahasiswaRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<Mahasiswa> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<Mahasiswa> search(String keyword, Pageable pageable) {
        return repository.findByNimContainingIgnoreCaseOrNamaContainingIgnoreCase(
                keyword, keyword, pageable
        );
    }

    @Transactional(readOnly = true)
    public Mahasiswa findByNim(String nim) {
        return repository.findById(nim)
                .orElseThrow(() ->
                        new MahasiswaNotFoundException("Mahasiswa tidak ditemukan: " + nim));
    }

    @Transactional(readOnly = true)
    public boolean existsByNim(String nim) {
        return repository.existsById(nim.trim());
    }

    @Transactional(readOnly = true)
    public List<JurusanCount> countPerJurusan() {
        return repository.countPerJurusan();
    }

    /**
     * Tambah mahasiswa baru. Beda dengan save(): kalau NIM sudah ada, ditolak
     * (save() pada primary key yang sudah ada akan menimpa data lama diam-diam).
     */
    public Mahasiswa create(Mahasiswa mahasiswa) {
        rapikan(mahasiswa);
        if (repository.existsById(mahasiswa.getNim())) {
            throw new DuplicateNimException(mahasiswa.getNim());
        }
        try {
            // saveAndFlush: INSERT langsung dijalankan, jadi kalau ada request lain
            // yang menyelip dengan NIM sama, errornya muncul di sini (bukan saat commit).
            return repository.saveAndFlush(mahasiswa);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateNimException(mahasiswa.getNim());
        }
    }

    public Mahasiswa save(Mahasiswa mahasiswa) {
        rapikan(mahasiswa);
        return repository.save(mahasiswa);
    }

    public void deleteByNim(String nim) {
        Mahasiswa mahasiswa = findByNim(nim);
        repository.delete(mahasiswa);
    }

    // Buang spasi depan/belakang supaya " 123" dan "123" tidak dianggap NIM berbeda
    private void rapikan(Mahasiswa m) {
        if (m.getNim() != null) m.setNim(m.getNim().trim());
        if (m.getNama() != null) m.setNama(m.getNama().trim());
        if (m.getJurusan() != null) m.setJurusan(m.getJurusan().trim());
    }
}
