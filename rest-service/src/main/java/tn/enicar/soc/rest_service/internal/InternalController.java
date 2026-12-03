package tn.enicar.soc.rest_service.internal;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import tn.enicar.soc.rest_service.audit.AuditLogService;
import tn.enicar.soc.rest_service.booking.BookingResponse;
import tn.enicar.soc.rest_service.booking.InspectionTicket;
import tn.enicar.soc.rest_service.booking.InspectionTicketRepository;
import tn.enicar.soc.rest_service.garage.Garage;
import tn.enicar.soc.rest_service.garage.GarageRepository;
import tn.enicar.soc.rest_service.garage.GarageResponse;
import tn.enicar.soc.rest_service.garage.GarageStatus;
import tn.enicar.soc.rest_service.marketplace.CarListingRepository;
import tn.enicar.soc.rest_service.marketplace.ListingResponse;
import tn.enicar.soc.rest_service.marketplace.ListingStatus;
import tn.enicar.soc.rest_service.report.InspectionFindingRepository;
import tn.enicar.soc.rest_service.report.InspectionReport;
import tn.enicar.soc.rest_service.report.InspectionReportRepository;
import tn.enicar.soc.rest_service.report.OverallVerdict;
import tn.enicar.soc.rest_service.report.ReportStatus;
import tn.enicar.soc.rest_service.review.ReviewRepository;
import tn.enicar.soc.rest_service.user.UserAccount;
import tn.enicar.soc.rest_service.user.UserAccountRepository;
import tn.enicar.soc.rest_service.vehicle.Vehicle;
import tn.enicar.soc.rest_service.vehicle.VehicleImageRepository;
import tn.enicar.soc.rest_service.vehicle.VehicleRepository;
import tn.enicar.soc.rest_service.garage.GarageDocumentRepository;

@RestController
@RequestMapping("/api/internal")
public class InternalController {

	private final UserAccountRepository users;
	private final VehicleRepository vehicles;
	private final VehicleImageRepository vehicleImages;
	private final CarListingRepository listings;
	private final GarageRepository garages;
	private final GarageDocumentRepository garageDocuments;
	private final InspectionTicketRepository tickets;
	private final InspectionReportRepository reports;
	private final InspectionFindingRepository findings;
	private final ReviewRepository reviews;
	private final AuditLogService audit;

	public InternalController(UserAccountRepository users, VehicleRepository vehicles,
			VehicleImageRepository vehicleImages, CarListingRepository listings,
			GarageRepository garages, GarageDocumentRepository garageDocuments,
			InspectionTicketRepository tickets, InspectionReportRepository reports,
			InspectionFindingRepository findings, ReviewRepository reviews, AuditLogService audit) {
		this.users = users;
		this.vehicles = vehicles;
		this.vehicleImages = vehicleImages;
		this.listings = listings;
		this.garages = garages;
		this.garageDocuments = garageDocuments;
		this.tickets = tickets;
		this.reports = reports;
		this.findings = findings;
		this.reviews = reviews;
		this.audit = audit;
	}

	@GetMapping("/health")
	public Map<String, String> health() {
		return Map.of("status", "UP");
	}

	@GetMapping("/documents/{documentId}/access")
	@Transactional(readOnly = true)
	public DocumentAccessResponse checkDocumentAccess(
			@PathVariable String documentId,
			@RequestParam Long userId,
			@RequestParam String role) {
		if ("ADMIN".equalsIgnoreCase(role)) {
			return new DocumentAccessResponse(true, "ADMIN");
		}
		var vehicleImg = vehicleImages.findFirstByDocumentId(documentId);
		if (vehicleImg.isPresent()) {
			Vehicle v = vehicleImg.get().getVehicle();
			if (v.getOwner().getId().equals(userId)
					|| listings.existsByVehicle_IdAndStatus(v.getId(), ListingStatus.AVAILABLE)) {
				return new DocumentAccessResponse(true, "VEHICLE_IMAGE");
			}
			return new DocumentAccessResponse(false, "VEHICLE_IMAGE");
		}
		var garageDoc = garageDocuments.findFirstByDocumentId(documentId);
		if (garageDoc.isPresent()) {
			Garage g = garageDoc.get().getGarage();
			boolean allowed = g.getAccount().getId().equals(userId);
			return new DocumentAccessResponse(allowed, "GARAGE_DOCUMENT");
		}
		var reportPdf = reports.findFirstByPdfDocumentId(documentId);
		if (reportPdf.isPresent()) {
			return new DocumentAccessResponse(canAccessTicket(reportPdf.get().getTicket(), userId), "REPORT_PDF");
		}
		var findingPhoto = findings.findFirstByPhotoDocId(documentId);
		if (findingPhoto.isPresent()) {
			return new DocumentAccessResponse(canAccessTicket(findingPhoto.get().getReport().getTicket(), userId), "FINDING_PHOTO");
		}
		// Unlinked newly uploaded document: readable by uploader (checked by document-service ownerId)
		return new DocumentAccessResponse(false, "UNLINKED");
	}

	@GetMapping("/users")
	@Transactional(readOnly = true)
	public List<InternalUserDto> batchUsers(@RequestParam List<Long> ids) {
		return users.findAllById(ids).stream()
				.map(u -> new InternalUserDto(u.getId(), u.getEmail(), u.getRole().name(), u.getFullName(), u.isEnabled()))
				.toList();
	}

