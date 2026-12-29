package com.fittrack.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fittrack.service.MemberDataService;
import com.fittrack.service.WorkoutRelationalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/member/data")
public class MemberDataApiController {

    private static final Logger log = LoggerFactory.getLogger(MemberDataApiController.class);

    private final MemberDataService memberDataService;
    private final WorkoutRelationalService workoutRelationalService;

    public MemberDataApiController(MemberDataService memberDataService,
                                   WorkoutRelationalService workoutRelationalService) {
        this.memberDataService = memberDataService;
        this.workoutRelationalService = workoutRelationalService;
    }

    @GetMapping("/personal-records")
    public ResponseEntity<?> getPersonalRecords(Authentication auth) {
        if (auth == null || auth.getName() == null || auth.getName().isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Sesi login berakhir. Silakan login kembali."));
        }
        return ResponseEntity.ok(workoutRelationalService.getPersonalRecords(auth.getName()));
    }

    @GetMapping("/{type}")
    public ResponseEntity<?> list(@PathVariable String type, Authentication auth) {
        if (auth == null || auth.getName() == null || auth.getName().isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Sesi login berakhir. Silakan login kembali."));
        }
        if (!memberDataService.isValidType(type)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Jenis data tidak valid: " + type));
        }
        List<JsonNode> data = memberDataService.listRecords(auth.getName(), type);
        return ResponseEntity.ok(data);
    }

    @PutMapping("/{type}")
    public ResponseEntity<?> replace(@PathVariable String type,
                                     @RequestBody List<Map<String, Object>> items,
                                     Authentication auth) {
        if (auth == null || auth.getName() == null || auth.getName().isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Sesi login berakhir. Silakan login kembali."));
        }
        if (!memberDataService.isValidType(type)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Jenis data tidak valid: " + type));
        }
        int count = memberDataService.replaceAllRecords(auth.getName(), type, items);
        return ResponseEntity.ok(Map.of("ok", true, "count", count));
    }

    @PostMapping("/{type}")
    public ResponseEntity<?> save(@PathVariable String type,
                                  @RequestBody Map<String, Object> body,
                                  Authentication auth) {
        if (auth == null || auth.getName() == null || auth.getName().isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Sesi login berakhir. Silakan login kembali."));
        }
        if (!memberDataService.isValidType(type)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Jenis data tidak valid: " + type));
        }
        if (body == null || body.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Data tidak boleh kosong."));
        }
        Map<String, Object> saved = memberDataService.saveRecord(auth.getName(), type, null, body);
        return ResponseEntity.ok(saved);
    }

    @PutMapping("/{type}/{key}")
    public ResponseEntity<?> update(@PathVariable String type,
                                    @PathVariable String key,
                                    @RequestBody Map<String, Object> body,
                                    Authentication auth) {
        if (auth == null || auth.getName() == null || auth.getName().isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Sesi login berakhir. Silakan login kembali."));
        }
        if (!memberDataService.isValidType(type)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Jenis data tidak valid: " + type));
        }
        if (body == null || body.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Data tidak boleh kosong."));
        }
        Map<String, Object> saved = memberDataService.saveRecord(auth.getName(), type, key, body);
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/reset")
    public ResponseEntity<?> resetAllWorkoutData(Authentication auth) {
        if (auth == null || auth.getName() == null || auth.getName().isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Sesi login berakhir. Silakan login kembali."));
        }
        Map<String, Object> result = memberDataService.resetWorkoutData(auth.getName());
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{type}/{key}")
    public ResponseEntity<?> delete(@PathVariable String type,
                                    @PathVariable String key,
                                    Authentication auth) {
        if (auth == null || auth.getName() == null || auth.getName().isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Sesi login berakhir. Silakan login kembali."));
        }
        if (!memberDataService.isValidType(type)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Jenis data tidak valid: " + type));
        }
        long deleted = memberDataService.deleteRecord(auth.getName(), type, key);
        return ResponseEntity.ok(Map.of("ok", true, "deleted", deleted));
    }

    @DeleteMapping("/{type}")
    public ResponseEntity<?> clear(@PathVariable String type, Authentication auth) {
        if (auth == null || auth.getName() == null || auth.getName().isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Sesi login berakhir. Silakan login kembali."));
        }
        if (!memberDataService.isValidType(type)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Jenis data tidak valid: " + type));
        }
        long deleted = memberDataService.clearType(auth.getName(), type);
        return ResponseEntity.ok(Map.of("ok", true, "deleted", deleted));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of(
                "error", ex.getMessage() != null ? ex.getMessage() : "Permintaan tidak valid."
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleDatabaseError(Exception ex) {
        log.error("MemberDataApiController error", ex);
        Throwable root = ex;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String detail = root.getMessage() != null && !root.getMessage().isBlank()
                ? root.getMessage()
                : ex.getClass().getSimpleName();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Terjadi kesalahan database: " + detail
        ));
    }
}
