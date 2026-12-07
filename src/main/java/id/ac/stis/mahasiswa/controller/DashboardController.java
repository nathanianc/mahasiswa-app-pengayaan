package id.ac.stis.mahasiswa.controller;

import id.ac.stis.mahasiswa.dto.JurusanCount;
import id.ac.stis.mahasiswa.service.MahasiswaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class DashboardController {

    private final MahasiswaService service;

    public DashboardController(MahasiswaService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<JurusanCount> rows = service.countPerJurusan();
        long total = rows.stream().mapToLong(JurusanCount::getJumlah).sum();

        model.addAttribute("rows", rows);
        model.addAttribute("totalMahasiswa", total);
        model.addAttribute("totalJurusan", rows.size());
        return "dashboard";
    }
}
