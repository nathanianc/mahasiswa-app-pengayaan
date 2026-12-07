package id.ac.stis.mahasiswa.service;
public class MahasiswaNotFoundException extends RuntimeException {
    public MahasiswaNotFoundException(String message) {
        super(message);
    }
}