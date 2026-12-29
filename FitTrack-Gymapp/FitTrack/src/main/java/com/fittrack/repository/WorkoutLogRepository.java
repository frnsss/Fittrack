package com.fittrack.repository;

import com.fittrack.model.WorkoutLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface WorkoutLogRepository extends JpaRepository<WorkoutLog, Integer> {
    List<WorkoutLog> findBySessionIdOrderByIdAsc(Integer sessionId);
    List<WorkoutLog> findBySessionIdInOrderBySessionIdAscIdAsc(Collection<Integer> sessionIds);
    long deleteBySessionId(Integer sessionId);
    boolean existsByExerciseIdAndSessionUserIdNot(Integer exerciseId, Integer userId);

    @Query("""
            SELECT wl FROM WorkoutLog wl
            JOIN FETCH wl.session ws
            JOIN FETCH wl.exercise ex
            WHERE ws.user.id = :userId
            ORDER BY ws.tanggalLatihan DESC, ws.id DESC, wl.id ASC
            """)
    List<WorkoutLog> findAllByUserIdWithSessionAndExercise(@Param("userId") Integer userId);
}

