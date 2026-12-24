package in.fyndo.claim;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClaimDecisionRequest(@NotNull Decision decision, @Size(max = 500) String note) {
    public enum Decision { APPROVE, REJECT }
}
