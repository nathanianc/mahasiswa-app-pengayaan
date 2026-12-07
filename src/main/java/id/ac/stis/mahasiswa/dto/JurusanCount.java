package id.ac.stis.mahasiswa.dto;

/** Hasil agregasi: berapa mahasiswa di satu jurusan (dipakai dashboard). */
public class JurusanCount {

    private final String jurusan;
    private final Long jumlah;

    public JurusanCount(String jurusan, Long jumlah) {
        this.jurusan = jurusan;
        this.jumlah = jumlah;
    }

    public String getJurusan() { return jurusan; }
    public Long getJumlah() { return jumlah; }
}
