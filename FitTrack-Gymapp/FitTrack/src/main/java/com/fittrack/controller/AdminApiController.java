package com.fittrack.controller;

import com.fittrack.model.User;
import com.fittrack.model.UserMembership;
import com.fittrack.repository.UserRepository;
import com.fittrack.repository.UserMembershipRepository;
import com.fittrack.service.AdminDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminApiController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserMembershipRepository membershipRepository;

    @Autowired
    private AdminDashboardService adminDashboardService;

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getDashboardSummary() {
        AdminDashboardService.DashboardSummary summary = adminDashboardService.getDashboardSummary();
        List<Map<String, Object>> transactions = summary.recentTransactions().stream()
                .map(this::toTransactionDto)
                .toList();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("totalMembers", summary.totalMembers());
        payload.put("activeMembersCount", summary.activeMembersCount());
        payload.put("inactiveMembersCount", summary.inactiveMembersCount());
        payload.put("totalTransactions", summary.totalTransactions());
        payload.put("totalRevenue", summary.totalRevenue());
        payload.put("recentTransactions", transactions);
        return ResponseEntity.ok(payload);
    }

    private Map<String, Object> toTransactionDto(UserMembership tx) {
        boolean userActive = tx.getUser() != null && !Boolean.TRUE.equals(tx.getUser().getDeleted());
        boolean txActive = userActive && "Aktif".equalsIgnoreCase(tx.getStatus())
                && (tx.getTanggalBerakhir() == null || !tx.getTanggalBerakhir().isBefore(java.time.LocalDate.now()));
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("userId", tx.getUser() != null ? tx.getUser().getId() : null);
        row.put("memberName", tx.getUser() != null ? tx.getUser().getNamaLengkap() : "Member");
        row.put("planName", tx.getPlan() != null ? tx.getPlan().getNamaPaket() : "");
        row.put("metodePembayaran", tx.getMetodePembayaran() != null ? tx.getMetodePembayaran() : "");
        row.put("totalBayar", tx.getTotalBayar() != null ? tx.getTotalBayar() : 0);
        row.put("tanggalMulai", tx.getTanggalMulai() != null ? tx.getTanggalMulai().toString() : "");
        row.put("tanggalBerakhir", tx.getTanggalBerakhir() != null ? tx.getTanggalBerakhir().toString() : "");
        row.put("status", txActive ? "Aktif" : "Berakhir");
        row.put("canDelete", txActive);
        return row;
    }

    @PostMapping("/members")
    public ResponseEntity<?> createMember(@RequestBody Map<String, String> body) {
        String nama = body.getOrDefault("namaLengkap", "").trim();
        String email = body.getOrDefault("email", "").trim().toLowerCase();
        String phone = body.getOrDefault("noTelepon", "").trim();
        String password = body.getOrDefault("password", "member123").trim();

        if (nama.isEmpty() || email.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Nama dan email wajib diisi."));
        }
        if (password.length() < 8) {
            return ResponseEntity.badRequest().body(Map.of("error", "Password minimal 8 karakter."));
        }
        if (userRepository.findByEmail(email) != null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email sudah terdaftar."));
        }

        User u = new User();
        u.setNamaLengkap(nama);
        u.setEmail(email);
        u.setNoTelepon(phone);
        u.setPassword(passwordEncoder.encode(password));
        u.setRole("member");
        userRepository.save(u);

        return ResponseEntity.ok(Map.of("ok", true, "id", u.getId(), "nama", u.getNamaLengkap(), "email", u.getEmail()));
    }

    @DeleteMapping("/members/{id}")
    public ResponseEntity<?> deleteMember(@PathVariable Integer id) {
        if (!adminDashboardService.revokeAndDeleteMember(id)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Map.of("ok", true, "revoked", true));
    }
}
