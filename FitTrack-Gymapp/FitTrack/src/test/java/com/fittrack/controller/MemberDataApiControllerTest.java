package com.fittrack.controller;

import com.fittrack.service.FitTrackUserDetailsService;
import com.fittrack.service.MemberDataService;
import com.fittrack.service.WorkoutRelationalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = MemberDataApiController.class)
@AutoConfigureMockMvc(addFilters = false)
class MemberDataApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MemberDataService memberDataService;

    @MockitoBean
    private WorkoutRelationalService workoutRelationalService;

    @MockitoBean
    private FitTrackUserDetailsService userDetailsService;

    private final Authentication memberAuth =
            new UsernamePasswordAuthenticationToken("andi@email.com", "pw", List.of());

    @Test
    void saveSession_returnsSavedPayloadWithUniqueId() throws Exception {
        when(memberDataService.isValidType("sessions")).thenReturn(true);
        when(memberDataService.saveRecord(eq("andi@email.com"), eq("sessions"), isNull(), anyMap()))
                .thenReturn(Map.of("id", "sess-123", "name", "Push Day", "date", "2026-12-25"));

        mockMvc.perform(post("/api/member/data/sessions")
                        .principal(memberAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"sess-123\",\"name\":\"Push Day\",\"date\":\"2026-12-25\",\"exercises\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("sess-123"))
                .andExpect(jsonPath("$.name").value("Push Day"));
    }

    @Test
    void resetEndpoint_deletesWorkoutDataAndReturnsSummary() throws Exception {
        when(memberDataService.resetWorkoutData("andi@email.com"))
                .thenReturn(Map.of("ok", true, "deletedRecords", 4, "message", "Semua data latihan berhasil dihapus dari database."));

        mockMvc.perform(delete("/api/member/data/reset").principal(memberAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.deletedRecords").value(4))
                .andExpect(jsonPath("$.message").value("Semua data latihan berhasil dihapus dari database."));
    }

    @Test
    void databaseError_returnsJsonErrorMessageInsteadOfHtml() throws Exception {
        when(memberDataService.resetWorkoutData("andi@email.com"))
                .thenThrow(new RuntimeException("Connection refused to MySQL"));

        mockMvc.perform(delete("/api/member/data/reset").principal(memberAuth))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Terjadi kesalahan database: Connection refused to MySQL"));
    }

    @Test
    void personalRecordsEndpoint_returnsRelationalRecords() throws Exception {
        when(workoutRelationalService.getPersonalRecords("andi@email.com"))
                .thenReturn(List.of(Map.of("name", "Lompat Gila", "weight", 20.0, "reps", 10, "volume", 200.0)));

        mockMvc.perform(get("/api/member/data/personal-records").principal(memberAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Lompat Gila"))
                .andExpect(jsonPath("$[0].weight").value(20.0))
                .andExpect(jsonPath("$[0].reps").value(10));
    }

    @Test
    void unauthenticatedRequests_return401Json() throws Exception {
        mockMvc.perform(delete("/api/member/data/reset"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
    }
}
