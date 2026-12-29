package com.fittrack.repository;

import com.fittrack.model.MembershipPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MembershipPlanRepository extends JpaRepository<MembershipPlan, Integer> {
    MembershipPlan findByNamaPaketIgnoreCase(String namaPaket);
}
