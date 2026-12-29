package com.fittrack.controller;

import com.fittrack.model.User;
import com.fittrack.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RegistrationController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostMapping("/register")
    public String register(
            @RequestParam("fullName") String fullName,
            @RequestParam("email") String email,
            @RequestParam(value = "phone", required = false, defaultValue = "") String phone,
            @RequestParam("password") String password,
            RedirectAttributes redirectAttributes) {
        String cleanName = fullName == null ? "" : fullName.trim();
        String cleanEmail = email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
        if (cleanName.isEmpty() || cleanEmail.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Nama lengkap dan email wajib diisi.");
            return "redirect:/register";
        }
        if (password == null || password.length() < 8) {
            redirectAttributes.addFlashAttribute("error", "Password minimal 8 karakter.");
            return "redirect:/register";
        }
        if (userRepository.findByEmail(cleanEmail) != null) {
            redirectAttributes.addFlashAttribute("error", "Email sudah terdaftar. Silakan gunakan email lain atau login.");
            return "redirect:/register";
        }
        User user = new User();
        user.setNamaLengkap(cleanName);
        user.setEmail(cleanEmail);
        user.setNoTelepon(phone == null ? "" : phone.trim());
        user.setPassword(passwordEncoder.encode(password));
        user.setRole("member");
        userRepository.save(user);

        redirectAttributes.addFlashAttribute("successMessage", "Registrasi berhasil! Silakan login.");
        return "redirect:/login";
    }
}
