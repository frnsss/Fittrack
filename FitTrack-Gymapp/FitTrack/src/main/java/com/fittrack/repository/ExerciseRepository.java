package com.fittrack.repository;

import com.fittrack.model.Exercise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExerciseRepository extends JpaRepository<Exercise, Integer> {
    Optional<Exercise> findByClientKey(String clientKey);
    List<Exercise> findByOwnerUserIdOrderByIdAsc(Integer ownerUserId);
    Optional<Exercise> findFirstByOwnerUserIdAndNamaGerakanIgnoreCase(Integer ownerUserId, String namaGerakan);
    Optional<Exercise> findFirstByOwnerUserIsNullAndNamaGerakanIgnoreCase(String namaGerakan);
    long deleteByOwnerUserId(Integer ownerUserId);
}

