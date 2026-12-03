package tn.enicar.soc.rest_service.report;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.enicar.soc.rest_service.audit.AuditLogService;
import tn.enicar.soc.rest_service.booking.GarageSlotLockRepository;
import tn.enicar.soc.rest_service.booking.InspectionEventPublisher;
import tn.enicar.soc.rest_service.booking.InspectionTicket;
import tn.enicar.soc.rest_service.booking.InspectionTicketRepository;
import tn.enicar.soc.rest_service.booking.TicketAssignmentRepository;
import tn.enicar.soc.rest_service.booking.TicketStatus;
import tn.enicar.soc.rest_service.garage.Garage;
import tn.enicar.soc.rest_service.garage.GarageRepository;
import tn.enicar.soc.rest_service.garage.GarageStatus;
import tn.enicar.soc.rest_service.marketplace.CarListingRepository;
import tn.enicar.soc.rest_service.marketplace.ListingStatus;
import tn.enicar.soc.rest_service.user.UserAccount;
import tn.enicar.soc.rest_service.user.UserRole;
import tn.enicar.soc.rest_service.vehicle.Vehicle;
import tn.enicar.soc.rest_service.vehicle.VehicleRepository;

@Service
public class ReportService {

	private final InspectionReportRepository reports;
	private final InspectionFindingRepository findings;
	private final ReportAmendmentRepository amendments;
	private final InspectionTicketRepository tickets;
	private final GarageRepository garages;
	private final VehicleRepository vehicles;
	private final CarListingRepository listings;
	private final GarageSlotLockRepository slotLocks;
	private final TicketAssignmentRepository assignments;
	private final InspectionEventPublisher events;
	private final AuditLogService audit;

	public ReportService(InspectionReportRepository reports, InspectionFindingRepository findings,
			ReportAmendmentRepository amendments, InspectionTicketRepository tickets,
			GarageRepository garages, VehicleRepository vehicles, CarListingRepository listings,
			GarageSlotLockRepository slotLocks, TicketAssignmentRepository assignments,
			InspectionEventPublisher events, AuditLogService audit) {
		this.reports = reports;
		this.findings = findings;
		this.amendments = amendments;
		this.tickets = tickets;
		this.garages = garages;
		this.vehicles = vehicles;
		this.listings = listings;
		this.slotLocks = slotLocks;
		this.assignments = assignments;
		this.events = events;
		this.audit = audit;
	}

