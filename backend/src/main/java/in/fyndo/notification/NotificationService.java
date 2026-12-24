package in.fyndo.notification;

import in.fyndo.api.ApiException;
import in.fyndo.claim.OwnershipClaim;
import in.fyndo.matching.MatchingService;
import in.fyndo.report.ItemResponse;
import in.fyndo.report.ItemReport;
import in.fyndo.security.CurrentUser;
import in.fyndo.user.AppUser;
import in.fyndo.user.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final UserRepository users;
    private final CurrentUser currentUser;

    public NotificationService(NotificationRepository notifications, UserRepository users, CurrentUser currentUser) {
        this.notifications = notifications; this.users = users; this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public NotificationFeedResponse list(int requestedPage, int requestedSize) {
        AppUser user = currentUser.require();
        int page = Math.max(0, requestedPage);
        int size = Math.clamp(requestedSize, 1, 50);
        var result = notifications.findAllByUserIdOrderByCreatedAtDesc(user.getId(), PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return new NotificationFeedResponse(result.getContent().stream().map(NotificationResponse::from).toList(), page, size,
                result.getTotalElements(), result.getTotalPages(), notifications.countByUserIdAndReadAtIsNull(user.getId()));
    }

    @Transactional
    public NotificationResponse markRead(UUID id) {
        AppUser user = currentUser.require();
        AppNotification notification = notifications.findByIdAndUserId(id, user.getId()).orElseThrow(() -> ApiException.notFound("Notification not found."));
        notification.markRead();
        return NotificationResponse.from(notifications.save(notification));
    }

    @Transactional
    public void markAllRead() {
        AppUser user = currentUser.require();
        notifications.markAllReadByUserId(user.getId(), java.time.Instant.now());
    }

    @Transactional
    public void reportCreated(ItemReport report) {
        String kind = report instanceof in.fyndo.report.FoundItem ? "found" : "lost";
        create(report.getReporter().getId(), NotificationType.REPORT_CREATED, "Report shared",
                kind.equals("found") ? "Your found report is private and will be checked for possible matches."
                        : "Your lost report is saved and ready to match with found reports.",
                "/dashboard", null);
    }

    @Transactional
    public void matchFound(MatchingService.MatchCandidate match) {
        create(match.lostOwnerId(), NotificationType.MATCH_FOUND, "A possible match was found",
                "A private found report may match your lost item. Review the approximate area and submit an ownership claim if it looks familiar.",
                "/matches", "match:" + match.lostOwnerId() + ":" + match.match().getId());
    }

    @Transactional
    public void claimSubmitted(OwnershipClaim claim) {
        create(claim.getMatch().getFoundReport().getReporter().getId(), NotificationType.CLAIM_SUBMITTED,
                "An ownership claim needs review", "Someone submitted a claim for a possible match. Review their identifying details privately.",
                "/dashboard?tab=review", "claim-submitted:" + claim.getId());
    }

    @Transactional
    public void claimDecided(OwnershipClaim claim, boolean approved) {
        create(claim.getSubmittedBy().getId(), approved ? NotificationType.CLAIM_APPROVED : NotificationType.CLAIM_REJECTED,
                approved ? "Your claim was approved" : "Your claim was not approved",
                approved ? "The finder approved your claim. You can now view recovery details and message them privately."
                        : "The finder could not verify this claim. The found report remains private.",
                "/dashboard?tab=claims", (approved ? "claim-approved:" : "claim-rejected:") + claim.getId());
    }

    @Transactional
    public void claimCompleted(OwnershipClaim claim) {
        UUID ownerId = claim.getSubmittedBy().getId();
        UUID finderId = claim.getMatch().getFoundReport().getReporter().getId();
        create(ownerId, NotificationType.CLAIM_COMPLETED, "Item marked as returned", "This recovery was marked complete. Thanks for helping it get home.",
                "/dashboard", "claim-completed:" + claim.getId() + ":" + ownerId);
        create(finderId, NotificationType.CLAIM_COMPLETED, "Item marked as returned", "This recovery was marked complete. Thanks for helping it get home.",
                "/dashboard", "claim-completed:" + claim.getId() + ":" + finderId);
    }

    @Transactional
    public void statusChanged(ItemReport report, ItemResponse response) {
        String status = response.status().equals("recovered") ? "reunited" : response.status();
        create(report.getReporter().getId(), NotificationType.ITEM_STATUS_CHANGED, "Report status updated",
                "Your " + report.getTitle() + " report is now marked " + status + ".", "/items/" + report.getId(), null);
    }

    private void create(UUID userId, NotificationType type, String title, String message, String targetPath, String eventKey) {
        if (eventKey != null && notifications.existsByEventKey(eventKey)) return;
        notifications.save(new AppNotification(users.getReferenceById(userId), type, title, message, targetPath, eventKey));
    }
}
