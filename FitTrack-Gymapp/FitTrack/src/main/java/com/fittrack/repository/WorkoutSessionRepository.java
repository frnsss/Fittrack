package com.fittrack.repository;

import com.fittrack.model.WorkoutSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkoutSessionRepository extends JpaRepository<WorkoutSession, Integer> {
    List<WorkoutSession> findByUserIdOrderByTanggalLatihanDescIdDesc(Integer userId);
    Optional<WorkoutSession> findByClientKey(String clientKey);
    Optional<WorkoutSession> findByIdAndUserId(Integer id, Integer userId);
    Optional<WorkoutSession> findByClientKeyAndUserId(String clientKey, Integer userId);
    long deleteByUserId(Integer userId);
}

