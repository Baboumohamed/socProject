package tn.enicar.soc.rest_service.booking;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.enicar.soc.rest_service.catalog.InspectionPackage;
import tn.enicar.soc.rest_service.catalog.InspectionPackageRepository;
import tn.enicar.soc.rest_service.garage.Garage;
import tn.enicar.soc.rest_service.garage.GarageRepository;
import tn.enicar.soc.rest_service.garage.GarageStatus;
import tn.enicar.soc.rest_service.marketplace.CarListing;
import tn.enicar.soc.rest_service.marketplace.CarListingRepository;
import tn.enicar.soc.rest_service.marketplace.ListingStatus;
import tn.enicar.soc.rest_service.user.UserAccount;
import tn.enicar.soc.rest_service.vehicle.Vehicle;
import tn.enicar.soc.rest_service.vehicle.VehicleRepository;

@Service
public class BookingService {

	private final InspectionTicketRepository tickets;
	private final VehicleRepository vehicles;
	private final InspectionPackageRepository packages;
	private final CarListingRepository listings;
	private final GarageRepository garages;
	private final InspectionEventPublisher events;

	public BookingService(InspectionTicketRepository tickets, VehicleRepository vehicles,
			InspectionPackageRepository packages, CarListingRepository listings, GarageRepository garages,
			InspectionEventPublisher events) {
		this.tickets = tickets;
		this.vehicles = vehicles;
		this.packages = packages;
		this.listings = listings;
		this.garages = garages;
		this.events = events;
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
		InspectionTicket ticket = tickets.save(new InspectionTicket(buyer, vehicle, listing, garage,
				inspectionPackage, preferredAt, OffsetDateTime.now()));
		events.publish(ticket);
		return BookingResponse.from(ticket);
	}

	@Transactional(readOnly = true)
	public List<BookingResponse> listFor(UserAccount buyer) {
		return tickets.findAllByBuyer_IdOrderByCreatedAtDesc(buyer.getId()).stream()
				.map(BookingResponse::from)
				.toList();
	}

	@Transactional
	public BookingResponse cancel(UserAccount buyer, Long ticketId) {
		InspectionTicket ticket = tickets.findByIdAndBuyer_Id(ticketId, buyer.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection request not found"));
		try {
			ticket.cancel();
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
		}
		events.publish(ticket);
		return BookingResponse.from(ticket);
	}

	@Transactional(readOnly = true)
	public List<BookingResponse> listForGarage(UserAccount account) {
		Garage garage = findApprovedGarage(account);
		return tickets.findAllByGarage_IdOrderByPreferredAtAsc(garage.getId()).stream()
				.map(BookingResponse::from)
				.toList();
	}

	@Transactional
	public BookingResponse respondAsGarage(UserAccount account, Long ticketId, boolean accept) {
		Garage garage = garages.findByAccountIdForUpdate(account.getId())
				.filter(item -> item.getStatus() == GarageStatus.APPROVED)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Verified garage not found"));
		InspectionTicket ticket = tickets.findByIdAndGarage_Id(ticketId, garage.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection request not found"));
		if (ticket.getStatus() != TicketStatus.PENDING_ASSIGNMENT) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Inspection request is no longer pending");
		}
		if (accept) {
			if (hasScheduleConflict(garage, ticket.getPreferredAt(),
					ticket.getInspectionPackage().getEstimatedMinutes(), ticket.getId())) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"That garage already has an inspection at this time");
			}
			ticket.schedule();
		} else {
			ticket.reject();
		}
		events.publish(ticket);
		return BookingResponse.from(ticket);
	}

	private Garage findApprovedGarage(UserAccount account) {
		return garages.findByAccount_Id(account.getId())
				.filter(item -> item.getStatus() == GarageStatus.APPROVED)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Verified garage not found"));
	}

	private boolean hasScheduleConflict(Garage garage, OffsetDateTime startsAt, int durationMinutes, Long excludedId) {
		OffsetDateTime endsAt = startsAt.plusMinutes(durationMinutes);
		return tickets.findAllByGarage_IdAndStatusIn(garage.getId(), List.of(
						TicketStatus.PENDING_ASSIGNMENT, TicketStatus.ASSIGNED, TicketStatus.ACCEPTED,
						TicketStatus.SCHEDULED, TicketStatus.IN_PROGRESS))
				.stream()
				.filter(ticket -> !ticket.getId().equals(excludedId))
				.anyMatch(ticket -> startsAt.isBefore(ticket.getPreferredAt()
						.plusMinutes(ticket.getInspectionPackage().getEstimatedMinutes()))
						&& ticket.getPreferredAt().isBefore(endsAt));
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
