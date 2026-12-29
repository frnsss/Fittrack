package com.fittrack.config;

import com.fittrack.model.MembershipPlan;
import com.fittrack.model.User;
import com.fittrack.repository.MembershipPlanRepository;
import com.fittrack.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MembershipPlanRepository planRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {

        User admin = userRepository.findByEmail("admin@fittrack.id");
        if (admin == null) {
            admin = new User();
            admin.setNamaLengkap("Admin FitTrack");
            admin.setEmail("admin@fittrack.id");
            admin.setNoTelepon("081200000001");
            admin.setRole("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setTujuanLatihan("General Fitness");
            userRepository.save(admin);
        } else if (!passwordEncoder.matches("admin123", admin.getPassword())) {
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRole("admin");
            userRepository.save(admin);
        }

        if (planRepository.count() == 0) {
            savePlan("Silver", 100000, 30, "silver",
                    "Akses penuh area gym reguler|Gratis loker & ruang ganti|Akses alat kardio & free weights");
            savePlan("Premium", 500000, 180, "gold",
                    "Akses gym 24/7 semua zona|Gratis loker premium & ruang ganti|Akses penuh zona kekuatan & fungsional");
            savePlan("Platinum", 1000000, 365, "platinum",
                    "Akses VIP seluruh cabang 24/7|Akses sauna, handuk & loker eksklusif|Akses penuh seluruh fasilitas & alat VIP");
        }
    }

    private void savePlan(String nama, int harga, int durasi, String tema, String benefit) {
        MembershipPlan p = new MembershipPlan();
        p.setNamaPaket(nama);
        p.setHarga(harga);
        p.setDurasiHari(durasi);
        p.setWarnaTema(tema);
        p.setDeskripsiBenefit(benefit);
        planRepository.save(p);
    }
}
