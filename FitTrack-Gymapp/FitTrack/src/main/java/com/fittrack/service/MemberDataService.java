package com.fittrack.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fittrack.model.User;
import com.fittrack.model.UserDataRecord;
import com.fittrack.repository.UserDataRecordRepository;
import com.fittrack.repository.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class MemberDataService {

    public static final Set<String> ALLOWED_TYPES = Set.of(
            "sessions", "routines", "measurements", "custom-exercises", "memberships"
    );

    public static final List<String> RESET_DATA_TYPES = List.of(
            "sessions", "routines", "measurements", "custom-exercises"
    );

    private static final Set<String> NEWEST_FIRST_TYPES = Set.of(
            "sessions", "measurements", "memberships"
    );

    private final UserDataRecordRepository repository;
    private final UserRepository userRepository;
    private final ObjectMapper mapper;
    private final JdbcTemplate jdbcTemplate;
    private final WorkoutRelationalService workoutRelationalService;

    public MemberDataService(UserDataRecordRepository repository,
                             UserRepository userRepository,
                             ObjectMapper mapper,
                             JdbcTemplate jdbcTemplate,
                             WorkoutRelationalService workoutRelationalService) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.jdbcTemplate = jdbcTemplate;
        this.workoutRelationalService = workoutRelationalService;
    }

    public String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isValidType(String type) {
        return type != null && ALLOWED_TYPES.contains(type);
    }

    @Transactional(readOnly = true)
    public List<JsonNode> listRecords(String ownerEmail, String type) {
        String owner = normalizeEmail(ownerEmail);

        if ("sessions".equals(type)) {
            return workoutRelationalService.listSessions(owner).stream()
                    .<JsonNode>map(mapper::valueToTree)
                    .toList();
        }
        if ("custom-exercises".equals(type)) {
            return workoutRelationalService.listCustomExercises(owner).stream()
                    .<JsonNode>map(mapper::valueToTree)
                    .toList();
        }

        List<UserDataRecord> records = NEWEST_FIRST_TYPES.contains(type)
                ? repository.findAllByOwnerEmailAndDataTypeOrderByIdDesc(owner, type)
                : repository.findAllByOwnerEmailAndDataTypeOrderByIdAsc(owner, type);

        List<JsonNode> result = new ArrayList<>(records.size());
        for (UserDataRecord r : records) {
            try {
                JsonNode node = mapper.readTree(r.getPayload());
                if (node != null && node.isObject()) {
                    ObjectNode obj = (ObjectNode) node;
                    if (!obj.hasNonNull("id") || obj.get("id").asText().isBlank()) {
                        obj.put("id", r.getRecordKey());
                    }
                    result.add(obj);
                }
            } catch (Exception ignored) {

            }
        }
        return result;
    }

    @Transactional
    public Map<String, Object> saveRecord(String ownerEmail, String type, String forcedKey, Map<String, Object> rawBody) {
        String owner = normalizeEmail(ownerEmail);

        if ("sessions".equals(type)) {
            return workoutRelationalService.saveSession(owner, forcedKey, rawBody, forcedKey != null);
        }
        if ("custom-exercises".equals(type)) {
            return workoutRelationalService.saveCustomExercise(owner, forcedKey, rawBody);
        }

        Map<String, Object> body = new LinkedHashMap<>(rawBody == null ? Map.of() : rawBody);
        String key = resolveRecordKey(forcedKey != null ? forcedKey : body.get("id"), type);
        body.put("id", key);

        if ("measurements".equals(type)) {
            Object dateVal = body.get("date");
            if (dateVal == null || String.valueOf(dateVal).isBlank()) {
                body.put("date", LocalDate.now().toString());
            }
        } else if ("routines".equals(type) || "memberships".equals(type)) {
            Object createdAt = body.get("createdAt");
            if (createdAt == null || String.valueOf(createdAt).isBlank()) {
                body.put("createdAt", LocalDateTime.now().toString());
            }
        }

        String payload;
        try {
            payload = mapper.writeValueAsString(body);
        } catch (Exception e) {
            throw new IllegalArgumentException("Format data JSON tidak valid: " + e.getMessage(), e);
        }

        UserDataRecord record = repository
                .findByOwnerEmailAndDataTypeAndRecordKey(owner, type, key)
                .orElseGet(UserDataRecord::new);

        record.setOwnerEmail(owner);
        record.setDataType(type);
        record.setRecordKey(key);
        record.setPayload(payload);
        record.setUpdatedAt(LocalDateTime.now());
        repository.saveAndFlush(record);

        return body;
    }

    @Transactional
    public int replaceAllRecords(String ownerEmail, String type, List<Map<String, Object>> items) {
        String owner = normalizeEmail(ownerEmail);
        List<Map<String, Object>> safeItems = items == null ? List.of() : items;

        if ("sessions".equals(type)) {
            int savedCount = 0;
            for (Map<String, Object> item : safeItems) {
                if (item == null) continue;
                workoutRelationalService.saveSession(owner, null, item, true);
                savedCount++;
            }
            return savedCount;
        }
        if ("custom-exercises".equals(type)) {
            int savedCount = 0;
            for (Map<String, Object> item : safeItems) {
                if (item == null) continue;
                workoutRelationalService.saveCustomExercise(owner, null, item);
                savedCount++;
            }
            return savedCount;
        }

        Map<String, Map<String, Object>> deduplicated = new LinkedHashMap<>();
        for (Map<String, Object> rawItem : safeItems) {
            if (rawItem == null) continue;
            Map<String, Object> item = new LinkedHashMap<>(rawItem);
            String key = resolveRecordKey(item.get("id"), type);
            item.put("id", key);
            deduplicated.put(key, item);
        }

        repository.deleteAllByOwnerEmailAndDataType(owner, type);
        repository.flush();

        List<Map.Entry<String, Map<String, Object>>> entries = new ArrayList<>(deduplicated.entrySet());
        if (NEWEST_FIRST_TYPES.contains(type)) {
            Collections.reverse(entries);
        }

        LocalDateTime now = LocalDateTime.now();
        List<UserDataRecord> toSave = new ArrayList<>(entries.size());
        for (Map.Entry<String, Map<String, Object>> entry : entries) {
            UserDataRecord record = new UserDataRecord();
            record.setOwnerEmail(owner);
            record.setDataType(type);
            record.setRecordKey(entry.getKey());
            try {
                record.setPayload(mapper.writeValueAsString(entry.getValue()));
            } catch (Exception e) {
                throw new IllegalArgumentException("Format data JSON tidak valid: " + e.getMessage(), e);
            }
            record.setUpdatedAt(now);
            toSave.add(record);
        }

        if (!toSave.isEmpty()) {
            repository.saveAll(toSave);
            repository.flush();
        }
        return toSave.size();
    }

    @Transactional
    public long deleteRecord(String ownerEmail, String type, String key) {
        String owner = normalizeEmail(ownerEmail);
        String cleanKey = key == null ? "" : key.trim();
        if (cleanKey.isEmpty()) {
            return 0L;
        }
        if ("sessions".equals(type)) {
            return workoutRelationalService.deleteSession(owner, cleanKey);
        }
        if ("custom-exercises".equals(type)) {
            return workoutRelationalService.deleteCustomExercise(owner, cleanKey);
        }
        long deleted = repository.deleteByOwnerEmailAndDataTypeAndRecordKey(owner, type, cleanKey);
        repository.flush();
        return deleted;
    }

    @Transactional
    public long clearType(String ownerEmail, String type) {
        String owner = normalizeEmail(ownerEmail);
        if ("sessions".equals(type)) {
            long legacyDeleted = repository.deleteAllByOwnerEmailAndDataType(owner, type);
            repository.flush();
            User user = userRepository.findByEmail(owner);
            if (user != null && user.getId() != null) {
                int logs = jdbcTemplate.update(
                        "DELETE wl FROM workout_logs wl INNER JOIN workout_sessions ws ON wl.session_id = ws.id WHERE ws.user_id = ?",
                        user.getId()
                );
                int sessions = jdbcTemplate.update("DELETE FROM workout_sessions WHERE user_id = ?", user.getId());
                return legacyDeleted + logs + sessions;
            }
            return legacyDeleted;
        }
        long deleted = repository.deleteAllByOwnerEmailAndDataType(owner, type);
        repository.flush();
        return deleted;
    }

    @Transactional
    public Map<String, Object> resetWorkoutData(String ownerEmail) {
        String owner = normalizeEmail(ownerEmail);

        long deletedRecords = repository.deleteAllByOwnerEmailAndDataTypeIn(owner, RESET_DATA_TYPES);
        repository.flush();

        int deletedWorkoutLogs = 0;
        int deletedWorkoutSessions = 0;
        int deletedCustomExercises = 0;
        int deletedBodyMeasurements = 0;

        User user = userRepository.findByEmail(owner);
        if (user != null && user.getId() != null) {
            Integer userId = user.getId();
            if (tableExists("workout_logs") && tableExists("workout_sessions")) {
                deletedWorkoutLogs = jdbcTemplate.update(
                        "DELETE wl FROM workout_logs wl INNER JOIN workout_sessions ws ON wl.session_id = ws.id WHERE ws.user_id = ?",
                        userId
                );
            }
            if (tableExists("workout_sessions")) {
                deletedWorkoutSessions = jdbcTemplate.update(
                        "DELETE FROM workout_sessions WHERE user_id = ?",
                        userId
                );
            }
            if (tableExists("exercises")) {
                deletedCustomExercises = jdbcTemplate.update(
                        "DELETE FROM exercises WHERE owner_user_id = ? AND id NOT IN (SELECT DISTINCT exercise_id FROM workout_logs)",
                        userId
                );
            }
            if (tableExists("body_measurements")) {
                deletedBodyMeasurements = jdbcTemplate.update(
                        "DELETE FROM body_measurements WHERE user_id = ?",
                        userId
                );
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("deletedRecords", deletedRecords);
        result.put("deletedWorkoutLogs", deletedWorkoutLogs);
        result.put("deletedWorkoutSessions", deletedWorkoutSessions);
        result.put("deletedCustomExercises", deletedCustomExercises);
        result.put("deletedBodyMeasurements", deletedBodyMeasurements);
        result.put("message", "Semua data latihan berhasil dihapus dari database.");
        return result;
    }

    private boolean tableExists(String tableName) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?",
                    Integer.class,
                    tableName
            );
            return count != null && count > 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    private String resolveRecordKey(Object rawKey, String type) {
        String candidate = rawKey == null ? "" : String.valueOf(rawKey).trim();
        if (candidate.isEmpty() || "null".equalsIgnoreCase(candidate) || "undefined".equalsIgnoreCase(candidate)) {
            candidate = typePrefix(type) + "-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8);
        }
        return candidate.length() > 80 ? candidate.substring(0, 80) : candidate;
    }

    private String typePrefix(String type) {
        return switch (type) {
            case "sessions" -> "sess";
            case "routines" -> "rout";
            case "measurements" -> "meas";
            case "custom-exercises" -> "cex";
            case "memberships" -> "mem";
            default -> "rec";
        };
    }
}
