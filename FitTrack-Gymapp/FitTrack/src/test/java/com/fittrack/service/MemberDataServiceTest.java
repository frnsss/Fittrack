package com.fittrack.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fittrack.model.User;
import com.fittrack.model.UserDataRecord;
import com.fittrack.repository.UserDataRecordRepository;
import com.fittrack.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MemberDataServiceTest {

    @Mock
    private UserDataRecordRepository repository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private WorkoutRelationalService workoutRelationalService;

    private MemberDataService service;

    @BeforeEach
    void setUp() {
        service = new MemberDataService(repository, userRepository, new ObjectMapper(), jdbcTemplate, workoutRelationalService);
    }

    @Test
    void saveRecord_delegatesSessionsToRelationalServiceWithoutDeletingPrevious() {
        when(workoutRelationalService.saveSession(eq("andi@email.com"), isNull(), anyMap(), eq(false)))
                .thenReturn(Map.of("id", "sess-1", "name", "Push Day"))
                .thenReturn(Map.of("id", "sess-2", "name", "Pull Day"));

        Map<String, Object> s1 = service.saveRecord("Andi@Email.com ", "sessions", null, Map.of(
                "id", "sess-1",
                "name", "Push Day",
                "date", "2026-12-20",
                "exercises", List.of()
        ));
        Map<String, Object> s2 = service.saveRecord("andi@email.com", "sessions", null, Map.of(
                "id", "sess-2",
                "name", "Pull Day",
                "date", "2026-12-21",
                "exercises", List.of()
        ));

        assertThat(s1.get("id")).isEqualTo("sess-1");
        assertThat(s2.get("id")).isEqualTo("sess-2");
        verify(repository, never()).deleteAllByOwnerEmailAndDataType(anyString(), anyString());
        verify(workoutRelationalService, times(2)).saveSession(eq("andi@email.com"), isNull(), anyMap(), eq(false));
    }

    @Test
    void listRecords_returnsMeasurementsNewestFirstAndPopulatesMissingId() {
        UserDataRecord r1 = new UserDataRecord();
        r1.setRecordKey("meas-2");
        r1.setPayload("{\"weight\":70,\"date\":\"2026-12-22\"}");

        UserDataRecord r2 = new UserDataRecord();
        r2.setRecordKey("meas-1");
        r2.setPayload("{\"id\":\"meas-1\",\"weight\":71,\"date\":\"2026-12-20\"}");

        when(repository.findAllByOwnerEmailAndDataTypeOrderByIdDesc("andi@email.com", "measurements"))
                .thenReturn(List.of(r1, r2));

        List<JsonNode> list = service.listRecords("andi@email.com", "measurements");

        assertThat(list).hasSize(2);
        assertThat(list.get(0).get("id").asText()).isEqualTo("meas-2");
        assertThat(list.get(1).get("id").asText()).isEqualTo("meas-1");
    }

    @Test
    void replaceAllRecords_flushesDeleteBeforeReinsertAndDeduplicatesKeysForRoutines() {
        int count = service.replaceAllRecords("andi@email.com", "routines", List.of(
                Map.of("id", "dup-1", "name", "Old"),
                Map.of("id", "dup-1", "name", "New"),
                Map.of("id", "uniq-2", "name", "Second")
        ));

        assertThat(count).isEqualTo(2);
        var order = inOrder(repository);
        order.verify(repository).deleteAllByOwnerEmailAndDataType("andi@email.com", "routines");
        order.verify(repository).flush();
        order.verify(repository).saveAll(anyList());
        order.verify(repository).flush();
    }

    @Test
    void resetWorkoutData_deletesOnlyAuthenticatedMemberWorkoutDataInFkOrder() {
        User user = new User();
        user.setId(2);
        user.setEmail("andi@email.com");

        when(repository.deleteAllByOwnerEmailAndDataTypeIn("andi@email.com", MemberDataService.RESET_DATA_TYPES))
                .thenReturn(5L);
        when(userRepository.findByEmail("andi@email.com")).thenReturn(user);
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), anyString())).thenReturn(1);
        when(jdbcTemplate.update(contains("DELETE wl FROM workout_logs"), eq(2))).thenReturn(8);
        when(jdbcTemplate.update(contains("DELETE FROM workout_sessions"), eq(2))).thenReturn(3);
        when(jdbcTemplate.update(contains("DELETE FROM exercises"), eq(2))).thenReturn(1);
        when(jdbcTemplate.update(contains("DELETE FROM body_measurements"), eq(2))).thenReturn(2);

        Map<String, Object> result = service.resetWorkoutData("Andi@Email.com");

        assertThat(result.get("ok")).isEqualTo(true);
        assertThat(result.get("deletedRecords")).isEqualTo(5L);
        assertThat(result.get("deletedWorkoutLogs")).isEqualTo(8);
        assertThat(result.get("deletedWorkoutSessions")).isEqualTo(3);
        assertThat(result.get("deletedCustomExercises")).isEqualTo(1);
        assertThat(result.get("deletedBodyMeasurements")).isEqualTo(2);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> typesCaptor = ArgumentCaptor.forClass(List.class);
        verify(repository).deleteAllByOwnerEmailAndDataTypeIn(eq("andi@email.com"), typesCaptor.capture());
        assertThat(typesCaptor.getValue())
                .containsExactlyInAnyOrder("sessions", "routines", "measurements", "custom-exercises")
                .doesNotContain("memberships");

        var order = inOrder(jdbcTemplate);
        order.verify(jdbcTemplate).update(contains("DELETE wl FROM workout_logs"), eq(2));
        order.verify(jdbcTemplate).update(contains("DELETE FROM workout_sessions"), eq(2));
        order.verify(jdbcTemplate).update(contains("DELETE FROM exercises"), eq(2));
        order.verify(jdbcTemplate).update(contains("DELETE FROM body_measurements"), eq(2));

        verify(userRepository, never()).delete(any());
        verify(userRepository, never()).deleteById(any());
    }
}
