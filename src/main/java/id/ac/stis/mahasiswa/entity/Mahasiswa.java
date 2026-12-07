package id.ac.stis.mahasiswa.entity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
@Entity
@Table(name = "mahasiswa")
public class Mahasiswa {
    @Id
    @Column(length = 20)
    @NotBlank(message = "NIM wajib diisi")
    private String nim;

    @NotBlank(message = "Nama wajib diisi")
    @Size(max = 100, message = "Nama maksimal 100 karakter")
    @Column(nullable = false, length = 100)
    private String nama;

    @NotBlank(message = "Jurusan wajib diisi")
    @Column(nullable = false, length = 80)
    private String jurusan;

    @NotNull(message = "Tanggal lahir wajib diisi")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(name = "tanggal_lahir")
    private LocalDate tanggalLahir;

    public Mahasiswa() {}
        public String getNim() { return nim; }
        public void setNim(String nim) { this.nim = nim; }
        public String getNama() { return nama; }
        public void setNama(String nama) { this.nama = nama; }
        public String getJurusan() { return jurusan; }
        public void setJurusan(String jurusan) { this.jurusan = jurusan; }
        public LocalDate getTanggalLahir() { return tanggalLahir; }
        public void setTanggalLahir(LocalDate tanggalLahir) {
            this.tanggalLahir = tanggalLahir;
    }
}