package tn.enicar.soc.rest_service.booking;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.enicar.soc.rest_service.audit.AuditLogService;
import tn.enicar.soc.rest_service.catalog.InspectionPackage;
import tn.enicar.soc.rest_service.catalog.InspectionPackageRepository;
import tn.enicar.soc.rest_service.garage.Garage;
import tn.enicar.soc.rest_service.garage.GarageRepository;
import tn.enicar.soc.rest_service.garage.GarageService;
import tn.enicar.soc.rest_service.garage.GarageStatus;
import tn.enicar.soc.rest_service.marketplace.CarListing;
import tn.enicar.soc.rest_service.marketplace.CarListingRepository;
import tn.enicar.soc.rest_service.marketplace.ListingStatus;
import tn.enicar.soc.rest_service.user.UserAccount;
import tn.enicar.soc.rest_service.user.UserRole;
import tn.enicar.soc.rest_service.vehicle.Vehicle;
import tn.enicar.soc.rest_service.vehicle.VehicleRepository;

@Service
public class BookingService {

	private final InspectionTicketRepository tickets;
	private final VehicleRepository vehicles;
	private final InspectionPackageRepository packages;
	private final CarListingRepository listings;
	private final GarageRepository garages;
	private final GarageSlotLockRepository slotLocks;
	private final TicketAssignmentRepository assignments;
	private final InspectionEventPublisher events;
	private final AuditLogService audit;
	private final boolean sellerConfirmationRequired;

	public BookingService(InspectionTicketRepository tickets, VehicleRepository vehicles,
			InspectionPackageRepository packages, CarListingRepository listings, GarageRepository garages,
			GarageSlotLockRepository slotLocks, TicketAssignmentRepository assignments,
			InspectionEventPublisher events, AuditLogService audit,
			@Value("${autoinspect.booking.seller-confirmation-required:false}") boolean sellerConfirmationRequired) {
		this.tickets = tickets;
		this.vehicles = vehicles;
		this.packages = packages;
		this.listings = listings;
		this.garages = garages;
		this.slotLocks = slotLocks;
		this.assignments = assignments;
		this.events = events;
		this.audit = audit;
		this.sellerConfirmationRequired = sellerConfirmationRequired;
	}

