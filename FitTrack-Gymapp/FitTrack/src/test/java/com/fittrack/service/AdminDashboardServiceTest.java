package com.fittrack.service;

import com.fittrack.model.MembershipPlan;
import com.fittrack.model.User;
import com.fittrack.model.UserMembership;
import com.fittrack.repository.UserMembershipRepository;
import com.fittrack.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMembershipRepository membershipRepository;

    @InjectMocks
    private AdminDashboardService adminDashboardService;

    private UserMembership makeTx(int id, int userId, String nama, String paket, int totalBayar, boolean active) {
        User user = new User();
        user.setId(userId);
        user.setNamaLengkap(nama);

        MembershipPlan plan = new MembershipPlan();
        plan.setNamaPaket(paket);

        UserMembership tx = new UserMembership();
        tx.setId(id);
        tx.setUser(user);
        tx.setPlan(plan);
        tx.setMetodePembayaran("QRIS");
        tx.setTotalBayar(totalBayar);
        tx.setTanggalMulai(LocalDate.now().minusDays(1));
        tx.setTanggalBerakhir(active ? LocalDate.now().plusDays(30) : LocalDate.now().minusDays(1));
        tx.setStatus(active ? "Aktif" : "Expired");
        return tx;
    }

    @Test
    void getDashboardSummary_calculatesTotalRevenueAcrossAllTransactions() {
        User u1 = new User(); u1.setId(1); u1.setNamaLengkap("sandres");
        User u2 = new User(); u2.setId(2); u2.setNamaLengkap("ganda");
        User u3 = new User(); u3.setId(3); u3.setNamaLengkap("Siti Rahma");
        User u4 = new User(); u4.setId(4); u4.setNamaLengkap("Andi Pratama");

        List<UserMembership> txs = List.of(
                makeTx(4, 1, "sandres", "Platinum", 1_000_000, true),
                makeTx(3, 2, "ganda", "Platinum", 1_000_000, true),
                makeTx(2, 3, "Siti Rahma", "Silver", 100_000, true),
                makeTx(1, 4, "Andi Pratama", "Premium", 500_000, true)
        );

        when(userRepository.findByRoleOrderByIdDesc("member")).thenReturn(List.of(u1, u2, u3, u4));
        when(membershipRepository.findAllByOrderByIdDesc()).thenReturn(txs);
        when(membershipRepository.findByUserIdOrderByIdDesc(1)).thenReturn(List.of(txs.get(0)));
        when(membershipRepository.findByUserIdOrderByIdDesc(2)).thenReturn(List.of(txs.get(1)));
        when(membershipRepository.findByUserIdOrderByIdDesc(3)).thenReturn(List.of(txs.get(2)));
        when(membershipRepository.findByUserIdOrderByIdDesc(4)).thenReturn(List.of(txs.get(3)));

        AdminDashboardService.DashboardSummary summary = adminDashboardService.getDashboardSummary();

        assertThat(summary.totalMembers()).isEqualTo(4);
        assertThat(summary.activeMembersCount()).isEqualTo(4L);
        assertThat(summary.inactiveMembersCount()).isEqualTo(0L);
        assertThat(summary.totalTransactions()).isEqualTo(4);
        assertThat(summary.totalRevenue()).isEqualTo(2_600_000L);
        assertThat(summary.recentTransactions()).hasSize(4);
    }

    @Test
    void getDashboardSummary_sumsAllTransactionsEvenBeyondRecentLimit() {
        List<UserMembership> txs = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            txs.add(makeTx(i, 1, "Member", "Silver", 100_000, true));
        }

        when(userRepository.findByRoleOrderByIdDesc("member")).thenReturn(List.of());
        when(membershipRepository.findAllByOrderByIdDesc()).thenReturn(txs);

        AdminDashboardService.DashboardSummary summary = adminDashboardService.getDashboardSummary();

        assertThat(summary.totalTransactions()).isEqualTo(20);
        assertThat(summary.totalRevenue()).isEqualTo(2_000_000L);
        assertThat(summary.recentTransactions()).hasSize(15);
    }

    @Test
    void getDashboardSummary_handlesEmptyTransactions() {
        when(userRepository.findByRoleOrderByIdDesc("member")).thenReturn(List.of());
        when(membershipRepository.findAllByOrderByIdDesc()).thenReturn(List.of());

        AdminDashboardService.DashboardSummary summary = adminDashboardService.getDashboardSummary();

        assertThat(summary.totalTransactions()).isZero();
        assertThat(summary.totalRevenue()).isZero();
        assertThat(summary.recentTransactions()).isEmpty();
    }

    @Test
    void revokeAndDeleteMember_marksMemberDeletedAndExpiresMembershipsWithoutDeletingRevenue() {
        User u = new User();
        u.setId(10);
        u.setNamaLengkap("ganda");
        u.setDeleted(false);

        UserMembership tx = makeTx(9, 10, "ganda", "Platinum", 1_000_000, true);

        when(userRepository.findById(10)).thenReturn(java.util.Optional.of(u));
        when(membershipRepository.findByUserIdOrderByIdDesc(10)).thenReturn(List.of(tx));

        boolean result = adminDashboardService.revokeAndDeleteMember(10);

        assertThat(result).isTrue();
        assertThat(u.getDeleted()).isTrue();
        assertThat(tx.getStatus()).isEqualTo("Expired");
        assertThat(tx.getTotalBayar()).isEqualTo(1_000_000);

        AdminDashboardService.UserMembershipStatus status = adminDashboardService.resolveUserMembershipStatus(u);
        assertThat(status.active()).isFalse();
        assertThat(status.state()).isEqualTo("REVOKED");
    }

    @Test
    void getDashboardSummary_excludesDeletedMembersFromCountsWhileKeepingRevenue() {
        User activeMember = new User(); activeMember.setId(1); activeMember.setNamaLengkap("sandres"); activeMember.setDeleted(false);
        User deletedMember = new User(); deletedMember.setId(2); deletedMember.setNamaLengkap("ganda"); deletedMember.setDeleted(true);

        UserMembership txActive = makeTx(1, 1, "sandres", "Platinum", 1_000_000, true);
        UserMembership txRevoked = makeTx(2, 2, "ganda", "Platinum", 1_000_000, false);

        when(userRepository.findByRoleOrderByIdDesc("member")).thenReturn(List.of(activeMember, deletedMember));
        when(membershipRepository.findAllByOrderByIdDesc()).thenReturn(List.of(txActive, txRevoked));
        when(membershipRepository.findByUserIdOrderByIdDesc(1)).thenReturn(List.of(txActive));

        AdminDashboardService.DashboardSummary summary = adminDashboardService.getDashboardSummary();

        assertThat(summary.totalMembers()).isEqualTo(1);
        assertThat(summary.activeMembersCount()).isEqualTo(1L);
        assertThat(summary.totalTransactions()).isEqualTo(2);
        assertThat(summary.totalRevenue()).isEqualTo(2_000_000L);
    }
}