	@GetMapping("/vehicles")
	@Transactional(readOnly = true)
	public List<InternalVehicleDto> batchVehicles(@RequestParam List<Long> ids) {
		return vehicles.findAllById(ids).stream()
				.map(v -> new InternalVehicleDto(v.getId(), v.getOwner().getId(), v.getMake(), v.getModel(),
						v.getManufacturingYear(), v.getMileage(), v.getFuelType(), v.getTransmission(), v.getLocation()))
				.toList();
	}

	@GetMapping("/garages")
	@Transactional(readOnly = true)
	public List<GarageResponse> batchGarages(@RequestParam List<Long> ids) {
		return garages.findAllByIdIn(ids).stream().map(GarageResponse::from).toList();
	}

	@GetMapping("/listings")
	@Transactional(readOnly = true)
	public List<ListingResponse> batchListings(@RequestParam List<Long> ids) {
		return listings.findAllByIdIn(ids).stream().map(ListingResponse::from).toList();
	}

	@GetMapping("/bookings/{id}")
	@Transactional(readOnly = true)
	public BookingResponse getBooking(@PathVariable Long id) {
		InspectionTicket ticket = tickets.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
		return BookingResponse.from(ticket);
	}

	@GetMapping("/bookings/{id}/participants")
	@Transactional(readOnly = true)
	public BookingParticipantsDto getBookingParticipants(@PathVariable Long id) {
		InspectionTicket ticket = tickets.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
		Long sellerId = ticket.getListing() != null ? ticket.getListing().getSeller().getId() : null;
		return new BookingParticipantsDto(
				ticket.getId(),
				ticket.getBuyer().getId(),
				sellerId,
				ticket.getGarage().getAccount().getId(),
				ticket.getGarage().getName());
	}

	@GetMapping("/bookings")
	@Transactional(readOnly = true)
	public List<BookingResponse> batchBookings(@RequestParam List<Long> ids) {
		return tickets.findAllByIdIn(ids).stream().map(BookingResponse::from).toList();
	}

	@GetMapping("/reports")
	@Transactional(readOnly = true)
	public List<InternalReportDto> batchReports(@RequestParam List<Long> ticketIds) {
		return reports.findAllByTicket_IdIn(ticketIds).stream()
				.map(r -> new InternalReportDto(r.getId(), r.getTicket().getId(), r.getGarage().getId(),
						r.getVehicle().getId(), r.getOverallVerdict(), r.getStatus(), r.getEstimatedRepairCost(),
						r.getSummary(), r.getSubmittedAt()))
				.toList();
	}

	@GetMapping("/reviews/summary")
	@Transactional(readOnly = true)
	public List<GarageRatingSummary> batchGarageRatings(@RequestParam List<Long> garageIds) {
		return reviews.summaryForGarages(garageIds).stream()
				.map(row -> new GarageRatingSummary(
						((Number) row[0]).longValue(),
						row[1] != null ? ((Number) row[1]).doubleValue() : 0.0,
						row[2] != null ? ((Number) row[2]).longValue() : 0L))
				.toList();
	}

	@GetMapping("/garages/pending-reconciliation")
	@Transactional(readOnly = true)
	public List<GarageResponse> pendingGarages() {
		return garages.findAllByStatus(GarageStatus.PENDING).stream().map(GarageResponse::from).toList();
	}

	@PostMapping("/garages/{id}/reconcile-status")
	@Transactional
	public GarageResponse reconcileGarage(@PathVariable Long id, @RequestBody ReconcileGarageRequest req) {
		Garage garage = garages.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Garage not found"));
		garage.setStatus(req.status(), req.reviewNotes());
		audit.record(null, "GARAGE_RECONCILED", "Garage", garage.getId(), req.reviewNotes());
		return GarageResponse.from(garage);
	}

	@PostMapping("/reports/{reportId}/pdf-doc")
	@Transactional
	public Map<String, String> attachReportPdf(@PathVariable Long reportId, @RequestBody Map<String, String> body) {
		InspectionReport report = reports.findById(reportId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found"));
		report.setPdfDocumentId(body.get("documentId"));
		return Map.of("status", "LINKED");
	}

	private static boolean canAccessTicket(InspectionTicket ticket, Long userId) {
		if (ticket.getBuyer().getId().equals(userId)) return true;
		if (ticket.getGarage().getAccount().getId().equals(userId)) return true;
		return ticket.getListing() != null && ticket.getListing().getSeller().getId().equals(userId);
	}

	public record DocumentAccessResponse(boolean allowed, String resourceType) {
	}

	public record InternalUserDto(Long id, String email, String role, String fullName, boolean enabled) {
	}

	public record InternalVehicleDto(Long id, Long ownerId, String make, String model, int year,
			int mileage, String fuelType, String transmission, String location) {
	}

	public record InternalReportDto(Long id, Long ticketId, Long garageId, Long vehicleId,
			OverallVerdict overallVerdict, ReportStatus status, BigDecimal estimatedRepairCost,
			String summary, OffsetDateTime submittedAt) {
	}

	public record GarageRatingSummary(Long garageId, double averageRating, long reviewCount) {
	}

	public record ReconcileGarageRequest(GarageStatus status, String reviewNotes) {
	}

	public record BookingParticipantsDto(Long ticketId, Long buyerUserId, Long sellerUserId,
			Long garageUserId, String garageName) {
	}
}

