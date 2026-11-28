package dev.sentinel;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record PolicyConfig(List<PolicyEntry> policies) {
    public Map<PolicyKey, Policy> toPolicies() {
        Map<PolicyKey, Policy> result = new HashMap<>();
        for (PolicyEntry entry : policies) {
            PolicyKey policyKey = new PolicyKey(entry.application(), entry.resource());
            Policy policy = new Policy(entry.capacity(), entry.refillRate());
            if (result.containsKey(policyKey)) {
                throw new IllegalArgumentException("Duplicate policy for key " + policyKey);
            }
            result.put(policyKey, policy);
        }
        return result;
    }
}
