package tn.enicar.soc.rest_service.marketplace;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record ListingResponse(
		Long id,
		Long vehicleId,
		String make,
		String model,
		int year,
		int mileage,
		String fuelType,
		String transmission,
		String location,
		double latitude,
		double longitude,
		BigDecimal askingPrice,
		String currency,
		String description,
		ListingStatus status,
		OffsetDateTime createdAt,
		List<String> photoDocumentIds,
		String additionalInfo) {

	public static ListingResponse from(CarListing listing) {
		return from(listing, List.of());
	}

	public static ListingResponse from(CarListing listing, List<String> photoDocumentIds) {
		var vehicle = listing.getVehicle();
		return new ListingResponse(
				listing.getId(),
				vehicle.getId(),
				vehicle.getMake(),
				vehicle.getModel(),
				vehicle.getManufacturingYear(),
				vehicle.getMileage(),
				vehicle.getFuelType(),
				vehicle.getTransmission(),
				vehicle.getLocation(),
				vehicle.getLatitude(),
				vehicle.getLongitude(),
				listing.getAskingPrice(),
				listing.getCurrency(),
				listing.getDescription(),
				listing.getStatus(),
				listing.getCreatedAt(),
				photoDocumentIds,
				vehicle.getAdditionalInfo());
	}
}
