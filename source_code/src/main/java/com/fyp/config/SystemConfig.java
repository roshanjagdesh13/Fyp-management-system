package com.fyp.config;

import java.time.LocalDate;

public class SystemConfig {
    private final int minGroupSize;
    private final int maxGroupSize;
    private final int maxSupervisionLoad;
    private final long maxUploadBytes;
    private final int reminderDaysBeforeDeadline;
    private final LocalDate earliestAllowedDeadline;

    public SystemConfig() {
        this(2, 4, 5, 50L * 1024L * 1024L, 3, LocalDate.of(2025, 1, 1));
    }

    public SystemConfig(
            int minGroupSize,
            int maxGroupSize,
            int maxSupervisionLoad,
            long maxUploadBytes,
            int reminderDaysBeforeDeadline,
            LocalDate earliestAllowedDeadline
    ) {
        if (minGroupSize < 1 || maxGroupSize < minGroupSize) {
            throw new IllegalArgumentException("Invalid group size configuration.");
        }
        if (maxSupervisionLoad < 1) {
            throw new IllegalArgumentException("Supervision load must be at least 1.");
        }
        if (maxUploadBytes <= 0) {
            throw new IllegalArgumentException("Max upload size must be positive.");
        }
        this.minGroupSize = minGroupSize;
        this.maxGroupSize = maxGroupSize;
        this.maxSupervisionLoad = maxSupervisionLoad;
        this.maxUploadBytes = maxUploadBytes;
        this.reminderDaysBeforeDeadline = reminderDaysBeforeDeadline;
        this.earliestAllowedDeadline = earliestAllowedDeadline;
    }

    public int getMinGroupSize() { return minGroupSize; }
    public int getMaxGroupSize() { return maxGroupSize; }
    public int getMaxSupervisionLoad() { return maxSupervisionLoad; }
    public long getMaxUploadBytes() { return maxUploadBytes; }
    public int getReminderDaysBeforeDeadline() { return reminderDaysBeforeDeadline; }
    public LocalDate getEarliestAllowedDeadline() { return earliestAllowedDeadline; }
}
