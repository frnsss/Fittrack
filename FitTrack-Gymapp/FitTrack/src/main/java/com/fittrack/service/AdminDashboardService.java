package com.fittrack.service;

import com.fittrack.model.User;
import com.fittrack.model.UserMembership;
import com.fittrack.repository.UserMembershipRepository;
import com.fittrack.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class AdminDashboardService {

    public record DashboardSummary(
            int totalMembers,
            long activeMembersCount,
            long inactiveMembersCount,
            int totalTransactions,
            long totalRevenue,
            List<UserMembership> recentTransactions
    ) {}

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserMembershipRepository membershipRepository;

    public UserMembership findActiveMembership(Integer userId) {
        if (userId == null) return null;
        List<UserMembership> list = membershipRepository.findByUserIdOrderByIdDesc(userId);
        LocalDate today = LocalDate.now();
        for (UserMembership m : list) {
            if (m.getUser() != null && Boolean.TRUE.equals(m.getUser().getDeleted())) {
                return null;
            }
            if ("Aktif".equalsIgnoreCase(m.getStatus())
                    && m.getTanggalBerakhir() != null
                    && !m.getTanggalBerakhir().isBefore(today)) {
                return m;
            }
        }
        return null;
    }

    public List<User> getActiveMemberList() {
        return userRepository.findByRoleOrderByIdDesc("member").stream()
                .filter(m -> !Boolean.TRUE.equals(m.getDeleted()))
                .toList();
    }

    @Transactional
    public boolean revokeAndDeleteMember(Integer userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return false;
        }
        user.setDeleted(true);
        userRepository.save(user);

        List<UserMembership> memberships = membershipRepository.findByUserIdOrderByIdDesc(userId);
        if (!memberships.isEmpty()) {
            for (UserMembership m : memberships) {
                m.setStatus("Expired");
            }
            membershipRepository.saveAll(memberships);
        }
        return true;
    }

    public record UserMembershipStatus(
            boolean active,
            String state,
            String planName,
            long remainingDays,
            String endDate
    ) {}

    public UserMembershipStatus resolveUserMembershipStatus(User user) {
        if (user == null) {
            return new UserMembershipStatus(false, "NONE", "", 0L, "");
        }
        if (Boolean.TRUE.equals(user.getDeleted())) {
            return new UserMembershipStatus(false, "REVOKED", "", 0L, "");
        }
        UserMembership active = findActiveMembership(user.getId());
        if (active != null && active.getPlan() != null) {
            long sisa = Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), active.getTanggalBerakhir()));
            return new UserMembershipStatus(
                    true,
                    "ACTIVE",
                    active.getPlan().getNamaPaket(),
                    sisa,
                    active.getTanggalBerakhir().toString()
            );
        }
        UserMembership latest = findLatestMembership(user.getId());
        if (latest != null) {
            String plan = latest.getPlan() != null ? latest.getPlan().getNamaPaket() : "";
            String end = latest.getTanggalBerakhir() != null ? latest.getTanggalBerakhir().toString() : "";
            return new UserMembershipStatus(false, "EXPIRED", plan, 0L, end);
        }
        return new UserMembershipStatus(false, "NONE", "", 0L, "");
    }

    public UserMembership findLatestMembership(Integer userId) {
        List<UserMembership> list = membershipRepository.findByUserIdOrderByIdDesc(userId);
        return list.isEmpty() ? null : list.get(0);
    }

    public DashboardSummary getDashboardSummary() {
        List<User> allMembers = getActiveMemberList();
        List<UserMembership> allTx = membershipRepository.findAllByOrderByIdDesc();

        long activeCount = allMembers.stream()
                .filter(m -> findActiveMembership(m.getId()) != null)
                .count();
        long inactiveCount = Math.max(0L, allMembers.size() - activeCount);

        long totalRevenue = allTx.stream()
                .mapToLong(tx -> tx.getTotalBayar() != null ? tx.getTotalBayar() : 0L)
                .sum();

        List<UserMembership> recent = allTx.stream().limit(15).toList();
        return new DashboardSummary(
                allMembers.size(),
                activeCount,
                inactiveCount,
                allTx.size(),
                totalRevenue,
                recent
        );
    }
}
