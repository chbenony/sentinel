package dev.sentinel;

public record PolicyEntry(String application, String resource, int capacity, double refillRate) {
    public PolicyEntry {
        if (application == null || application.isBlank()) {
            throw new IllegalArgumentException("application is required");
        }

        if (resource == null || resource.isBlank()) {
            throw new IllegalArgumentException("resource is required");
        }

        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1, got " + capacity);
        }

        if (refillRate <= 0 || !Double.isFinite(refillRate)) {
            throw new IllegalArgumentException("refillRate must be positive and finite, got " + refillRate);
        }
    }
}
