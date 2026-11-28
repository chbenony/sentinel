package dev.sentinel;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PolicyEntryTest {
    @Test
    void zeroCapacityThrows() {
        assertThrows(IllegalArgumentException.class, () ->
                new PolicyEntry("app_1", "res_1", 0, 2.5));
    }

    @Test
    void negativeCapacityThrows() {
        assertThrows(IllegalArgumentException.class, () ->
                new PolicyEntry("app_1", "res_1", -1, 2.5));
    }

    @Test
    void zeroRefillRateThrows() {
        assertThrows(IllegalArgumentException.class, () ->
                new PolicyEntry("app_1", "res_1", 1, 0));
    }

    @Test
    void negativeRefillRateThrows() {
        assertThrows(IllegalArgumentException.class, () ->
                new PolicyEntry("app_1", "res_1", 1, -2.5));
    }

    @Test
    void rejectsNANRate() {
        assertThrows(IllegalArgumentException.class, () ->
                new PolicyEntry("app_1", "res_1", 10, Double.NaN));
    }

    @Test
    void fractionalRefillRateIsAllowed() {
        assertDoesNotThrow(() -> new PolicyEntry("app_1", "res_1", 10, 0.5));
    }

    @Test
    void blankApplicationThrows() {
        assertThrows(IllegalArgumentException.class, () ->
                new PolicyEntry("", "res_1", 1, 2.0));
    }

    @Test
    void blankResourceThrows() {
        assertThrows(IllegalArgumentException.class, () ->
                new PolicyEntry("app_1", "", 1, 2.0));
    }
}
