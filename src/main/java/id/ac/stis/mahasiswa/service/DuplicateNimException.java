package id.ac.stis.mahasiswa.service;

public class DuplicateNimException extends RuntimeException {
    public DuplicateNimException(String nim) {
        super("NIM sudah digunakan: " + nim);
    }
}
