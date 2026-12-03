package tn.enicar.soc.rest_service.marketplace;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record ListingResponse(
		Long id,
		Long vehicleId,
		String title,
		String make,
		String model,
		int year,
		int mileage,
		String fuelType,
		String transmission,
		String location,
		String city,
		double latitude,
		double longitude,
		BigDecimal askingPrice,
		String currency,
		String description,
		ListingStatus status,
		OffsetDateTime createdAt,
		List<String> photoDocumentIds,
		String additionalInfo,
		boolean accidentFree,
		String mainImageUrl,
		String contactPhone,
		boolean showEmail) {

	public static ListingResponse from(CarListing listing) {
		return from(listing, List.of(), null);
	}

	public static ListingResponse from(CarListing listing, List<String> photoDocumentIds) {
		return from(listing, photoDocumentIds, null);
	}

	public static ListingResponse from(CarListing listing, List<String> photoDocumentIds, String mainImageUrl) {
		var vehicle = listing.getVehicle();
		return new ListingResponse(
				listing.getId(),
				vehicle.getId(),
				listing.resolvedTitle(),
				vehicle.getMake(),
				vehicle.getModel(),
				vehicle.getManufacturingYear(),
				vehicle.getMileage(),
				vehicle.getFuelType(),
				vehicle.getTransmission(),
				vehicle.getLocation(),
				listing.resolvedCity(),
				vehicle.getLatitude(),
				vehicle.getLongitude(),
				listing.getAskingPrice(),
				listing.getCurrency(),
				listing.getDescription(),
				listing.getStatus(),
				listing.getCreatedAt(),
				photoDocumentIds,
				vehicle.getAdditionalInfo(),
				vehicle.isAccidentFree(),
				mainImageUrl,
				listing.resolvedContactPhone(),
				listing.isShowEmail());
	}
}
