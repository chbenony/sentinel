package dev.sentinel;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class PolicyConfigTest {

    @Test
    void convertsEntriesToPolicies() {
        PolicyEntry entryA = new PolicyEntry("app_1", "res_1", 10, 2.5);
        PolicyEntry entryB = new PolicyEntry("app_2", "res_2", 11, 3.5);

        PolicyConfig policyConfig = new PolicyConfig(List.of(entryA, entryB));
        Map<PolicyKey, Policy> actual = policyConfig.toPolicies();

        PolicyKey keyA = new PolicyKey("app_1", "res_1");
        Policy policyA = new Policy(10, 2.5);

        PolicyKey keyB = new PolicyKey("app_2", "res_2");
        Policy policyB = new Policy(11, 3.5);

        Map<PolicyKey, Policy> expected = Map.of(keyA, policyA, keyB, policyB);

        assertEquals(expected, actual);
    }

    @Test
    void duplicateKeyThrows() {
        PolicyEntry policyEntryA = new PolicyEntry("app_1", "res_1", 10, 2.5);
        PolicyEntry policyEntryB = new PolicyEntry("app_1", "res_1", 20, 2.5);

        PolicyConfig policyConfig = new PolicyConfig(List.of(policyEntryA, policyEntryB));

        assertThrows(IllegalArgumentException.class, policyConfig::toPolicies);
    }
}
