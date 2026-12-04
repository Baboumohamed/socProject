package tn.enicar.soc.rest_service.review;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import tn.enicar.soc.rest_service.audit.AuditLogService;
import tn.enicar.soc.rest_service.booking.InspectionTicket;
import tn.enicar.soc.rest_service.booking.InspectionTicketRepository;
import tn.enicar.soc.rest_service.booking.TicketStatus;
import tn.enicar.soc.rest_service.user.UserAccount;

@RestController
@RequestMapping("/api")
public class ReviewController {

	private final ReviewRepository reviews;
	private final InspectionTicketRepository tickets;
	private final AuditLogService audit;

	public ReviewController(ReviewRepository reviews, InspectionTicketRepository tickets, AuditLogService audit) {
		this.reviews = reviews;
		this.tickets = tickets;
		this.audit = audit;
	}

	@PostMapping("/bookings/{ticketId}/review")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	@Transactional
	public ReviewResponse create(@AuthenticationPrincipal UserAccount buyer, @PathVariable Long ticketId,
			@Valid @RequestBody ReviewRequest request) {
		InspectionTicket ticket = tickets.findByIdAndBuyer_Id(ticketId, buyer.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
		if (ticket.getStatus() != TicketStatus.COMPLETED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only completed inspections can be reviewed");
		}
		if (reviews.existsByTicket_Id(ticketId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This inspection has already been reviewed");
		}
		String cleanComment = request.comment() == null || request.comment().isBlank() ? null : request.comment().trim();
		Review saved = reviews.save(new Review(ticket, buyer, ticket.getGarage(), request.rating(), cleanComment));
		audit.record(buyer, "REVIEW_CREATED", "Review", saved.getId(),
				"ticket=" + ticketId + ",rating=" + saved.getRating());
		return ReviewResponse.from(saved);
	}

	@GetMapping("/garages/{garageId}/reviews")
	@Transactional(readOnly = true)
	public GarageReviewsResponse listForGarage(@PathVariable Long garageId) {
		List<ReviewResponse> list = reviews.findAllByGarage_IdOrderByCreatedAtDesc(garageId).stream()
				.map(ReviewResponse::from)
				.toList();
		double avg = list.isEmpty() ? 0.0 : list.stream().mapToInt(ReviewResponse::rating).average().orElse(0.0);
		return new GarageReviewsResponse(garageId, list.size(), Math.round(avg * 100.0) / 100.0, list);
	}

	public record ReviewRequest(@Min(1) @Max(5) int rating, @Size(max = 1000) String comment) {
	}

	public record ReviewResponse(Long id, Long ticketId, Long garageId, String buyerName,
			int rating, String comment, OffsetDateTime createdAt) {
		public static ReviewResponse from(Review r) {
			String name = r.getBuyer().getFullName();
			if (name == null || name.isBlank()) {
				String email = r.getBuyer().getEmail();
				int at = email.indexOf('@');
				name = at > 0 ? email.substring(0, at) : "Buyer";
			}
			return new ReviewResponse(r.getId(), r.getTicket().getId(), r.getGarage().getId(),
					name, r.getRating(), r.getComment(), r.getCreatedAt());
		}
	}

	public record GarageReviewsResponse(Long garageId, int totalReviews, double averageRating,
			List<ReviewResponse> reviews) {
	}
}

