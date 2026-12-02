package tn.enicar.soc.rest_service.booking;

import java.time.OffsetDateTime;

import tn.enicar.soc.rest_service.vehicle.Vehicle;

public record BookingResponse(Long id, Long vehicleId, String make, String model,
		Long listingId, String packageCode, String packageName, Long garageId, String garageName,
		OffsetDateTime preferredAt,
		TicketStatus status, OffsetDateTime createdAt) {
	static BookingResponse from(InspectionTicket ticket) {
		Vehicle vehicle = ticket.getListing() == null ? ticket.getVehicle() : ticket.getListing().getVehicle();
		return new BookingResponse(ticket.getId(), vehicle.getId(), vehicle.getMake(), vehicle.getModel(),
				ticket.getListing() == null ? null : ticket.getListing().getId(),
				ticket.getInspectionPackage().getCode(), ticket.getInspectionPackage().getName(),
				ticket.getGarage().getId(), ticket.getGarage().getName(),
				ticket.getPreferredAt(), ticket.getStatus(), ticket.getCreatedAt());
	}
}
