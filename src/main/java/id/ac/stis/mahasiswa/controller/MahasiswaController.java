package id.ac.stis.mahasiswa.controller;

import id.ac.stis.mahasiswa.entity.Mahasiswa;
import id.ac.stis.mahasiswa.service.DuplicateNimException;
import id.ac.stis.mahasiswa.service.MahasiswaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Set;

@Controller
@RequestMapping("/mahasiswa")
public class MahasiswaController {

    static final String PESAN_NIM_GANDA = "NIM sudah digunakan, silakan pakai NIM lain";

    private static final List<Integer> SIZE_OPTIONS = List.of(5, 10, 25, 50);
    private static final int DEFAULT_SIZE = 10;
    // Whitelist kolom yang boleh dipakai untuk sorting (jangan percaya input dari URL)
    private static final Set<String> SORTABLE = Set.of("nim", "nama", "jurusan", "tanggalLahir");

    private final MahasiswaService service;

    public MahasiswaController(MahasiswaService service) {
        this.service = service;
    }

    // ===== READ: daftar + pencarian + pagination + sorting =====
    @GetMapping
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(defaultValue = "nim") String sort,
                       @RequestParam(defaultValue = "asc") String dir,
                       Model model) {

        // Rapikan parameter: nilai aneh dari URL dikembalikan ke default
        String sortField = SORTABLE.contains(sort) ? sort : "nim";
        Sort.Direction direction = "desc".equalsIgnoreCase(dir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        int pageSize = SIZE_OPTIONS.contains(size) ? size : DEFAULT_SIZE;
        String kw = keyword == null ? "" : keyword.trim();

        // NIM dijadikan urutan kedua supaya urutan antar-halaman stabil
        // (kalau banyak jurusan sama, tanpa ini baris bisa "loncat" antar halaman)
        Sort sorting = Sort.by(direction, sortField);
        if (!sortField.equals("nim")) {
            sorting = sorting.and(Sort.by(Sort.Direction.ASC, "nim"));
        }

        Page<Mahasiswa> result = fetch(kw, PageRequest.of(Math.max(page, 0), pageSize, sorting));
        // Minta halaman di luar jangkauan (mis. ketik page=99)? Tampilkan halaman terakhir.
        if (result.getTotalPages() > 0 && result.getNumber() >= result.getTotalPages()) {
            result = fetch(kw, PageRequest.of(result.getTotalPages() - 1, pageSize, sorting));
        }

        int current = result.getNumber();
        int total = result.getTotalPages();
        int from = result.getNumberOfElements() == 0 ? 0 : current * pageSize + 1;
        int to = result.getNumberOfElements() == 0 ? 0 : from + result.getNumberOfElements() - 1;

        model.addAttribute("mahasiswaList", result.getContent());
        model.addAttribute("currentPage", current);
        model.addAttribute("totalPages", total);
        model.addAttribute("totalItems", result.getTotalElements());
        model.addAttribute("startPage", Math.max(0, current - 2));
        model.addAttribute("endPage", Math.min(total - 1, current + 2));
        model.addAttribute("fromItem", from);
        model.addAttribute("toItem", to);
        model.addAttribute("size", pageSize);
        model.addAttribute("sizeOptions", SIZE_OPTIONS);
        model.addAttribute("sort", sortField);
        model.addAttribute("dir", direction == Sort.Direction.DESC ? "desc" : "asc");
        model.addAttribute("keyword", kw);
        return "mahasiswa/list";
    }

    private Page<Mahasiswa> fetch(String keyword, Pageable pageable) {
        return keyword.isEmpty() ? service.findAll(pageable) : service.search(keyword, pageable);
    }

    // ===== CREATE: tampilkan form tambah =====
    @GetMapping("/baru")
    public String createForm(Model model) {
        model.addAttribute("mahasiswa", new Mahasiswa());
        model.addAttribute("formTitle", "Tambah Mahasiswa");
        model.addAttribute("isEdit", false);
        return "mahasiswa/form";
    }

    // ===== CREATE: simpan data baru (cek NIM ganda) =====
    @PostMapping
    public String create(@Valid @ModelAttribute("mahasiswa") Mahasiswa mahasiswa,
                         BindingResult result,
                         Model model,
                         RedirectAttributes redirect) {

        // Cek awal supaya semua error (termasuk NIM ganda) tampil sekaligus di form
        if (!result.hasFieldErrors("nim") && service.existsByNim(mahasiswa.getNim())) {
            result.rejectValue("nim", "duplicate", PESAN_NIM_GANDA);
        }

        if (!result.hasErrors()) {
            try {
                service.create(mahasiswa);
                redirect.addFlashAttribute("success", "Data mahasiswa berhasil disimpan.");
                return "redirect:/mahasiswa";
            } catch (DuplicateNimException ex) {
                // Jaring pengaman: NIM bisa saja keburu dipakai request lain
                result.rejectValue("nim", "duplicate", PESAN_NIM_GANDA);
            }
        }

        model.addAttribute("formTitle", "Tambah Mahasiswa");
        model.addAttribute("isEdit", false);
        return "mahasiswa/form";
    }

    // ===== READ: detail =====
    @GetMapping("/{nim}")
    public String detail(@PathVariable String nim, Model model) {
        model.addAttribute("mahasiswa", service.findByNim(nim));
        return "mahasiswa/detail";
    }

    // ===== UPDATE: tampilkan form edit =====
    @GetMapping("/{nim}/edit")
    public String editForm(@PathVariable String nim, Model model) {
        model.addAttribute("mahasiswa", service.findByNim(nim));
        model.addAttribute("formTitle", "Edit Mahasiswa");
        model.addAttribute("isEdit", true);
        return "mahasiswa/form";
    }

    // ===== UPDATE: simpan perubahan (NIM dari URL, tidak bisa diganti) =====
    @PostMapping("/{nim}")
    public String update(@PathVariable String nim,
                         @Valid @ModelAttribute("mahasiswa") Mahasiswa mahasiswa,
                         BindingResult result,
                         Model model,
                         RedirectAttributes redirect) {

        mahasiswa.setNim(nim);   // abaikan NIM dari form, pakai NIM di URL

        if (result.hasErrors()) {
            model.addAttribute("formTitle", "Edit Mahasiswa");
            model.addAttribute("isEdit", true);
            return "mahasiswa/form";
        }

        service.findByNim(nim);  // pastikan datanya ada (kalau tidak → error 404)
        service.save(mahasiswa);
        redirect.addFlashAttribute("success", "Data mahasiswa berhasil diperbarui.");
        return "redirect:/mahasiswa";
    }

    // ===== DELETE =====
    @PostMapping("/{nim}/hapus")
    public String delete(@PathVariable String nim, RedirectAttributes redirect) {
        service.deleteByNim(nim);
        redirect.addFlashAttribute("success", "Data mahasiswa berhasil dihapus.");
        return "redirect:/mahasiswa";
    }
}
