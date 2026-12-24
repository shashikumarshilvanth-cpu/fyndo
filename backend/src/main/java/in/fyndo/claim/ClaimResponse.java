package in.fyndo.claim;

import java.time.Instant;
import java.util.UUID;

public record ClaimResponse(UUID id, UUID matchId, String lostItemTitle, String category,
                            String approximateLocation, String approximateDate, int matchScore,
                            String claimantName, String uniqueMark, String itemContents,
                            String additionalInformation, ClaimStatus status, String reviewNote,
                            Instant createdAt) { }
