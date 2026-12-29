package com.fittrack.controller;

import com.fittrack.model.User;
import com.fittrack.model.UserMembership;
import com.fittrack.repository.UserRepository;
import com.fittrack.service.AdminDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Controller
public class PageController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminDashboardService adminDashboardService;

    private User currentUser(Authentication auth) {
        if (auth == null || auth.getName() == null) return null;
        return userRepository.findByEmail(auth.getName().trim().toLowerCase(Locale.ROOT));
    }

    private UserMembership findActiveMembership(Integer userId) {
        return adminDashboardService.findActiveMembership(userId);
    }

    private void addCommonAttrs(Model model, User u) {
        String name = (u.getNamaLengkap() != null && !u.getNamaLengkap().isBlank())
                ? u.getNamaLengkap().trim() : "Member";
        model.addAttribute("userId", u.getId());
        model.addAttribute("userName", name);
        model.addAttribute("userEmail", u.getEmail());
        model.addAttribute("userGoal", u.getTujuanLatihan() != null ? u.getTujuanLatihan() : "Build Muscle");
        model.addAttribute("userInitial", name.substring(0, 1).toUpperCase());
        model.addAttribute("userPhoto", u.getFotoProfil());

        AdminDashboardService.UserMembershipStatus status = adminDashboardService.resolveUserMembershipStatus(u);
        model.addAttribute("hasActiveMembership", status.active());
        model.addAttribute("membershipState", status.state());
        model.addAttribute("activePlanName", status.planName());
        model.addAttribute("activeRemainingDays", status.remainingDays());
        model.addAttribute("activeEndDate", status.endDate());
    }

    @GetMapping("/")
    public String home() { return "redirect:/login"; }

    @GetMapping("/login")
    public String login() { return "login"; }

    @GetMapping("/register")
    public String register() { return "register"; }

    @GetMapping("/dashboard")
    public String dashboard(Authentication auth) {
        if (auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/admin/dashboard";
        }
        return "redirect:/member/dashboard";
    }

    @GetMapping("/member/dashboard")
    public String member(Model model, Authentication auth) {
        User u = currentUser(auth);
        if (u != null) addCommonAttrs(model, u);
        return "member-dashboard";
    }

    @GetMapping("/member/workout")
    public String workout(Model model, Authentication auth) {
        User u = currentUser(auth);
        if (u != null) {
            addCommonAttrs(model, u);
            model.addAttribute("userRest", u.getRestTimerDetik() != null ? u.getRestTimerDetik() : 90);
            model.addAttribute("userUnit", u.getSatuanBeban() != null ? u.getSatuanBeban() : "kg");
        }
        return "member-workout";
    }

    @GetMapping("/member/progress")
    public String progress(Model model, Authentication auth) {
        User u = currentUser(auth);
        if (u != null) addCommonAttrs(model, u);
        return "member-progress";
    }

    @GetMapping("/member/profile")
    public String profile(Model model, Authentication auth) {
        User u = currentUser(auth);
        if (u != null) {
            addCommonAttrs(model, u);
            model.addAttribute("userPhone", u.getNoTelepon() != null ? u.getNoTelepon() : "");
            model.addAttribute("userHeight", u.getTinggiBadan() != null ? u.getTinggiBadan() : 170.0);
            model.addAttribute("userWeight", u.getBeratBadan() != null ? u.getBeratBadan() : 70.0);
            model.addAttribute("userAge", u.getUsia() != null ? u.getUsia() : 25);
            model.addAttribute("userGender", u.getGender() != null ? u.getGender() : "male");
            model.addAttribute("userUnit", u.getSatuanBeban() != null ? u.getSatuanBeban() : "kg");
            model.addAttribute("userRest", u.getRestTimerDetik() != null ? u.getRestTimerDetik() : 90);
        }
        return "member-profile";
    }

    @GetMapping("/member/membership")
    public String membership(Model model, Authentication auth) {
        User u = currentUser(auth);
        if (u != null) addCommonAttrs(model, u);
        return "member-membership";
    }

    @GetMapping("/admin/dashboard")
    public String admin(Model model, Authentication auth) {
        User u = currentUser(auth);
        if (u != null) addCommonAttrs(model, u);

        AdminDashboardService.DashboardSummary summary = adminDashboardService.getDashboardSummary();
        model.addAttribute("totalMembers", summary.totalMembers());
        model.addAttribute("activeMembersCount", summary.activeMembersCount());
        model.addAttribute("totalTransactions", summary.totalTransactions());
        model.addAttribute("totalRevenue", summary.totalRevenue());
        model.addAttribute("recentTransactions", summary.recentTransactions());
        return "admin-dashboard";
    }

    @GetMapping("/admin/members")
    public String members(Model model, Authentication auth) {
        User u = currentUser(auth);
        if (u != null) addCommonAttrs(model, u);

        List<User> memberList = adminDashboardService.getActiveMemberList();
        List<Map<String, Object>> memberRows = new ArrayList<>();
        for (User m : memberList) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", m.getId());
            row.put("nama", m.getNamaLengkap());
            row.put("email", m.getEmail());
            UserMembership active = findActiveMembership(m.getId());
            if (active != null && active.getPlan() != null) {
                row.put("status", active.getPlan().getNamaPaket() + " · Aktif");
                row.put("aktif", true);
            } else {
                row.put("status", "Belum Aktif");
                row.put("aktif", false);
            }
            memberRows.add(row);
        }
        model.addAttribute("memberRows", memberRows);
        return "admin-members";
    }
}
