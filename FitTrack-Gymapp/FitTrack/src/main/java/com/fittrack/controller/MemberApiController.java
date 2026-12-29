package com.fittrack.controller;

import com.fittrack.model.MembershipPlan;
import com.fittrack.model.User;
import com.fittrack.model.UserMembership;
import com.fittrack.repository.MembershipPlanRepository;
import com.fittrack.repository.UserMembershipRepository;
import com.fittrack.repository.UserRepository;
import com.fittrack.service.AdminDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;
import java.util.LinkedHashMap;

@RestController
@RequestMapping("/api/member")
public class MemberApiController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MembershipPlanRepository planRepository;

    @Autowired
    private UserMembershipRepository membershipRepository;

    @Autowired
    private AdminDashboardService adminDashboardService;

    private User findCurrentUser(Authentication auth) {
        if (auth == null || auth.getName() == null) return null;
        return userRepository.findByEmail(auth.getName().trim().toLowerCase(java.util.Locale.ROOT));
    }

    @GetMapping("/membership/status")
    public ResponseEntity<?> getMembershipStatus(Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).body(Map.of("error", "Sesi login berakhir. Silakan login kembali."));
        User u = findCurrentUser(auth);
        if (u == null) return ResponseEntity.status(404).body(Map.of("error", "Akun member tidak ditemukan."));

        AdminDashboardService.UserMembershipStatus status = adminDashboardService.resolveUserMembershipStatus(u);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("active", status.active());
        payload.put("state", status.state());
        payload.put("memberId", u.getId());
        payload.put("namaMember", u.getNamaLengkap() != null ? u.getNamaLengkap() : "Member");
        payload.put("plan", status.planName());
        payload.put("remainingDays", status.remainingDays());
        payload.put("endDate", status.endDate());
        return ResponseEntity.ok(payload);
    }

    @GetMapping("/profile")
    public ResponseEntity<?> getProfile(Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).body(Map.of("error", "Sesi login berakhir. Silakan login kembali."));
        User u = findCurrentUser(auth);
        if (u == null) return ResponseEntity.status(404).body(Map.of("error", "Akun member tidak ditemukan."));

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("name", u.getNamaLengkap() == null ? "" : u.getNamaLengkap());
        profile.put("email", u.getEmail() == null ? "" : u.getEmail());
        profile.put("phone", u.getNoTelepon() == null ? "" : u.getNoTelepon());
        profile.put("height", u.getTinggiBadan() == null ? 170.0 : u.getTinggiBadan());
        profile.put("weight", u.getBeratBadan() == null ? 70.0 : u.getBeratBadan());
        profile.put("age", u.getUsia() == null ? 25 : u.getUsia());
        profile.put("gender", u.getGender() == null ? "male" : u.getGender());
        profile.put("goal", u.getTujuanLatihan() == null ? "Build Muscle" : u.getTujuanLatihan());
        profile.put("unit", u.getSatuanBeban() == null ? "kg" : u.getSatuanBeban());
        profile.put("restTimerSecs", u.getRestTimerDetik() == null ? 90 : u.getRestTimerDetik());
        profile.put("photo", u.getFotoProfil() == null ? "" : u.getFotoProfil());
        return ResponseEntity.ok(profile);
    }

    @PostMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestBody Map<String, Object> body, Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).body(Map.of("error", "Sesi login berakhir. Silakan login kembali."));
        User u = findCurrentUser(auth);
        if (u == null) return ResponseEntity.status(404).body(Map.of("error", "Akun member tidak ditemukan."));

        if (body.get("name") != null && !body.get("name").toString().isBlank()) {
            u.setNamaLengkap(body.get("name").toString().trim());
        }
        try {
            if (body.get("height") != null) {
                double height = Double.parseDouble(body.get("height").toString());
                if (height <= 0 || height > 300) throw new IllegalArgumentException("Tinggi badan tidak valid.");
                u.setTinggiBadan(height);
            }
            if (body.get("weight") != null) {
                double weight = Double.parseDouble(body.get("weight").toString());
                if (weight <= 0 || weight > 500) throw new IllegalArgumentException("Berat badan tidak valid.");
                u.setBeratBadan(weight);
            }
            if (body.get("age") != null) {
                int age = Integer.parseInt(body.get("age").toString());
                if (age < 1 || age > 120) throw new IllegalArgumentException("Usia tidak valid.");
                u.setUsia(age);
            }
            if (body.get("restTimerSecs") != null) {
                int rest = Integer.parseInt(body.get("restTimerSecs").toString());
                if (rest < 0 || rest > 3600) throw new IllegalArgumentException("Timer istirahat tidak valid.");
                u.setRestTimerDetik(rest);
            }
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error",
                    ex.getMessage() == null ? "Format data profil tidak valid." : ex.getMessage()));
        }
        if (body.get("gender") != null) {
            u.setGender(body.get("gender").toString());
        }
        if (body.get("goal") != null) {
            u.setTujuanLatihan(body.get("goal").toString());
        }
        if (body.get("unit") != null) {
            u.setSatuanBeban(body.get("unit").toString());
        }
        if (body.containsKey("photo")) {
            Object photoVal = body.get("photo");
            u.setFotoProfil(photoVal != null ? photoVal.toString() : null);
        }

        userRepository.save(u);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("ok", true);
        resp.put("name", u.getNamaLengkap());
        resp.put("goal", u.getTujuanLatihan() != null ? u.getTujuanLatihan() : "Build Muscle");
        resp.put("height", u.getTinggiBadan() != null ? u.getTinggiBadan() : 170.0);
        resp.put("weight", u.getBeratBadan() != null ? u.getBeratBadan() : 70.0);
        resp.put("age", u.getUsia() != null ? u.getUsia() : 25);
        resp.put("gender", u.getGender() != null ? u.getGender() : "male");
        resp.put("unit", u.getSatuanBeban() != null ? u.getSatuanBeban() : "kg");
        resp.put("restTimerSecs", u.getRestTimerDetik() != null ? u.getRestTimerDetik() : 90);
        resp.put("photo", u.getFotoProfil() != null ? u.getFotoProfil() : "");
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/membership")
    public ResponseEntity<?> buyMembership(@RequestBody Map<String, Object> body, Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).body(Map.of("error", "Sesi login berakhir. Silakan login kembali."));
        User u = findCurrentUser(auth);
        if (u == null) return ResponseEntity.status(404).body(Map.of("error", "Akun member tidak ditemukan."));

        String jenisKartu = body.getOrDefault("jenisKartu", "Silver").toString();
        String metodeRaw = body.getOrDefault("metodePembayaran", "QRIS").toString();
        String metode = normalizePaymentMethod(metodeRaw);

        MembershipPlan plan = planRepository.findByNamaPaketIgnoreCase(jenisKartu);
        if (plan == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Paket tidak ditemukan: " + jenisKartu));
        }

        u.setDeleted(false);
        if (body.get("namaMember") != null && !body.get("namaMember").toString().isBlank()) {
            u.setNamaLengkap(body.get("namaMember").toString().trim());
        }
        userRepository.save(u);

        LocalDate mulai = LocalDate.now();
        LocalDate berakhir = mulai.plusDays(plan.getDurasiHari());

        UserMembership um = new UserMembership();
        um.setUser(u);
        um.setPlan(plan);
        um.setMetodePembayaran(metode);
        um.setTotalBayar(plan.getHarga());
        um.setTanggalMulai(mulai);
        um.setTanggalBerakhir(berakhir);
        um.setStatus("Aktif");
        membershipRepository.save(um);

        return ResponseEntity.ok(Map.of(
                "ok", true,
                "memberId", u.getId(),
                "namaMember", u.getNamaLengkap(),
                "jenisKartu", plan.getNamaPaket(),
                "totalBayar", plan.getHarga(),
                "sisaHari", plan.getDurasiHari(),
                "tanggalMulai", mulai.toString(),
                "tanggalBerakhir", berakhir.toString(),
                "status", "Aktif"
        ));
    }

    private String normalizePaymentMethod(String raw) {
        String lower = raw.toLowerCase();
        if (lower.contains("transfer") || lower.contains("va") || lower.contains("bank")) {
            return "Transfer Bank";
        }
        if (lower.contains("wallet") || lower.contains("gopay") || lower.contains("ovo") || lower.contains("shopee")) {
            return "E-Wallet";
        }
        return "QRIS";
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleDatabaseError(Exception ex) {
        Throwable root = ex;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String detail = root.getMessage() != null && !root.getMessage().isBlank()
                ? root.getMessage()
                : ex.getClass().getSimpleName();
        return ResponseEntity.status(500).body(Map.of(
                "error", "Terjadi kesalahan database: " + detail
        ));
    }
}
