package com.school.schoolMngCore.enums;

/**
 * Represents the possible attendance statuses for a student on a given day.
 * Used in the Attendance entity to track presence, absence, leave, etc.
 */
public enum AttendanceStatus {

    /**
     * Student was present in class.
     */
    PRESENT("Present"),

    /**
     * Student was absent without any valid reason or prior notice.
     */
    ABSENT("Absent"),

    /**
     * Student was on approved leave (sick leave, casual leave, etc.).
     */
    LEAVE("Leave"),

    /**
     * Student was late but still attended class (optional status).
     */
    LATE("Late"),

    /**
     * Student was present for only part of the day (half-day attendance).
     */
    HALF_DAY("Half Day"),

    /**
     * Attendance not yet marked or status pending (useful for bulk/marking workflows).
     */
    PENDING("Pending");

    private final String displayName;

    AttendanceStatus(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Returns the human-readable display name of the status.
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Convenience method to check if the status counts as "present" for percentage calculations.
     * You can adjust the logic based on your school's policy.
     */
    public boolean isPresent() {
        return this == PRESENT || this == LATE || this == HALF_DAY;
    }

    /**
     * Convenience method to check if the status counts as "absent" for reporting.
     */
    public boolean isAbsent() {
        return this == ABSENT;
    }

    /**
     * Convenience method to check if the status is a type of leave.
     */
    public boolean isLeave() {
        return this == LEAVE;
    }

    /**
     * Parse a string value to AttendanceStatus (case-insensitive).
     * Useful when receiving status from frontend or API.
     */
    public static AttendanceStatus fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        String normalized = value.trim().toUpperCase();

        for (AttendanceStatus status : values()) {
            if (status.name().equals(normalized) ||
                status.displayName.equalsIgnoreCase(value.trim())) {
                return status;
            }
        }

        throw new IllegalArgumentException("Unknown attendance status: " + value);
    }
}