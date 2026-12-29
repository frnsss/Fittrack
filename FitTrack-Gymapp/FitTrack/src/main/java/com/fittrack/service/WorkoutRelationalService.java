package com.fittrack.service;

import com.fasterxml.jackson.databind.JsonNode;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Service
public class WorkoutRelationalService {

    private static final Logger log = LoggerFactory.getLogger(WorkoutRelationalService.class);

    private static final Set<String> VALID_SET_TYPES = Set.of("Normal", "Warm-up", "Failure", "Drop Set");

    private final UserRepository userRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final WorkoutLogRepository workoutLogRepository;
    private final UserDataRecordRepository userDataRecordRepository;
    private final ObjectMapper mapper;

    public WorkoutRelationalService(UserRepository userRepository,
                                    ExerciseRepository exerciseRepository,
                                    WorkoutSessionRepository workoutSessionRepository,
                                    WorkoutLogRepository workoutLogRepository,
                                    UserDataRecordRepository userDataRecordRepository,
                                    ObjectMapper mapper) {
        this.userRepository = userRepository;
        this.exerciseRepository = exerciseRepository;
        this.workoutSessionRepository = workoutSessionRepository;
        this.workoutLogRepository = workoutLogRepository;
        this.userDataRecordRepository = userDataRecordRepository;
        this.mapper = mapper;
    }

    private User requireUser(String email) {
        String clean = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(clean);
        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("Akun member tidak ditemukan: " + clean);
        }
        return user;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listCustomExercises(String ownerEmail) {
        User user = requireUser(ownerEmail);
        return exerciseRepository.findByOwnerUserIdOrderByIdAsc(user.getId()).stream()
                .map(this::toExerciseDto)
                .toList();
    }

    @Transactional
    public Map<String, Object> saveCustomExercise(String ownerEmail, String forcedKey, Map<String, Object> body) {
        User user = requireUser(ownerEmail);
        String name = safeString(body.get("name"), 100);
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Nama gerakan wajib diisi.");
        }
        String muscle = safeString(body.get("muscle"), 50);
        if (muscle.isEmpty()) muscle = "Other";
        String equipment = safeString(body.get("equipment"), 50);
        if (equipment.isEmpty()) equipment = "Custom";
        String description = safeString(body.get("description"), 1000);
        String rawKey = forcedKey != null ? forcedKey : safeString(body.get("id"), 80);

