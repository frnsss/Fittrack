package com.fittrack.config;

import com.fittrack.service.WorkoutRelationalService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(20)
public class WorkoutDataMigrationRunner implements CommandLineRunner {

    private final WorkoutRelationalService workoutRelationalService;

    public WorkoutDataMigrationRunner(WorkoutRelationalService workoutRelationalService) {
        this.workoutRelationalService = workoutRelationalService;
    }

    @Override
    public void run(String... args) {
        workoutRelationalService.migrateLegacyRecords();
    }
}
