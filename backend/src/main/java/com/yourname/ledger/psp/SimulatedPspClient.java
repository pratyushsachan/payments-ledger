package com.yourname.ledger.psp;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SimulatedPspClient implements PspClient {

    private final Map<String, PspResult.Status> scripted = new ConcurrentHashMap<>();
    private final Map<String, PspResult> seen = new ConcurrentHashMap<>();

    public void script(String pspRef, PspResult.Status status) {
        scripted.put(pspRef, status);
    }

    @Override
    public PspResult charge(String pspRef, long amountMinor, String currency) {
        PspResult existing = seen.get(pspRef);
        if (existing != null) return existing;

        PspResult.Status outcome = scripted.getOrDefault(pspRef, PspResult.Status.SUCCESS);
        PspResult result = switch (outcome) {
            case SUCCESS -> new PspResult(PspResult.Status.SUCCESS, pspRef);
            case TIMEOUT -> new PspResult(PspResult.Status.TIMEOUT, pspRef);
            case FAILED  -> new PspResult(PspResult.Status.FAILED, pspRef);
        };
        if (result.status() == PspResult.Status.SUCCESS || result.status() == PspResult.Status.FAILED) {
            seen.put(pspRef, result);
        }
        return result;
    }
}