package in.fyndo.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClaimMessageRequest(@NotBlank @Size(max = 2000) String body) { }