        Exercise saved = resolveOrCreateExercise(user, rawKey, name, muscle, equipment, description, true);
        return toExerciseDto(saved);
    }

    @Transactional
    public long deleteCustomExercise(String ownerEmail, String keyOrId) {
        User user = requireUser(ownerEmail);
        String clean = safeString(keyOrId, 80);
        if (clean.isEmpty()) return 0L;

        Exercise ex = findPersonalExercise(user.getId(), clean);
        if (ex == null) return 0L;

        if (workoutLogRepository.existsByExerciseIdAndSessionUserIdNot(ex.getId(), user.getId())) {
            throw new IllegalArgumentException("Gerakan ini sudah dipakai oleh member lain dan tidak dapat dihapus.");
        }
        boolean usedInOwnLogs = workoutLogRepository.findAllByUserIdWithSessionAndExercise(user.getId()).stream()
                .anyMatch(wl -> wl.getExercise() != null && Objects.equals(wl.getExercise().getId(), ex.getId()));
        if (usedInOwnLogs) {
            throw new IllegalArgumentException("Gerakan sudah tercatat dalam riwayat sesi latihan. Hapus sesi terkait terlebih dahulu atau gunakan Reset Data.");
        }

        String keyToClean = ex.getClientKey();
        exerciseRepository.delete(ex);
        exerciseRepository.flush();

        if (keyToClean != null && !keyToClean.isBlank()) {
            userDataRecordRepository.deleteByOwnerEmailAndDataTypeAndRecordKey(
                    user.getEmail().trim().toLowerCase(Locale.ROOT), "custom-exercises", keyToClean
            );
        }
        return 1L;
    }

    private Exercise findPersonalExercise(Integer userId, String keyOrId) {
        Optional<Exercise> byKey = exerciseRepository.findByClientKey(keyOrId);
        if (byKey.isPresent() && byKey.get().getOwnerUser() != null
                && Objects.equals(byKey.get().getOwnerUser().getId(), userId)) {
            return byKey.get();
        }
        Integer numId = parsePositiveInt(keyOrId);
        if (numId != null) {
            Optional<Exercise> byId = exerciseRepository.findById(numId);
            if (byId.isPresent() && byId.get().getOwnerUser() != null
                    && Objects.equals(byId.get().getOwnerUser().getId(), userId)) {
                return byId.get();
            }
        }
        return null;
    }

    @Transactional
    public Exercise resolveOrCreateExercise(User owner,
                                            String rawKey,
                                            String rawName,
                                            String rawMuscle,
                                            String rawEquipment,
                                            String rawDescription,
                                            boolean isPersonalCustom) {
        String key = safeString(rawKey, 80);
        String name = safeString(rawName, 100);
        String muscle = safeString(rawMuscle, 50);
        if (muscle.isEmpty()) muscle = "Other";
        String equipment = safeString(rawEquipment, 50);
        if (equipment.isEmpty()) equipment = isPersonalCustom ? "Custom" : "Other";

        if (!key.isEmpty()) {
            Optional<Exercise> byKey = exerciseRepository.findByClientKey(key);
            if (byKey.isPresent()) {
                Exercise existing = byKey.get();
                if (existing.getOwnerUser() == null
                        || (owner != null && Objects.equals(existing.getOwnerUser().getId(), owner.getId()))) {
                    return existing;
                }
                key = generateKey("cex");
            }
        }

        Integer numId = parsePositiveInt(key);
        if (numId != null) {
            Optional<Exercise> byId = exerciseRepository.findById(numId);
            if (byId.isPresent()) {
                Exercise existing = byId.get();
                if (existing.getOwnerUser() == null
                        || (owner != null && Objects.equals(existing.getOwnerUser().getId(), owner.getId()))) {
                    return existing;
                }
            }
        }

        if (!name.isEmpty()) {
            if (owner != null && owner.getId() != null) {
                Optional<Exercise> personalMatch = exerciseRepository
                        .findFirstByOwnerUserIdAndNamaGerakanIgnoreCase(owner.getId(), name);
                if (personalMatch.isPresent()) {
                    return personalMatch.get();
                }
            }
            Optional<Exercise> globalMatch = exerciseRepository
                    .findFirstByOwnerUserIsNullAndNamaGerakanIgnoreCase(name);
            if (globalMatch.isPresent()) {
                return globalMatch.get();
            }
        }

        String finalName = !name.isEmpty() ? name : (!key.isEmpty() ? key : "Custom Exercise");
        Exercise created = new Exercise();
        created.setNamaGerakan(finalName.length() > 100 ? finalName.substring(0, 100) : finalName);
        created.setKategoriOtot(muscle);
        created.setPeralatan(equipment);
        if (rawDescription != null && !rawDescription.isBlank()) {
            created.setDeskripsi(rawDescription);
        }
        if (isPersonalCustom && owner != null) {
            created.setOwnerUser(owner);
            created.setClientKey(key.isEmpty() ? generateKey("cex") : key);
        } else if (owner != null && key.startsWith("cex-")) {
            created.setOwnerUser(owner);
            created.setClientKey(key);
        }
        return exerciseRepository.saveAndFlush(created);
    }

    private Map<String, Object> toExerciseDto(Exercise e) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", (e.getClientKey() != null && !e.getClientKey().isBlank()) ? e.getClientKey() : String.valueOf(e.getId()));
        dto.put("dbId", e.getId());
        dto.put("name", e.getNamaGerakan());
        dto.put("muscle", e.getKategoriOtot());
        dto.put("equipment", e.getPeralatan());
        dto.put("description", e.getDeskripsi() == null ? "" : e.getDeskripsi());
        dto.put("isCustom", e.getOwnerUser() != null);
        return dto;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listSessions(String ownerEmail) {
        User user = requireUser(ownerEmail);
        List<WorkoutSession> sessions = workoutSessionRepository.findByUserIdOrderByTanggalLatihanDescIdDesc(user.getId());
        if (sessions.isEmpty()) return List.of();

        List<Integer> sessionIds = sessions.stream().map(WorkoutSession::getId).toList();
        List<WorkoutLog> allLogs = workoutLogRepository.findBySessionIdInOrderBySessionIdAscIdAsc(sessionIds);

        Map<Integer, List<WorkoutLog>> logsBySession = new HashMap<>();
        for (WorkoutLog wl : allLogs) {
            if (wl.getSession() == null) continue;
            logsBySession.computeIfAbsent(wl.getSession().getId(), k -> new ArrayList<>()).add(wl);
        }

        List<Map<String, Object>> result = new ArrayList<>(sessions.size());
        for (WorkoutSession ws : sessions) {
            result.add(toSessionDto(ws, logsBySession.getOrDefault(ws.getId(), List.of())));
        }
        return result;
    }

    @Transactional
    public Map<String, Object> saveSession(String ownerEmail,
                                           String forcedKey,
                                           Map<String, Object> body,
                                           boolean allowUpdateExisting) {
        User user = requireUser(ownerEmail);
        String clientKey = resolveSessionKey(forcedKey != null ? forcedKey : body.get("id"));

        WorkoutSession existingByKey = workoutSessionRepository.findByClientKey(clientKey).orElse(null);
        if (existingByKey != null) {
            boolean belongsToUser = existingByKey.getUser() != null
                    && Objects.equals(existingByKey.getUser().getId(), user.getId());
            if (!belongsToUser) {
                clientKey = generateKey("sess");
                existingByKey = null;
            } else if (!allowUpdateExisting) {
                List<WorkoutLog> existingLogs = workoutLogRepository.findBySessionIdOrderByIdAsc(existingByKey.getId());
                return toSessionDto(existingByKey, existingLogs);
            }
        }

        WorkoutSession ws = existingByKey != null ? existingByKey : new WorkoutSession();
        ws.setUser(user);
        ws.setClientKey(clientKey);

        String title = safeString(body.get("name"), 120);
        if (title.isEmpty()) title = safeString(body.get("judulSesi"), 120);
        ws.setJudulSesi(title.isEmpty() ? "Sesi Latihan" : title);

        LocalDate date = parseLocalDate(body.get("date"));
        ws.setTanggalLatihan(date);

        int durationSecs = parseNonNegativeInt(body.get("durationSecs"));
        int durationMins = durationSecs > 0
                ? Math.max(1, (int) Math.round(durationSecs / 60.0))
                : parseNonNegativeInt(body.get("durationMins"));
        ws.setDurasiDetik(durationSecs);
        ws.setDurasiMenit(durationMins);

        String notes = safeString(body.get("notes"), 4000);
        ws.setCatatan(notes.isEmpty() ? null : notes);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> exercisesList = body.get("exercises") instanceof List<?> list
                ? (List<Map<String, Object>>) list
                : List.of();

        BigDecimal totalVolume = BigDecimal.ZERO;
        List<WorkoutLog> logsToSave = new ArrayList<>();

        for (Map<String, Object> exMap : exercisesList) {
            if (exMap == null) continue;
            String exId = safeString(exMap.get("exerciseId"), 80);
            String exName = safeString(exMap.get("name"), 100);
            String exMuscle = safeString(exMap.get("muscle"), 50);
            String exNotes = safeString(exMap.get("notes"), 255);

            Exercise exercise = resolveOrCreateExercise(user, exId, exName, exMuscle, null, null, false);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> setsList = exMap.get("sets") instanceof List<?> sl
                    ? (List<Map<String, Object>>) sl
                    : List.of();

            int setNumber = 1;
            for (Map<String, Object> setMap : setsList) {
                if (setMap == null) continue;
                BigDecimal weight = parseBigDecimal(setMap.get("weight"), BigDecimal.ZERO, new BigDecimal("9999.99"));
                int reps = parseNonNegativeInt(setMap.get("reps"));
                BigDecimal rpe = parseNullableRpe(setMap.get("rpe"));
                String setType = normalizeSetType(setMap.get("type"));
                boolean done = parseBoolean(setMap.get("done"), false);

                WorkoutLog wl = new WorkoutLog();
                wl.setExercise(exercise);
                wl.setSetKe(setNumber++);
                wl.setBebanKg(weight);
                wl.setRepetisi(reps);
                wl.setRpe(rpe);
                wl.setTipeSet(setType);
                wl.setCatatan(exNotes.isEmpty() ? null : exNotes);
                wl.setSelesai(done);

                totalVolume = totalVolume.add(weight.multiply(BigDecimal.valueOf(reps)));
                logsToSave.add(wl);
            }
        }

        ws.setTotalVolumeKg(totalVolume.setScale(2, RoundingMode.HALF_UP));
        ws = workoutSessionRepository.saveAndFlush(ws);

        if (existingByKey != null && allowUpdateExisting) {
            workoutLogRepository.deleteBySessionId(ws.getId());
            workoutLogRepository.flush();
        }

        for (WorkoutLog wl : logsToSave) {
            wl.setSession(ws);
        }
        if (!logsToSave.isEmpty()) {
            workoutLogRepository.saveAll(logsToSave);
            workoutLogRepository.flush();
        }

        return toSessionDto(ws, logsToSave);
    }

    @Transactional
    public long deleteSession(String ownerEmail, String keyOrId) {
        User user = requireUser(ownerEmail);
        String clean = safeString(keyOrId, 80);
        if (clean.isEmpty()) return 0L;

        WorkoutSession ws = workoutSessionRepository.findByClientKeyAndUserId(clean, user.getId()).orElse(null);
        if (ws == null) {
            Integer numId = parsePositiveInt(clean);
            if (numId != null) {
                ws = workoutSessionRepository.findByIdAndUserId(numId, user.getId()).orElse(null);
            }
        }
        if (ws == null) return 0L;

        String keyToClean = ws.getClientKey();
        workoutLogRepository.deleteBySessionId(ws.getId());
        workoutLogRepository.flush();
        workoutSessionRepository.delete(ws);
        workoutSessionRepository.flush();

        if (keyToClean != null && !keyToClean.isBlank()) {
            userDataRecordRepository.deleteByOwnerEmailAndDataTypeAndRecordKey(
                    user.getEmail().trim().toLowerCase(Locale.ROOT), "sessions", keyToClean
            );
        }
        return 1L;
    }

    private Map<String, Object> toSessionDto(WorkoutSession ws, List<WorkoutLog> logs) {
        Map<String, Object> dto = new LinkedHashMap<>();
        String logicalId = (ws.getClientKey() != null && !ws.getClientKey().isBlank())
                ? ws.getClientKey()
                : String.valueOf(ws.getId());
        dto.put("id", logicalId);
        dto.put("dbId", ws.getId());
        dto.put("name", ws.getJudulSesi());
        dto.put("date", ws.getTanggalLatihan() != null ? ws.getTanggalLatihan().toString() : LocalDate.now().toString());
        int durSecs = ws.getDurasiDetik() != null && ws.getDurasiDetik() > 0
                ? ws.getDurasiDetik()
                : (ws.getDurasiMenit() != null ? ws.getDurasiMenit() * 60 : 0);
        dto.put("durationSecs", durSecs);
        dto.put("durationMins", ws.getDurasiMenit() != null ? ws.getDurasiMenit() : 0);
        dto.put("totalVolumeKg", ws.getTotalVolumeKg() != null ? ws.getTotalVolumeKg().doubleValue() : 0.0);
        dto.put("notes", ws.getCatatan() == null ? "" : ws.getCatatan());

        Map<Integer, Map<String, Object>> grouped = new LinkedHashMap<>();
        for (WorkoutLog wl : logs) {
            Exercise ex = wl.getExercise();
            if (ex == null) continue;
            Map<String, Object> exDto = grouped.computeIfAbsent(ex.getId(), k -> {
                Map<String, Object> m = new LinkedHashMap<>();
                String exKey = (ex.getClientKey() != null && !ex.getClientKey().isBlank())
                        ? ex.getClientKey()
                        : String.valueOf(ex.getId());
                m.put("exerciseId", exKey);
                m.put("dbExerciseId", ex.getId());
                m.put("name", ex.getNamaGerakan());
                m.put("muscle", ex.getKategoriOtot());
                m.put("isSuperset", false);
                m.put("supersetWith", List.of());
                m.put("notes", wl.getCatatan() == null ? "" : wl.getCatatan());
                m.put("sets", new ArrayList<Map<String, Object>>());
                return m;
            });

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> sets = (List<Map<String, Object>>) exDto.get("sets");
            Map<String, Object> setDto = new LinkedHashMap<>();
            setDto.put("id", wl.getId());
            setDto.put("setNumber", wl.getSetKe());
            setDto.put("weight", wl.getBebanKg() != null ? wl.getBebanKg().stripTrailingZeros().toPlainString() : "0");
            setDto.put("reps", wl.getRepetisi() != null ? String.valueOf(wl.getRepetisi()) : "0");
            setDto.put("rpe", wl.getRpe() != null ? wl.getRpe().stripTrailingZeros().toPlainString() : "");
            setDto.put("type", wl.getTipeSet() != null ? wl.getTipeSet() : "Normal");
            setDto.put("done", Boolean.TRUE.equals(wl.getSelesai()));
            sets.add(setDto);
        }

        dto.put("exercises", new ArrayList<>(grouped.values()));
        return dto;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getPersonalRecords(String ownerEmail) {
        User user = requireUser(ownerEmail);
        List<WorkoutLog> logs = workoutLogRepository.findAllByUserIdWithSessionAndExercise(user.getId());

        Map<Integer, Map<String, Object>> bestByExercise = new LinkedHashMap<>();
        for (WorkoutLog wl : logs) {
            Exercise ex = wl.getExercise();
            WorkoutSession ws = wl.getSession();
            if (ex == null || ws == null) continue;

            double weight = wl.getBebanKg() != null ? wl.getBebanKg().doubleValue() : 0.0;
            int reps = wl.getRepetisi() != null ? wl.getRepetisi() : 0;
            double volume = weight * reps;

            Map<String, Object> current = bestByExercise.get(ex.getId());
            double currentVol = current != null ? ((Number) current.get("volume")).doubleValue() : -1.0;
            double currentWeight = current != null ? ((Number) current.get("weight")).doubleValue() : -1.0;

            if (current == null || volume > currentVol || (volume == currentVol && weight > currentWeight)) {
                int est1RM = (weight > 0 && reps > 0) ? (int) Math.round(weight * (1.0 + reps / 30.0)) : 0;
                Map<String, Object> pr = new LinkedHashMap<>();
                pr.put("exerciseId", (ex.getClientKey() != null && !ex.getClientKey().isBlank())
                        ? ex.getClientKey()
                        : String.valueOf(ex.getId()));
                pr.put("dbExerciseId", ex.getId());
                pr.put("name", ex.getNamaGerakan());
                pr.put("muscle", ex.getKategoriOtot());
                pr.put("weight", weight);
                pr.put("reps", reps);
                pr.put("volume", Math.round(volume * 100.0) / 100.0);
                pr.put("estimated1RM", est1RM);
                pr.put("date", ws.getTanggalLatihan() != null ? ws.getTanggalLatihan().toString() : "");
                pr.put("sessionId", ws.getId());
                pr.put("sessionTitle", ws.getJudulSesi());
                bestByExercise.put(ex.getId(), pr);
            }
        }

        List<Map<String, Object>> result = new ArrayList<>(bestByExercise.values());
        result.sort((a, b) -> Double.compare(
                ((Number) b.get("volume")).doubleValue(),
                ((Number) a.get("volume")).doubleValue()
        ));
        return result;
    }

    @Transactional
    public Map<String, Integer> migrateLegacyRecords() {
        int migratedExercises = 0;
        int skippedExercises = 0;
        int migratedSessions = 0;
        int skippedSessions = 0;

        List<UserDataRecord> legacyCustom = userDataRecordRepository.findAllByDataTypeOrderByIdAsc("custom-exercises");
        for (UserDataRecord rec : legacyCustom) {
            try {
                String email = rec.getOwnerEmail() == null ? "" : rec.getOwnerEmail().trim().toLowerCase(Locale.ROOT);
                User user = userRepository.findByEmail(email);
                if (user == null) {
                    skippedExercises++;
                    continue;
                }
                if (exerciseRepository.findByClientKey(rec.getRecordKey()).isPresent()) {
                    skippedExercises++;
                    continue;
                }
                JsonNode node = mapper.readTree(rec.getPayload());
                String name = node.path("name").asText("").trim();
                if (name.isEmpty()) {
                    skippedExercises++;
                    continue;
                }
                String muscle = node.path("muscle").asText("Other");
                String equipment = node.path("equipment").asText("Custom");
                resolveOrCreateExercise(user, rec.getRecordKey(), name, muscle, equipment, null, true);
                migratedExercises++;
            } catch (Exception ex) {
                log.warn("Gagal migrasi custom-exercise key={}: {}", rec.getRecordKey(), ex.getMessage());
                skippedExercises++;
            }
        }

        List<UserDataRecord> legacySessions = userDataRecordRepository.findAllByDataTypeOrderByIdAsc("sessions");
        for (UserDataRecord rec : legacySessions) {
            try {
                String email = rec.getOwnerEmail() == null ? "" : rec.getOwnerEmail().trim().toLowerCase(Locale.ROOT);
                User user = userRepository.findByEmail(email);
                if (user == null) {
                    skippedSessions++;
                    continue;
                }
                if (workoutSessionRepository.findByClientKey(rec.getRecordKey()).isPresent()) {
                    skippedSessions++;
                    continue;
                }
                @SuppressWarnings("unchecked")
                Map<String, Object> body = mapper.readValue(rec.getPayload(), Map.class);
                saveSession(email, rec.getRecordKey(), body, false);
                migratedSessions++;
            } catch (Exception ex) {
                log.warn("Gagal migrasi session key={}: {}", rec.getRecordKey(), ex.getMessage());
                skippedSessions++;
            }
        }

        log.info("Migrasi legacy FitTrack selesai -> customExercises: {} dimigrasi / {} dilewati; sessions: {} dimigrasi / {} dilewati",
                migratedExercises, skippedExercises, migratedSessions, skippedSessions);

        return Map.of(
                "migratedCustomExercises", migratedExercises,
                "skippedCustomExercises", skippedExercises,
                "migratedSessions", migratedSessions,
                "skippedSessions", skippedSessions
        );
    }

    private String resolveSessionKey(Object rawKey) {
        String key = safeString(rawKey, 80);
        if (key.isEmpty() || "null".equalsIgnoreCase(key) || "undefined".equalsIgnoreCase(key)) {
            return generateKey("sess");
        }
        return key;
    }

    private String generateKey(String prefix) {
        return prefix + "-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String safeString(Object val, int maxLen) {
        if (val == null) return "";
        String s = String.valueOf(val).trim();
        return s.length() > maxLen ? s.substring(0, maxLen) : s;
    }

    private Integer parsePositiveInt(String s) {
        if (s == null || s.isBlank() || !s.matches("\\d+")) return null;
        try {
            int val = Integer.parseInt(s);
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int parseNonNegativeInt(Object val) {
        if (val == null) return 0;
        String s = String.valueOf(val).trim();
        if (s.isEmpty()) return 0;
        try {
            return Math.max(0, (int) Math.round(Double.parseDouble(s)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private BigDecimal parseBigDecimal(Object val, BigDecimal fallback, BigDecimal max) {
        if (val == null) return fallback;
        String s = String.valueOf(val).trim();
        if (s.isEmpty()) return fallback;
        try {
            BigDecimal bd = new BigDecimal(s);
            if (bd.compareTo(BigDecimal.ZERO) < 0) return BigDecimal.ZERO;
            if (max != null && bd.compareTo(max) > 0) return max;
            return bd.setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private BigDecimal parseNullableRpe(Object val) {
        if (val == null) return null;
        String s = String.valueOf(val).trim();
        if (s.isEmpty()) return null;
        try {
            BigDecimal bd = new BigDecimal(s);
            if (bd.compareTo(BigDecimal.ZERO) < 0) bd = BigDecimal.ZERO;
            if (bd.compareTo(new BigDecimal("10.0")) > 0) bd = new BigDecimal("10.0");
            return bd.setScale(1, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDate parseLocalDate(Object val) {
        if (val == null) return LocalDate.now();
        String s = String.valueOf(val).trim();
        if (s.isEmpty()) return LocalDate.now();
        if (s.length() >= 10) s = s.substring(0, 10);
        try {
            return LocalDate.parse(s);
        } catch (Exception e) {
            return LocalDate.now();
        }
    }

    private String normalizeSetType(Object val) {
        if (val == null) return "Normal";
        String s = String.valueOf(val).trim();
        for (String valid : VALID_SET_TYPES) {
            if (valid.equalsIgnoreCase(s)) return valid;
        }
        return "Normal";
    }

    private boolean parseBoolean(Object val, boolean fallback) {
        if (val == null) return fallback;
        if (val instanceof Boolean b) return b;
        return "true".equalsIgnoreCase(String.valueOf(val).trim());
    }
}
