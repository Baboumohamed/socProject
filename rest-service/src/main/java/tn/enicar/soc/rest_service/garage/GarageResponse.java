package tn.enicar.soc.rest_service.garage;

import java.time.OffsetDateTime;
import java.util.List;

public record GarageResponse(
		Long id,
		String name,
		String address,
		String phone,
		double latitude,
		double longitude,
		GarageStatus status,
		String businessRegNumber,
		String servicesOffered,
		String equipmentInfo,
		String workingHours,
		String reviewNotes,
		List<GarageDocumentDto> documents,
		Double averageRating,
		Long reviewCount,
		OffsetDateTime createdAt,
		OffsetDateTime updatedAt) {

	public record GarageDocumentDto(String documentId, String docType) {
	}

	public static GarageResponse from(Garage garage) {
		return from(garage, List.of(), null, 0L);
	}

	public static GarageResponse from(Garage garage, List<GarageDocument> docs, Double avgRating, long reviewCount) {
		return new GarageResponse(
				garage.getId(),
				garage.getName(),
				garage.getAddress(),
				garage.getPhone(),
				garage.getLatitude(),
				garage.getLongitude(),
				garage.getStatus(),
				garage.getBusinessRegNumber(),
				garage.getServicesOffered(),
				garage.getEquipmentInfo(),
				garage.getWorkingHours(),
				garage.getReviewNotes(),
				docs.stream().map(d -> new GarageDocumentDto(d.getDocumentId(), d.getDocType())).toList(),
				avgRating,
				reviewCount,
				garage.getCreatedAt(),
				garage.getUpdatedAt());
	}
}
