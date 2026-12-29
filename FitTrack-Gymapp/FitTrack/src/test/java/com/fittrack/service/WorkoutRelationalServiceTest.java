package com.fittrack.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fittrack.model.Exercise;
import com.fittrack.model.User;
import com.fittrack.model.UserDataRecord;
import com.fittrack.model.WorkoutLog;
import com.fittrack.model.WorkoutSession;
import com.fittrack.repository.ExerciseRepository;
import com.fittrack.repository.UserDataRecordRepository;
import com.fittrack.repository.UserRepository;
import com.fittrack.repository.WorkoutLogRepository;
import com.fittrack.repository.WorkoutSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkoutRelationalServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ExerciseRepository exerciseRepository;

    @Mock
    private WorkoutSessionRepository workoutSessionRepository;

    @Mock
    private WorkoutLogRepository workoutLogRepository;

    @Mock
    private UserDataRecordRepository userDataRecordRepository;

    private WorkoutRelationalService service;
    private User member;

    @BeforeEach
    void setUp() {
        service = new WorkoutRelationalService(
                userRepository,
                exerciseRepository,
                workoutSessionRepository,
                workoutLogRepository,
                userDataRecordRepository,
                new ObjectMapper()
        );
        member = new User();
        member.setId(4);
        member.setEmail("ganda@gmail.com");
        member.setNamaLengkap("Ganda");
    }

    @Test
    void saveCustomExercise_persistsPersonalExerciseInExercisesTableWithoutDuplicates() {
        when(userRepository.findByEmail("ganda@gmail.com")).thenReturn(member);
        when(exerciseRepository.findByClientKey("cex-lompat-1")).thenReturn(Optional.empty());
        when(exerciseRepository.findFirstByOwnerUserIdAndNamaGerakanIgnoreCase(4, "Lompat Gila"))
                .thenReturn(Optional.empty());
        when(exerciseRepository.findFirstByOwnerUserIsNullAndNamaGerakanIgnoreCase("Lompat Gila"))
                .thenReturn(Optional.empty());
        when(exerciseRepository.saveAndFlush(any(Exercise.class))).thenAnswer(inv -> {
            Exercise ex = inv.getArgument(0);
            ex.setId(19);
            return ex;
        });

        Map<String, Object> saved = service.saveCustomExercise("ganda@gmail.com", null, Map.of(
                "id", "cex-lompat-1",
                "name", "Lompat Gila",
                "muscle", "Legs",
                "equipment", "Custom"
        ));

        assertThat(saved.get("id")).isEqualTo("cex-lompat-1");
        assertThat(saved.get("dbId")).isEqualTo(19);
        assertThat(saved.get("name")).isEqualTo("Lompat Gila");
        assertThat(saved.get("isCustom")).isEqualTo(true);

        ArgumentCaptor<Exercise> exCaptor = ArgumentCaptor.forClass(Exercise.class);
        verify(exerciseRepository).saveAndFlush(exCaptor.capture());
        assertThat(exCaptor.getValue().getOwnerUser().getId()).isEqualTo(4);
        assertThat(exCaptor.getValue().getClientKey()).isEqualTo("cex-lompat-1");
    }

    @Test
    void saveSession_createsOneWorkoutSessionAndOneWorkoutLogPerSet() {
        Exercise lompatGila = new Exercise();
        lompatGila.setId(19);
        lompatGila.setNamaGerakan("Lompat Gila");
        lompatGila.setKategoriOtot("Legs");
        lompatGila.setPeralatan("Custom");
        lompatGila.setOwnerUser(member);
        lompatGila.setClientKey("cex-lompat-1");

        when(userRepository.findByEmail("ganda@gmail.com")).thenReturn(member);
        when(workoutSessionRepository.findByClientKey("sess-100")).thenReturn(Optional.empty());
        when(exerciseRepository.findByClientKey("cex-lompat-1")).thenReturn(Optional.of(lompatGila));
        when(workoutSessionRepository.saveAndFlush(any(WorkoutSession.class))).thenAnswer(inv -> {
            WorkoutSession ws = inv.getArgument(0);
            ws.setId(10);
            return ws;
        });
        AtomicInteger logSeq = new AtomicInteger(100);
        when(workoutLogRepository.saveAll(anyList())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            List<WorkoutLog> logs = inv.getArgument(0);
            logs.forEach(l -> l.setId(logSeq.incrementAndGet()));
            return logs;
        });

        Map<String, Object> result = service.saveSession("ganda@gmail.com", null, Map.of(
                "id", "sess-100",
                "name", "Leg Power",
                "date", "2026-12-25",
                "durationSecs", 600,
                "notes", "Lompat Gila 2 set",
                "exercises", List.of(Map.of(
                        "exerciseId", "cex-lompat-1",
                        "name", "Lompat Gila",
                        "muscle", "Legs",
                        "notes", "Explosive",
                        "sets", List.of(
                                Map.of("weight", "10", "reps", "12", "rpe", "8", "type", "Warm-up", "done", true),
                                Map.of("weight", "20", "reps", "10", "rpe", "9", "type", "Normal", "done", true)
                        )
                ))
        ), false);

        assertThat(result.get("dbId")).isEqualTo(10);
        assertThat(result.get("totalVolumeKg")).isEqualTo(320.0);

        ArgumentCaptor<WorkoutSession> wsCaptor = ArgumentCaptor.forClass(WorkoutSession.class);
        verify(workoutSessionRepository).saveAndFlush(wsCaptor.capture());
        assertThat(wsCaptor.getValue().getUser().getId()).isEqualTo(4);
        assertThat(wsCaptor.getValue().getTotalVolumeKg()).isEqualByComparingTo("320.00");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<WorkoutLog>> logsCaptor = ArgumentCaptor.forClass(List.class);
        verify(workoutLogRepository).saveAll(logsCaptor.capture());
        List<WorkoutLog> savedLogs = logsCaptor.getValue();
        assertThat(savedLogs).hasSize(2);
        assertThat(savedLogs.get(0).getSetKe()).isEqualTo(1);
        assertThat(savedLogs.get(0).getBebanKg()).isEqualByComparingTo("10.00");
        assertThat(savedLogs.get(0).getRepetisi()).isEqualTo(12);
        assertThat(savedLogs.get(0).getRpe()).isEqualByComparingTo("8.0");
        assertThat(savedLogs.get(0).getTipeSet()).isEqualTo("Warm-up");
        assertThat(savedLogs.get(1).getSetKe()).isEqualTo(2);
        assertThat(savedLogs.get(1).getBebanKg()).isEqualByComparingTo("20.00");
        assertThat(savedLogs.get(1).getRepetisi()).isEqualTo(10);
    }

    @Test
    void getPersonalRecords_derivesBestLiftFromWorkoutLogsAndSessions() {
        Exercise ex = new Exercise();
        ex.setId(19);
        ex.setNamaGerakan("Lompat Gila");
        ex.setKategoriOtot("Legs");
        ex.setClientKey("cex-lompat-1");

        WorkoutSession ws = new WorkoutSession();
        ws.setId(10);
        ws.setUser(member);
        ws.setJudulSesi("Leg Power");
        ws.setTanggalLatihan(LocalDate.of(2026, 12, 25));

        WorkoutLog log1 = new WorkoutLog();
        log1.setId(1); log1.setSession(ws); log1.setExercise(ex);
        log1.setBebanKg(new BigDecimal("10.00")); log1.setRepetisi(12);

        WorkoutLog log2 = new WorkoutLog();
        log2.setId(2); log2.setSession(ws); log2.setExercise(ex);
        log2.setBebanKg(new BigDecimal("20.00")); log2.setRepetisi(10);

        when(userRepository.findByEmail("ganda@gmail.com")).thenReturn(member);
        when(workoutLogRepository.findAllByUserIdWithSessionAndExercise(4)).thenReturn(List.of(log1, log2));

        List<Map<String, Object>> prs = service.getPersonalRecords("ganda@gmail.com");

        assertThat(prs).hasSize(1);
        assertThat(prs.get(0).get("name")).isEqualTo("Lompat Gila");
        assertThat(prs.get(0).get("weight")).isEqualTo(20.0);
        assertThat(prs.get(0).get("reps")).isEqualTo(10);
        assertThat(prs.get(0).get("volume")).isEqualTo(200.0);
    }

    @Test
    void migrateLegacyRecords_isIdempotentAndPreservesUserDataRecords() {
        UserDataRecord legacyEx = new UserDataRecord();
        legacyEx.setOwnerEmail("ganda@gmail.com");
        legacyEx.setDataType("custom-exercises");
        legacyEx.setRecordKey("cex-1");
        legacyEx.setPayload("{\"id\":\"cex-1\",\"name\":\"Lompat Gila\",\"muscle\":\"Legs\",\"equipment\":\"Custom\"}");

        UserDataRecord alreadyMigratedSession = new UserDataRecord();
        alreadyMigratedSession.setOwnerEmail("ganda@gmail.com");
        alreadyMigratedSession.setDataType("sessions");
        alreadyMigratedSession.setRecordKey("sess-existing");
        alreadyMigratedSession.setPayload("{\"id\":\"sess-existing\",\"name\":\"Old\",\"date\":\"2026-12-25\",\"exercises\":[]}");

        when(userDataRecordRepository.findAllByDataTypeOrderByIdAsc("custom-exercises")).thenReturn(List.of(legacyEx));
        when(userDataRecordRepository.findAllByDataTypeOrderByIdAsc("sessions")).thenReturn(List.of(alreadyMigratedSession));
        when(userRepository.findByEmail("ganda@gmail.com")).thenReturn(member);
        when(exerciseRepository.findByClientKey("cex-1")).thenReturn(Optional.empty());
        when(exerciseRepository.findFirstByOwnerUserIdAndNamaGerakanIgnoreCase(4, "Lompat Gila")).thenReturn(Optional.empty());
        when(exerciseRepository.findFirstByOwnerUserIsNullAndNamaGerakanIgnoreCase("Lompat Gila")).thenReturn(Optional.empty());
        when(exerciseRepository.saveAndFlush(any(Exercise.class))).thenAnswer(inv -> inv.getArgument(0));
        when(workoutSessionRepository.findByClientKey("sess-existing")).thenReturn(Optional.of(new WorkoutSession()));

        Map<String, Integer> stats = service.migrateLegacyRecords();

        assertThat(stats.get("migratedCustomExercises")).isEqualTo(1);
        assertThat(stats.get("skippedSessions")).isEqualTo(1);
        verify(userDataRecordRepository, never()).deleteAllByOwnerEmailAndDataType(anyString(), anyString());
        verify(userDataRecordRepository, never()).delete(any());
    }
}
