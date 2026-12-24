package in.fyndo.claim;

import in.fyndo.api.ApiException;
import in.fyndo.matching.ItemMatch;
import in.fyndo.matching.ItemMatchRepository;
import in.fyndo.matching.MatchStatus;
import in.fyndo.matching.MatchingService;
import in.fyndo.notification.NotificationService;
import in.fyndo.report.FoundItem;
import in.fyndo.report.ItemReportRepository;
import in.fyndo.report.LostItem;
import in.fyndo.report.ReportMapper;
import in.fyndo.report.ReportStatus;
import in.fyndo.security.CurrentUser;
import in.fyndo.user.AppUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class ClaimService {
    private static final ZoneId BIDAR_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter APPROXIMATE_DATE = DateTimeFormatter.ofPattern("MMM d");
    private final OwnershipClaimRepository claims;
    private final ClaimMessageRepository messages;
    private final ItemMatchRepository matches;
    private final ItemReportRepository reports;
    private final CurrentUser currentUser;
    private final MatchingService matching;
    private final NotificationService notifications;
    private final ReportMapper mapper;

    public ClaimService(OwnershipClaimRepository claims, ClaimMessageRepository messages, ItemMatchRepository matches,
                        ItemReportRepository reports, CurrentUser currentUser, MatchingService matching,
                        NotificationService notifications, ReportMapper mapper) {
        this.claims = claims; this.messages = messages; this.matches = matches; this.reports = reports;
        this.currentUser = currentUser; this.matching = matching; this.notifications = notifications; this.mapper = mapper;
    }

    @Transactional
    public ClaimResponse submit(UUID matchId, ClaimRequest request) {
        AppUser owner = currentUser.require();
        ItemMatch match = matching.requireMatch(matchId);
        if (!match.getLostReport().getReporter().getId().equals(owner.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only claim a possible match for your own lost report.");
        }
        if (match.getStatus() != MatchStatus.POSSIBLE_MATCH) throw ApiException.badRequest("This possible match is no longer accepting claims.");
        if (claims.existsByMatchId(matchId)) throw ApiException.conflict("A claim has already been submitted for this possible match.");
        OwnershipClaim claim = claims.save(new OwnershipClaim(match, owner, request.uniqueMark(), request.itemContents(), request.additionalInformation()));
        match.setStatus(MatchStatus.CLAIM_SUBMITTED);
        matches.save(match);
        notifications.claimSubmitted(claim);
        return response(claim, false);
    }

    @Transactional(readOnly = true)
    public List<ClaimResponse> mine(int requestedPage, int requestedSize) {
        AppUser owner = currentUser.require();
        var page = claims.findAllBySubmittedByIdOrderByCreatedAtDesc(owner.getId(), pageRequest(requestedPage, requestedSize));
        return page.getContent().stream().map(claim -> response(claim, false)).toList();
    }

    @Transactional(readOnly = true)
    public List<ClaimResponse> incoming(int requestedPage, int requestedSize) {
        AppUser finder = currentUser.require();
        var page = claims.findAllByMatchFoundReportReporterIdOrderByCreatedAtDesc(finder.getId(), pageRequest(requestedPage, requestedSize));
        return page.getContent().stream().map(claim -> response(claim, true)).toList();
    }

    @Transactional
    public ClaimResponse decide(UUID claimId, ClaimDecisionRequest request) {
        AppUser finder = currentUser.require();
        OwnershipClaim claim = requireClaim(claimId);
        ItemMatch match = claim.getMatch();
        if (!match.getFoundReport().getReporter().getId().equals(finder.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the finder can review this claim.");
        }
        if (claim.getStatus() != ClaimStatus.SUBMITTED) throw ApiException.badRequest("This claim has already been reviewed.");
        ClaimStatus next = request.decision() == ClaimDecisionRequest.Decision.APPROVE ? ClaimStatus.APPROVED : ClaimStatus.REJECTED;
        claim.decide(next, request.note());
        match.setStatus(next == ClaimStatus.APPROVED ? MatchStatus.APPROVED : MatchStatus.REJECTED);
        matches.save(match);
        notifications.claimDecided(claim, next == ClaimStatus.APPROVED);
        return response(claim, true);
    }

    @Transactional(readOnly = true)
    public RecoveryDetailsResponse recoveryDetails(UUID claimId) {
        AppUser user = currentUser.require();
        OwnershipClaim claim = requireClaim(claimId);
        requireParticipant(claim, user);
        if (claim.getStatus() != ClaimStatus.APPROVED && claim.getStatus() != ClaimStatus.COMPLETED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Recovery details are available after the finder approves the claim.");
        }
        return new RecoveryDetailsResponse(claim.getId(), mapper.toResponse(claim.getMatch().getFoundReport()),
                claim.getMatch().getFoundReport().getReporter().getFullName(),
                claim.getMatch().getFoundReport().getReporter().getPhone(), claim.getSubmittedBy().getFullName());
    }

    @Transactional(readOnly = true)
    public List<ClaimMessageResponse> listMessages(UUID claimId) {
        OwnershipClaim claim = requireApprovedParticipant(claimId);
        return messages.findAllByClaimIdOrderByCreatedAtAsc(claim.getId()).stream().map(ClaimMessageResponse::from).toList();
    }

    @Transactional
    public ClaimMessageResponse sendMessage(UUID claimId, ClaimMessageRequest request) {
        OwnershipClaim claim = requireApprovedParticipant(claimId);
        return ClaimMessageResponse.from(messages.save(new ClaimMessage(claim, currentUser.require(), request.body())));
    }

    @Transactional
    public ClaimResponse complete(UUID claimId) {
        OwnershipClaim claim = requireApprovedParticipant(claimId);
        ItemMatch match = claim.getMatch();
        claim.decide(ClaimStatus.COMPLETED, claim.getReviewNote());
        match.setStatus(MatchStatus.COMPLETED);
        match.getLostReport().setStatus(ReportStatus.RECOVERED);
        match.getFoundReport().setStatus(ReportStatus.RECOVERED);
        reports.save(match.getLostReport());
        reports.save(match.getFoundReport());
        matches.save(match);
        notifications.statusChanged(match.getLostReport(), mapper.toResponse(match.getLostReport()));
        notifications.statusChanged(match.getFoundReport(), mapper.toResponse(match.getFoundReport()));
        notifications.claimCompleted(claim);
        return response(claim, false);
    }

    private OwnershipClaim requireClaim(UUID id) {
        return claims.findById(id).orElseThrow(() -> ApiException.notFound("Ownership claim not found."));
    }

    private OwnershipClaim requireApprovedParticipant(UUID id) {
        OwnershipClaim claim = requireClaim(id);
        requireParticipant(claim, currentUser.require());
        if (claim.getStatus() != ClaimStatus.APPROVED && claim.getStatus() != ClaimStatus.COMPLETED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This conversation is available after the claim is approved.");
        }
        return claim;
    }

    private void requireParticipant(OwnershipClaim claim, AppUser user) {
        boolean isOwner = claim.getSubmittedBy().getId().equals(user.getId());
        boolean isFinder = claim.getMatch().getFoundReport().getReporter().getId().equals(user.getId());
        if (!isOwner && !isFinder) throw new ApiException(HttpStatus.FORBIDDEN, "You do not have access to this claim.");
    }

    private ClaimResponse response(OwnershipClaim claim, boolean includeVerificationAnswers) {
        ItemMatch match = claim.getMatch();
        String date = "Around " + match.getFoundReport().getOccurredAt().atZone(BIDAR_ZONE).format(APPROXIMATE_DATE);
        return new ClaimResponse(claim.getId(), match.getId(), match.getLostReport().getTitle(),
                match.getFoundReport().getCategory().getName(), match.getFoundReport().getLocation().getCity().getName() + " area",
                date, match.getConfidenceScore(), includeVerificationAnswers ? claim.getSubmittedBy().getFullName() : null,
                includeVerificationAnswers ? claim.getUniqueMark() : null,
                includeVerificationAnswers ? claim.getItemContents() : null,
                includeVerificationAnswers ? claim.getAdditionalInformation() : null,
                claim.getStatus(), claim.getReviewNote(), claim.getCreatedAt());
    }

    private PageRequest pageRequest(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 50), Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
