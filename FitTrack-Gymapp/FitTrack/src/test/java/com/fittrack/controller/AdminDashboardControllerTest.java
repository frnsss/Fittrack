package com.fittrack.controller;

import com.fittrack.model.MembershipPlan;
import com.fittrack.model.User;
import com.fittrack.model.UserMembership;
import com.fittrack.repository.MembershipPlanRepository;
import com.fittrack.repository.UserMembershipRepository;
import com.fittrack.repository.UserRepository;
import com.fittrack.service.AdminDashboardService;
import com.fittrack.service.FitTrackUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {PageController.class, AdminApiController.class, MemberApiController.class})
@AutoConfigureMockMvc(addFilters = false)
class AdminDashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private MembershipPlanRepository planRepository;

    @MockitoBean
    private UserMembershipRepository membershipRepository;

    @MockitoBean
    private AdminDashboardService adminDashboardService;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private FitTrackUserDetailsService userDetailsService;

    private UserMembership sampleTx(String nama, String paket, int totalBayar) {
        User u = new User();
        u.setNamaLengkap(nama);
        u.setPassword("secret-hash");

        MembershipPlan p = new MembershipPlan();
        p.setNamaPaket(paket);

        UserMembership tx = new UserMembership();
        tx.setUser(u);
        tx.setPlan(p);
        tx.setMetodePembayaran("QRIS");
        tx.setTotalBayar(totalBayar);
        tx.setTanggalMulai(LocalDate.of(2026, 11, 29));
        tx.setTanggalBerakhir(LocalDate.of(2027, 11, 29));
        tx.setStatus("Aktif");
        return tx;
    }

    @Test
    void adminDashboardPage_rendersFormattedTotalRevenueAndCount() throws Exception {
        List<UserMembership> recent = List.of(
                sampleTx("sandres", "Platinum", 1_000_000),
                sampleTx("ganda", "Platinum", 1_000_000),
                sampleTx("Siti Rahma", "Silver", 100_000),
                sampleTx("Andi Pratama", "Premium", 500_000)
        );
        when(adminDashboardService.getDashboardSummary()).thenReturn(
                new AdminDashboardService.DashboardSummary(4, 4L, 0L, 4, 2_600_000L, recent)
        );

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Total Pemasukan")))
                .andExpect(content().string(containsString("Rp 2.600.000")))
                .andExpect(content().string(containsString("Akumulasi dari 4 transaksi")));
    }

    @Test
    void adminDashboardPage_rendersZeroRupiahWithoutLeadingZeroPaddingWhenEmpty() throws Exception {
        when(adminDashboardService.getDashboardSummary()).thenReturn(
                new AdminDashboardService.DashboardSummary(0, 0L, 0L, 0, 0L, List.of())
        );

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rp 0")))
                .andExpect(content().string(not(containsString("Rp 000"))))
                .andExpect(content().string(containsString("Akumulasi dari 0 transaksi")));
    }

    @Test
    void adminSummaryApi_returnsDynamicTotalsWithoutLeakingPasswords() throws Exception {
        List<UserMembership> recent = List.of(sampleTx("sandres", "Platinum", 1_000_000));
        when(adminDashboardService.getDashboardSummary()).thenReturn(
                new AdminDashboardService.DashboardSummary(1, 1L, 0L, 1, 1_000_000L, recent)
        );

        mockMvc.perform(get("/api/admin/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMembers").value(1))
                .andExpect(jsonPath("$.activeMembersCount").value(1))
                .andExpect(jsonPath("$.inactiveMembersCount").value(0))
                .andExpect(jsonPath("$.totalTransactions").value(1))
                .andExpect(jsonPath("$.totalRevenue").value(1_000_000))
                .andExpect(jsonPath("$.recentTransactions[0].memberName").value("sandres"))
                .andExpect(content().string(not(containsString("secret-hash"))));
    }

    @Test
    void adminMembersPage_usesUnifiedLimeDarkToneInsteadOfBlue() throws Exception {
        User m = new User();
        m.setId(1);
        m.setNamaLengkap("sandres");
        m.setEmail("sandres@gmail.com");

        when(adminDashboardService.getActiveMemberList()).thenReturn(List.of(m));
        when(adminDashboardService.findActiveMembership(1)).thenReturn(sampleTx("sandres", "Platinum", 1_000_000));

        mockMvc.perform(get("/admin/members"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("bg-[#c6f806]")))
                .andExpect(content().string(containsString("/js/admin-delete-modal.js")))
                .andExpect(content().string(containsString("openDeleteMember(this)")))
                .andExpect(content().string(not(containsString("bg-sky-400"))))
                .andExpect(content().string(not(containsString("color:#38bdf8"))));
    }

    @Test
    void memberNavigationTabs_includeDirectionAwareTransitionScripts() throws Exception {
        for (String route : List.of("/member/dashboard", "/member/workout", "/member/progress", "/member/profile")) {
            mockMvc.perform(get(route))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("/js/nav-transitions.js")))
                    .andExpect(content().string(containsString("ft_nav_transition")));
        }
    }

    @Test
    void membershipPage_rendersQrDoorAccessInActiveNoneAndExpiredStates() throws Exception {
        User u = new User();
        u.setId(7);
        u.setNamaLengkap("ganda");
        u.setEmail("ganda@gmail.com");
        Authentication auth = new UsernamePasswordAuthenticationToken("ganda@gmail.com", "pw", List.of());
        when(userRepository.findByEmail("ganda@gmail.com")).thenReturn(u);

        when(adminDashboardService.resolveUserMembershipStatus(u)).thenReturn(
                new AdminDashboardService.UserMembershipStatus(true, "ACTIVE", "Platinum", 348L, "2027-11-29")
        );
        mockMvc.perform(get("/member/membership").principal(auth))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Akses Pintu Otomatis Gym")))
                .andExpect(content().string(containsString("/js/qr-generator.js")))
                .andExpect(content().string(containsString("\"ACTIVE\"")))
                .andExpect(content().string(containsString("Arahkan QR Code ke scanner pintu masuk gym")));

        when(adminDashboardService.resolveUserMembershipStatus(u)).thenReturn(
                new AdminDashboardService.UserMembershipStatus(false, "NONE", "", 0L, "")
        );
        mockMvc.perform(get("/member/membership").principal(auth))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"NONE\"")))
                .andExpect(content().string(containsString("Membership gym harus aktif")));

        when(adminDashboardService.resolveUserMembershipStatus(u)).thenReturn(
                new AdminDashboardService.UserMembershipStatus(false, "EXPIRED", "Silver", 0L, "2026-01-01")
        );
        mockMvc.perform(get("/member/membership").principal(auth))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"EXPIRED\"")))
                .andExpect(content().string(containsString("\"2026-01-01\"")))
                .andExpect(content().string(containsString("Membership gym harus aktif")));

        when(adminDashboardService.resolveUserMembershipStatus(u)).thenReturn(
                new AdminDashboardService.UserMembershipStatus(false, "REVOKED", "", 0L, "")
        );
        mockMvc.perform(get("/member/membership").principal(auth))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"REVOKED\"")))
                .andExpect(content().string(containsString("Membership gym harus aktif")));

        mockMvc.perform(get("/api/member/membership/status").principal(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.state").value("REVOKED"));
    }

    @Test
    void adminDeleteMemberEndpoint_revokesMembershipAndPreservesSummaryStatus() throws Exception {
        when(adminDashboardService.revokeAndDeleteMember(7)).thenReturn(true);
        when(adminDashboardService.revokeAndDeleteMember(999)).thenReturn(false);

        mockMvc.perform(delete("/api/admin/members/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.revoked").value(true));

        mockMvc.perform(delete("/api/admin/members/999"))
                .andExpect(status().isNotFound());

        UserMembership revokedTx = sampleTx("ganda", "Platinum", 1_000_000);
        revokedTx.setStatus("Expired");
        revokedTx.getUser().setId(7);
        revokedTx.getUser().setDeleted(true);

        when(adminDashboardService.getDashboardSummary()).thenReturn(
                new AdminDashboardService.DashboardSummary(0, 0L, 0L, 1, 1_000_000L, List.of(revokedTx))
        );

        mockMvc.perform(get("/api/admin/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").value(1_000_000))
                .andExpect(jsonPath("$.recentTransactions[0].status").value("Berakhir"))
                .andExpect(jsonPath("$.recentTransactions[0].canDelete").value(false));
    }
}
