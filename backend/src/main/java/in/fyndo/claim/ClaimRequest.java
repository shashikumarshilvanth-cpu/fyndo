package in.fyndo.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClaimRequest(
        @NotBlank @Size(min = 8, max = 1000) String uniqueMark,
        @Size(max = 1000) String itemContents,
        @Size(max = 1500) String additionalInformation
) { }
