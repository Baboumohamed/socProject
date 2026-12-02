package tn.enicar.soc.rest_service.marketplace;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ListingResponse(Long id, Long vehicleId, String make, String model, int year,
		int mileage, String fuelType, String transmission, String location,
		double latitude, double longitude, BigDecimal askingPrice, String currency,
		String description, ListingStatus status, OffsetDateTime createdAt) {
	static ListingResponse from(CarListing listing) {
		var vehicle = listing.getVehicle();
		return new ListingResponse(listing.getId(), vehicle.getId(), vehicle.getMake(), vehicle.getModel(),
				vehicle.getManufacturingYear(), vehicle.getMileage(), vehicle.getFuelType(),
				vehicle.getTransmission(), vehicle.getLocation(), vehicle.getLatitude(), vehicle.getLongitude(),
				listing.getAskingPrice(), listing.getCurrency(), listing.getDescription(),
				listing.getStatus(), listing.getCreatedAt());
	}
}
