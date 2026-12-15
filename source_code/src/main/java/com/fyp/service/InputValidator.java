package com.fyp.service;

import com.fyp.config.SystemConfig;
import java.time.LocalDate;
import java.util.Locale;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public class InputValidator {
    private static final DateTimeFormatter STRICT_ISO_FORMATTER = DateTimeFormatter
            .ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);

    private static final DateTimeFormatter STRICT_DMY_FORMATTER = DateTimeFormatter
            .ofPattern("d MMMM uuuu", Locale.ENGLISH)
            .withResolverStyle(ResolverStyle.STRICT);

    private final SystemConfig config;

    public InputValidator(SystemConfig config) {
        this.config = config;
    }

    public String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required and cannot be blank.");
        }
        return value.trim();
    }

    public int validateGroupSize(int groupSize) {
        if (groupSize < config.getMinGroupSize() || groupSize > config.getMaxGroupSize()) {
            throw new IllegalArgumentException(
                    "Group size must be between " + config.getMinGroupSize() + " and " + config.getMaxGroupSize() + "."
            );
        }
        return groupSize;
    }

    public Double validateOptionalMarks(String marksText) {
        if (marksText == null || marksText.trim().isEmpty()) {
            return null;
        }
        try {
            double marks = Double.parseDouble(marksText.trim());
            if (!Double.isFinite(marks) || marks < 0.0 || marks > 100.0) {
                throw new IllegalArgumentException("Evaluation marks must be between 0 and 100.");
            }
            return marks;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Evaluation marks must be a valid number (0-100).");
        }
    }

    public LocalDate parseStrictDate(String rawDate, String fieldName) {
        String cleaned = requireNonBlank(rawDate, fieldName);
        LocalDate parsed = null;

        try {
            parsed = LocalDate.parse(cleaned, STRICT_ISO_FORMATTER);
        } catch (DateTimeParseException ignored) {
        }

        if (parsed == null) {
            try {
                parsed = LocalDate.parse(cleaned, STRICT_DMY_FORMATTER);
            } catch (DateTimeParseException ex) {
                throw new IllegalArgumentException(
                        "Invalid " + fieldName + " ('" + cleaned + "'). Use YYYY-MM-DD or a real date like '15 December 2026' (impossible dates like '45 February' are rejected)."
                );
            }
        }

        if (parsed.isBefore(config.getEarliestAllowedDeadline())) {
            throw new IllegalArgumentException(
                    fieldName + " cannot be earlier than " + config.getEarliestAllowedDeadline() + "."
            );
        }
        return parsed;
    }
}
