package com.fittrack.repository;

import com.fittrack.model.UserMembership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserMembershipRepository extends JpaRepository<UserMembership, Integer> {
    List<UserMembership> findByUserIdOrderByIdDesc(Integer userId);
    List<UserMembership> findAllByOrderByIdDesc();
    void deleteByUserId(Integer userId);
}
