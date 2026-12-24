package in.fyndo.storage;

import in.fyndo.api.ApiException;
import in.fyndo.claim.ClaimStatus;
import in.fyndo.claim.OwnershipClaimRepository;
import in.fyndo.report.ItemReport;
import in.fyndo.report.ItemReportRepository;
import in.fyndo.security.UserPrincipal;
import in.fyndo.user.UserRole;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class MediaAccessService {
    private static final Set<ClaimStatus> APPROVED = Set.of(ClaimStatus.APPROVED, ClaimStatus.COMPLETED);
    private final ItemReportRepository reports;
    private final OwnershipClaimRepository claims;
    private final FileStorageService storage;

    public MediaAccessService(ItemReportRepository reports, OwnershipClaimRepository claims, FileStorageService storage) {
        this.reports = reports; this.claims = claims; this.storage = storage;
    }

    @Transactional(readOnly = true)
    public FileStorageService.StoredMedia read(String fileName, UserPrincipal principal) {
        String privatePath = "/api/v1/media/" + fileName;
        String oldPath = "/uploads/" + fileName;
        List<ItemReport> references = new ArrayList<>(reports.findAllByImageUrl(privatePath));
        references.addAll(reports.findAllByImageUrl(oldPath));
        if (references.isEmpty()) throw ApiException.notFound("Image not found.");

        if (principal == null) throw new ApiException(HttpStatus.FORBIDDEN, "This image is private.");
        UUID userId = principal.user().getId();
        boolean admin = principal.user().getRole() == UserRole.ADMIN;
        boolean canReadEveryReference = references.stream().allMatch(report -> admin
                || report.getReporter().getId().equals(userId)
                || (report instanceof in.fyndo.report.FoundItem found
                    && claims.existsByMatchFoundReportIdAndSubmittedByIdAndStatusIn(found.getId(), userId, APPROVED)));
        if (!canReadEveryReference) throw new ApiException(HttpStatus.FORBIDDEN, "This image is private.");
        return storage.read(fileName);
    }
}
