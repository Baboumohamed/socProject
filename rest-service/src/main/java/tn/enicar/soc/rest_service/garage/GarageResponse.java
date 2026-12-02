package tn.enicar.soc.rest_service.garage;

public record GarageResponse(Long id, String name, String address, String phone,
		double latitude, double longitude, GarageStatus status) {
	static GarageResponse from(Garage garage) {
		return new GarageResponse(garage.getId(), garage.getName(), garage.getAddress(), garage.getPhone(),
				garage.getLatitude(), garage.getLongitude(), garage.getStatus());
	}
}
