package in.fyndo.claim;

import in.fyndo.report.ItemResponse;

import java.util.UUID;

public record RecoveryDetailsResponse(UUID claimId, ItemResponse foundItem, String finderName, String finderPhone, String ownerName) { }