	@Transactional
	public ReportResponse saveDraft(UserAccount garageAccount, Long ticketId, ReportUpsertRequest req) {
		Garage garage = garages.findByAccount_Id(garageAccount.getId())
				.filter(g -> g.getStatus() == GarageStatus.APPROVED)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Verified garage not found"));
		InspectionTicket ticket = tickets.findByIdAndGarage_Id(ticketId, garage.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
		if (ticket.getStatus() != TicketStatus.IN_PROGRESS && ticket.getStatus() != TicketStatus.COMPLETED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Inspection report can only be drafted while inspection is IN_PROGRESS or COMPLETED");
		}
		InspectionReport report = reports.findByTicket_Id(ticketId).orElse(null);
		if (report != null && report.getStatus() == ReportStatus.SUBMITTED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Submitted inspection reports are immutable; create an amendment instead");
		}
		if (report == null) {
			report = reports.save(new InspectionReport(ticket, garage, ticket.resolvedVehicle(),
					clean(req.inspectorName()), req.overallVerdict(), clean(req.summary()),
					clean(req.defectsSummary()), clean(req.safetyConcerns()),
					req.estimatedRepairCost(), clean(req.recommendations())));
		} else {
			report.updateDraft(clean(req.inspectorName()), req.overallVerdict(), clean(req.summary()),
					clean(req.defectsSummary()), clean(req.safetyConcerns()),
					req.estimatedRepairCost(), clean(req.recommendations()));
			findings.deleteAllByReport_Id(report.getId());
			findings.flush();
		}
		for (FindingInput f : req.findings()) {
			InspectionCategory cat = InspectionCategory.fromCode(f.categoryCode());
			findings.save(new InspectionFinding(report, cat, f.conditionRating(),
					clean(f.description()), clean(f.observations()), clean(f.recommendations()), clean(f.photoDocId())));
		}
		audit.record(garageAccount, "REPORT_DRAFT_SAVED", "InspectionReport", report.getId(), "ticket=" + ticketId);
		return toResponse(report);
	}

	@Transactional
	public ReportResponse submit(UserAccount garageAccount, Long ticketId) {
		Garage garage = garages.findByAccount_Id(garageAccount.getId())
				.filter(g -> g.getStatus() == GarageStatus.APPROVED)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Verified garage not found"));
		InspectionTicket ticket = tickets.findByIdAndGarage_Id(ticketId, garage.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
		InspectionReport report = reports.findByTicket_Id(ticketId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Draft report not found"));
		if (report.getStatus() == ReportStatus.SUBMITTED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Report is already submitted");
		}
		List<InspectionFinding> existingFindings = findings.findAllByReport_IdOrderByIdAsc(report.getId());
		if (existingFindings.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one category finding is required before submission");
		}
		report.submit();
		if (ticket.getStatus() == TicketStatus.IN_PROGRESS) {
			ticket.completeInspection();
			slotLocks.deleteAllByTicketId(ticket.getId());
			assignments.findByTicket_IdAndActiveTrue(ticket.getId())
					.ifPresent(a -> a.markResponded("COMPLETED", null, false));
			events.publish(ticket);
		}
		audit.record(garageAccount, "REPORT_SUBMITTED", "InspectionReport", report.getId(),
				"ticket=" + ticketId + ",verdict=" + report.getOverallVerdict());
		return toResponse(report);
	}

	@Transactional(readOnly = true)
	public ReportResponse getByTicket(UserAccount caller, Long ticketId) {
		InspectionTicket ticket = tickets.findById(ticketId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
		boolean isGarage = ticket.getGarage().getAccount().getId().equals(caller.getId());
		boolean isAdmin = caller.getRole() == UserRole.ADMIN;
		boolean isBuyer = ticket.getBuyer().getId().equals(caller.getId());
		boolean isSeller = ticket.getListing() != null && ticket.getListing().getSeller().getId().equals(caller.getId());
		if (!isGarage && !isAdmin && !isBuyer && !isSeller) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found");
		}
		InspectionReport report = reports.findByTicket_Id(ticketId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection report not found"));
		if (report.getStatus() == ReportStatus.DRAFT && !isGarage && !isAdmin) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection report not submitted yet");
		}
		return toResponse(report);
	}

	@Transactional
	public ReportAmendmentDto amend(UserAccount actor, Long ticketId, AmendmentRequest req) {
		InspectionReport report = reports.findByTicket_Id(ticketId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection report not found"));
		boolean isGarage = report.getGarage().getAccount().getId().equals(actor.getId());
		boolean isAdmin = actor.getRole() == UserRole.ADMIN;
		if (!isGarage && !isAdmin) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the inspecting garage or admin can amend a report");
		}
		if (report.getStatus() != ReportStatus.SUBMITTED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only submitted reports can be amended");
		}
		String previous = report.getOverallVerdict().name();
		String next = req.newVerdict() != null ? req.newVerdict().name() : previous;
		report.applyAmendmentVerdict(req.newVerdict());
		ReportAmendment saved = amendments.save(new ReportAmendment(
				report, actor, req.reason().trim(), previous, next, req.changesSummary().trim()));
		audit.record(actor, "REPORT_AMENDED", "InspectionReport", report.getId(), req.reason().trim());
		return ReportAmendmentDto.from(saved);
	}

	@Transactional(readOnly = true)
	public byte[] generatePdf(UserAccount caller, Long ticketId) {
		InspectionTicket ticket = tickets.findById(ticketId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
		boolean isGarage = ticket.getGarage().getAccount().getId().equals(caller.getId());
		boolean isAdmin = caller.getRole() == UserRole.ADMIN;
		boolean isBuyer = ticket.getBuyer().getId().equals(caller.getId());
		boolean isSeller = ticket.getListing() != null && ticket.getListing().getSeller().getId().equals(caller.getId());
		if (!isGarage && !isAdmin && !isBuyer && !isSeller) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found");
		}
		InspectionReport report = reports.findByTicket_Id(ticketId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection report not found"));
		if (report.getStatus() == ReportStatus.DRAFT && !isGarage && !isAdmin) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection report not submitted yet");
		}
		List<InspectionFinding> reportFindings = findings.findAllByReport_IdOrderByIdAsc(report.getId());
		List<ReportAmendment> reportAmendments = amendments.findAllByReport_IdOrderByCreatedAtAsc(report.getId());
		return ReportPdfGenerator.generate(report, reportFindings, reportAmendments);
	}

	@Transactional(readOnly = true)
	public List<ReportResponse> listForVehicle(UserAccount caller, Long vehicleId) {
		Vehicle vehicle = vehicles.findById(vehicleId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
		boolean isOwner = vehicle.getOwner().getId().equals(caller.getId());
		boolean isAdmin = caller.getRole() == UserRole.ADMIN;
		boolean hasAvailableListing = listings.findAllByStatusOrderByCreatedAtDesc(ListingStatus.AVAILABLE)
				.stream().anyMatch(l -> l.getVehicle().getId().equals(vehicleId));
		if (!isOwner && !isAdmin && !hasAvailableListing) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found");
		}
		return reports.findAllByVehicle_IdAndStatusOrderBySubmittedAtDesc(vehicleId, ReportStatus.SUBMITTED)
				.stream().map(this::toResponse).toList();
	}

	private ReportResponse toResponse(InspectionReport report) {
		List<FindingDto> findingDtos = findings.findAllByReport_IdOrderByIdAsc(report.getId()).stream()
				.map(FindingDto::from).toList();
		List<ReportAmendmentDto> amendmentDtos = amendments.findAllByReport_IdOrderByCreatedAtAsc(report.getId())
				.stream().map(ReportAmendmentDto::from).toList();
		return new ReportResponse(
				report.getId(),
				report.getTicket().getId(),
				report.getGarage().getId(),
				report.getGarage().getName(),
				report.getVehicle().getId(),
				report.getInspectorName(),
				report.getOverallVerdict(),
				report.getSummary(),
				report.getDefectsSummary(),
				report.getSafetyConcerns(),
				report.getEstimatedRepairCost(),
				report.getRecommendations(),
				report.getPdfDocumentId(),
				report.getStatus(),
				report.getSubmittedAt(),
				report.getCreatedAt(),
				findingDtos,
				amendmentDtos);
	}

	private static String clean(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

	public record FindingInput(
			String categoryCode,
			ConditionRating conditionRating,
			String description,
			String observations,
			String recommendations,
			String photoDocId) {
	}

	public record ReportUpsertRequest(
			String inspectorName,
			OverallVerdict overallVerdict,
			String summary,
			String defectsSummary,
			String safetyConcerns,
			BigDecimal estimatedRepairCost,
			String recommendations,
			List<FindingInput> findings) {
	}

	public record AmendmentRequest(String reason, OverallVerdict newVerdict, String changesSummary) {
	}

	public record FindingDto(Long id, String categoryCode, String categoryLabel, ConditionRating conditionRating,
			String description, String observations, String recommendations, String photoDocId) {
		static FindingDto from(InspectionFinding f) {
			return new FindingDto(f.getId(), f.getCategoryCode(), f.getCategoryLabel(), f.getConditionRating(),
					f.getDescription(), f.getObservations(), f.getRecommendations(), f.getPhotoDocId());
		}
	}

	public record ReportAmendmentDto(Long id, String amendedByEmail, String reason,
			String previousVerdict, String newVerdict, String changesSummary, OffsetDateTime createdAt) {
		static ReportAmendmentDto from(ReportAmendment a) {
			return new ReportAmendmentDto(a.getId(), a.getAmendedBy().getEmail(), a.getReason(),
					a.getPreviousVerdict(), a.getNewVerdict(), a.getChangesSummary(), a.getCreatedAt());
		}
	}

	public record ReportResponse(
			Long id, Long ticketId, Long garageId, String garageName, Long vehicleId,
			String inspectorName, OverallVerdict overallVerdict, String summary,
			String defectsSummary, String safetyConcerns, BigDecimal estimatedRepairCost,
			String recommendations, String pdfDocumentId, ReportStatus status,
			OffsetDateTime submittedAt, OffsetDateTime createdAt,
			List<FindingDto> findings, List<ReportAmendmentDto> amendments) {
	}
}