	@Transactional
	public BookingResponse create(UserAccount buyer, Long vehicleId, Long listingId, Long packageId,
			Long garageId, OffsetDateTime preferredAt) {
		if (!preferredAt.isAfter(OffsetDateTime.now())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Preferred inspection time must be in the future");
		}
		if ((vehicleId == null) == (listingId == null)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose exactly one vehicle or listing");
		}
		Vehicle vehicle = vehicleId == null ? null : vehicles.findById(vehicleId)
				.filter(item -> item.getOwner().getId().equals(buyer.getId()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
		CarListing listing = listingId == null ? null : listings.findById(listingId)
				.filter(item -> item.getStatus() == ListingStatus.AVAILABLE)
				.filter(item -> !item.getSeller().getId().equals(buyer.getId()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Available listing not found"));
		Vehicle requestedVehicle = listing == null ? vehicle : listing.getVehicle();
		Garage garage = garages.findByIdForUpdate(garageId)
				.filter(item -> item.getStatus() == GarageStatus.APPROVED)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Verified garage not found"));
		if (requestedVehicle.getLatitude() == null || requestedVehicle.getLongitude() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vehicle location coordinates are required for an inspection");
		}
		if (distanceKm(requestedVehicle.getLatitude(), requestedVehicle.getLongitude(),
				garage.getLatitude(), garage.getLongitude()) > 200) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a verified garage within 200 km of the vehicle");
		}
		InspectionPackage inspectionPackage = packages.findById(packageId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection package not found"));
		if (hasScheduleConflict(garage, preferredAt, inspectionPackage.getEstimatedMinutes(), null)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "That garage already has an inspection at this time");
		}
		TicketStatus initialStatus = (listing != null && sellerConfirmationRequired)
				? TicketStatus.PENDING_SELLER_CONFIRMATION
				: TicketStatus.PENDING_ASSIGNMENT;
		InspectionTicket ticket = tickets.save(new InspectionTicket(buyer, vehicle, listing, garage,
				inspectionPackage, preferredAt, OffsetDateTime.now(), initialStatus));
		acquireSlotLocks(garage.getId(), ticket.getId(), preferredAt, inspectionPackage.getEstimatedMinutes());
		events.publish(ticket);
		audit.record(buyer, "BOOKING_CREATED", "InspectionTicket", ticket.getId(),
				"garage=" + garage.getId() + ",status=" + ticket.getStatus());
		return BookingResponse.from(ticket);
	}

	@Transactional(readOnly = true)
	public List<BookingResponse> listFor(UserAccount buyer) {
		return tickets.findAllByBuyer_IdOrderByCreatedAtDesc(buyer.getId()).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public BookingResponse getById(UserAccount caller, Long ticketId) {
		InspectionTicket ticket = tickets.findById(ticketId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection request not found"));
		boolean isBuyer = ticket.getBuyer().getId().equals(caller.getId());
		boolean isSeller = ticket.getListing() != null && ticket.getListing().getSeller().getId().equals(caller.getId());
		boolean isGarage = ticket.getGarage().getAccount().getId().equals(caller.getId());
		boolean isAdmin = caller.getRole() == UserRole.ADMIN;
		if (!isBuyer && !isSeller && !isGarage && !isAdmin) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection request not found");
		}
		return toResponse(ticket);
	}

	@Transactional
	public BookingResponse cancel(UserAccount buyer, Long ticketId, String reason, String ifMatch) {
		InspectionTicket ticket = tickets.findByIdAndBuyer_Id(ticketId, buyer.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection request not found"));
		checkIfMatch(ticket, ifMatch);
		try {
			ticket.cancel(clean(reason));
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
		}
		slotLocks.deleteAllByTicketId(ticket.getId());
		assignments.findByTicket_IdAndActiveTrue(ticket.getId())
				.ifPresent(a -> a.markResponded("CANCELLED", clean(reason), false));
		events.publish(ticket);
		audit.record(buyer, "BOOKING_CANCELLED", "InspectionTicket", ticket.getId(), clean(reason));
		return toResponse(ticket);
	}

	@Transactional
	public BookingResponse reschedule(UserAccount caller, Long ticketId, OffsetDateTime newPreferredAt, String ifMatch) {
		if (!newPreferredAt.isAfter(OffsetDateTime.now())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Preferred inspection time must be in the future");
		}
		InspectionTicket ticket = tickets.findById(ticketId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection request not found"));
		boolean isBuyer = ticket.getBuyer().getId().equals(caller.getId());
		boolean isGarage = ticket.getGarage().getAccount().getId().equals(caller.getId());
		if (!isBuyer && !isGarage) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection request not found");
		}
		checkIfMatch(ticket, ifMatch);
		Garage garage = garages.findByIdForUpdate(ticket.getGarage().getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Garage not found"));
		slotLocks.deleteAllByTicketId(ticket.getId());
		if (hasScheduleConflict(garage, newPreferredAt, ticket.getInspectionPackage().getEstimatedMinutes(), ticket.getId())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "That garage already has an inspection at this time");
		}
		ticket.reschedule(newPreferredAt);
		acquireSlotLocks(garage.getId(), ticket.getId(), newPreferredAt, ticket.getInspectionPackage().getEstimatedMinutes());
		events.publish(ticket);
		audit.record(caller, "BOOKING_RESCHEDULED", "InspectionTicket", ticket.getId(), newPreferredAt.toString());
		return toResponse(ticket);
	}

	@Transactional(readOnly = true)
	public List<BookingResponse> listForSeller(UserAccount seller) {
		return tickets.findAllByListing_Vehicle_Owner_IdOrderByCreatedAtDesc(seller.getId()).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional
	public BookingResponse respondAsSeller(UserAccount seller, Long ticketId, boolean confirm, String reason, String ifMatch) {
		InspectionTicket ticket = tickets.findByIdAndListing_Vehicle_Owner_Id(ticketId, seller.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection request not found"));
		checkIfMatch(ticket, ifMatch);
		if (ticket.getStatus() != TicketStatus.PENDING_SELLER_CONFIRMATION) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Ticket is not awaiting seller confirmation");
		}
		if (confirm) {
			ticket.confirmBySeller();
		} else {
			ticket.rejectBySeller(clean(reason));
			slotLocks.deleteAllByTicketId(ticket.getId());
		}
		events.publish(ticket);
		audit.record(seller, confirm ? "BOOKING_SELLER_CONFIRMED" : "BOOKING_SELLER_REJECTED",
				"InspectionTicket", ticket.getId(), clean(reason));
		return toResponse(ticket);
	}

	@Transactional(readOnly = true)
	public List<BookingResponse> listForGarage(UserAccount account) {
		Garage garage = findApprovedGarage(account);
		return tickets.findAllByGarage_IdOrderByPreferredAtAsc(garage.getId()).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional
	public BookingResponse assignAsGarage(UserAccount account, Long ticketId, String mechanicName, String notes, String ifMatch) {
		Garage garage = garages.findByAccountIdForUpdate(account.getId())
				.filter(item -> item.getStatus() == GarageStatus.APPROVED)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Verified garage not found"));
		InspectionTicket ticket = tickets.findByIdAndGarage_Id(ticketId, garage.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection request not found"));
		checkIfMatch(ticket, ifMatch);
		if (ticket.getStatus() != TicketStatus.PENDING_ASSIGNMENT) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending assignment requests can be assigned");
		}
		assignments.findByTicket_IdAndActiveTrue(ticket.getId())
				.ifPresent(existing -> existing.markResponded("REASSIGNED", null, false));
		ticket.assign();
		assignments.save(new TicketAssignment(ticket, garage, clean(mechanicName), clean(notes)));
		events.publish(ticket);
		audit.record(account, "BOOKING_ASSIGNED", "InspectionTicket", ticket.getId(), clean(mechanicName));
		return toResponse(ticket);
	}

	@Transactional
	public BookingResponse respondAsGarage(UserAccount account, Long ticketId, boolean accept, String reason, String ifMatch) {
		Garage garage = garages.findByAccountIdForUpdate(account.getId())
				.filter(item -> item.getStatus() == GarageStatus.APPROVED)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Verified garage not found"));
		InspectionTicket ticket = tickets.findByIdAndGarage_Id(ticketId, garage.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection request not found"));
		checkIfMatch(ticket, ifMatch);
		if (ticket.getStatus() != TicketStatus.PENDING_ASSIGNMENT
				&& ticket.getStatus() != TicketStatus.ASSIGNED
				&& ticket.getStatus() != TicketStatus.ACCEPTED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Inspection request is no longer pending");
		}
		if (accept) {
			if (hasScheduleConflict(garage, ticket.getPreferredAt(),
					ticket.getInspectionPackage().getEstimatedMinutes(), ticket.getId())) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"That garage already has an inspection at this time");
			}
			ticket.schedule();
			assignments.findByTicket_IdAndActiveTrue(ticket.getId())
					.ifPresent(a -> a.markResponded("SCHEDULED", clean(reason), true));
		} else {
			ticket.reject(clean(reason));
			slotLocks.deleteAllByTicketId(ticket.getId());
			assignments.findByTicket_IdAndActiveTrue(ticket.getId())
					.ifPresent(a -> a.markResponded("REJECTED", clean(reason), false));
		}
		events.publish(ticket);
		audit.record(account, accept ? "BOOKING_SCHEDULED" : "BOOKING_REJECTED",
				"InspectionTicket", ticket.getId(), clean(reason));
		return toResponse(ticket);
	}

	@Transactional
	public BookingResponse startInspection(UserAccount account, Long ticketId, String ifMatch) {
		Garage garage = findApprovedGarage(account);
		InspectionTicket ticket = tickets.findByIdAndGarage_Id(ticketId, garage.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection request not found"));
		checkIfMatch(ticket, ifMatch);
		try {
			ticket.startInspection();
		} catch (IllegalStateException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage(), ex);
		}
		events.publish(ticket);
		audit.record(account, "BOOKING_STARTED", "InspectionTicket", ticket.getId(), null);
		return toResponse(ticket);
	}

	@Transactional
	public BookingResponse completeInspection(UserAccount account, Long ticketId, String ifMatch) {
		Garage garage = findApprovedGarage(account);
		InspectionTicket ticket = tickets.findByIdAndGarage_Id(ticketId, garage.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection request not found"));
		checkIfMatch(ticket, ifMatch);
		try {
			ticket.completeInspection();
		} catch (IllegalStateException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage(), ex);
		}
		slotLocks.deleteAllByTicketId(ticket.getId());
		assignments.findByTicket_IdAndActiveTrue(ticket.getId())
				.ifPresent(a -> a.markResponded("COMPLETED", null, false));
		events.publish(ticket);
		audit.record(account, "BOOKING_COMPLETED", "InspectionTicket", ticket.getId(), null);
		return toResponse(ticket);
	}

	private void acquireSlotLocks(Long garageId, Long ticketId, OffsetDateTime start, int durationMinutes) {
		OffsetDateTime end = start.plusMinutes(durationMinutes);
		OffsetDateTime cursor = GarageService.truncateTo30Min(start);
		try {
			while (cursor.isBefore(end)) {
				slotLocks.saveAndFlush(new GarageSlotLock(garageId, cursor, ticketId));
				cursor = cursor.plusMinutes(30);
			}
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "That garage time slot is already locked", ex);
		}
	}

	private static void checkIfMatch(InspectionTicket ticket, String ifMatch) {
		if (ifMatch == null || ifMatch.isBlank()) {
			return;
		}
		String normalized = ifMatch.trim().replace("\"", "");
		if (normalized.startsWith("W/")) {
			normalized = normalized.substring(2);
		}
		String expected = "v" + ticket.getVersion();
		String expectedRaw = String.valueOf(ticket.getVersion());
		if (!normalized.equals(expected) && !normalized.equals(expectedRaw)) {
			throw new ResponseStatusException(HttpStatus.PRECONDITION_FAILED,
					"ETag mismatch: expected \"" + expected + "\"");
		}
	}

	private BookingResponse toResponse(InspectionTicket ticket) {
		String mechanic = assignments.findByTicket_IdAndActiveTrue(ticket.getId())
				.map(TicketAssignment::getMechanicName)
				.orElse(null);
		return BookingResponse.from(ticket, mechanic);
	}

	private Garage findApprovedGarage(UserAccount account) {
		return garages.findByAccount_Id(account.getId())
				.filter(item -> item.getStatus() == GarageStatus.APPROVED)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Verified garage not found"));
	}

	private boolean hasScheduleConflict(Garage garage, OffsetDateTime startsAt, int durationMinutes, Long excludedId) {
		OffsetDateTime endsAt = startsAt.plusMinutes(durationMinutes);
		return tickets.findAllByGarage_IdAndStatusIn(garage.getId(), List.of(
						TicketStatus.CREATED, TicketStatus.PENDING_SELLER_CONFIRMATION,
						TicketStatus.PENDING_ASSIGNMENT, TicketStatus.ASSIGNED, TicketStatus.ACCEPTED,
						TicketStatus.SCHEDULED, TicketStatus.IN_PROGRESS))
				.stream()
				.filter(ticket -> !ticket.getId().equals(excludedId))
				.anyMatch(ticket -> startsAt.isBefore(ticket.getPreferredAt()
						.plusMinutes(ticket.getInspectionPackage().getEstimatedMinutes()))
						&& ticket.getPreferredAt().isBefore(endsAt));
	}

	private static String clean(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

	private static double distanceKm(double latitude1, double longitude1, double latitude2, double longitude2) {
		double latDelta = Math.toRadians(latitude2 - latitude1);
		double lonDelta = Math.toRadians(longitude2 - longitude1);
		double a = Math.sin(latDelta / 2) * Math.sin(latDelta / 2)
				+ Math.cos(Math.toRadians(latitude1)) * Math.cos(Math.toRadians(latitude2))
				* Math.sin(lonDelta / 2) * Math.sin(lonDelta / 2);
		return 6371.0088 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
	}
}
