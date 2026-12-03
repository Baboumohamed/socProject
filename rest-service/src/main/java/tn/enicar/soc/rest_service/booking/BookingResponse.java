package tn.enicar.soc.rest_service.booking;

import java.time.OffsetDateTime;

import tn.enicar.soc.rest_service.vehicle.Vehicle;

public record BookingResponse(
		Long id,
		Long version,
		Long buyerId,
		Long vehicleId,
		String make,
		String model,
		Long listingId,
		String packageCode,
		String packageName,
		Long garageId,
		String garageName,
		OffsetDateTime preferredAt,
		TicketStatus status,
		boolean sellerConfirmed,
		OffsetDateTime scheduledStart,
		OffsetDateTime scheduledEnd,
		OffsetDateTime startedAt,
		OffsetDateTime completedAt,
		String cancellationReason,
		String rejectionReason,
		String mechanicName,
		OffsetDateTime createdAt) {

	public static BookingResponse from(InspectionTicket ticket) {
		return from(ticket, null);
	}

	public static BookingResponse from(InspectionTicket ticket, String mechanicName) {
		Vehicle vehicle = ticket.resolvedVehicle();
		return new BookingResponse(
				ticket.getId(),
				ticket.getVersion(),
				ticket.getBuyer().getId(),
				vehicle.getId(),
				vehicle.getMake(),
				vehicle.getModel(),
				ticket.getListing() == null ? null : ticket.getListing().getId(),
				ticket.getInspectionPackage().getCode(),
				ticket.getInspectionPackage().getName(),
				ticket.getGarage().getId(),
				ticket.getGarage().getName(),
				ticket.getPreferredAt(),
				ticket.getStatus(),
				ticket.isSellerConfirmed(),
				ticket.getScheduledStart(),
				ticket.getScheduledEnd(),
				ticket.getStartedAt(),
				ticket.getCompletedAt(),
				ticket.getCancellationReason(),
				ticket.getRejectionReason(),
				mechanicName,
				ticket.getCreatedAt());
	}
}
