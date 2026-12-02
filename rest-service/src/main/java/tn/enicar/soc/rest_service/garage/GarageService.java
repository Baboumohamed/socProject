package tn.enicar.soc.rest_service.garage;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.enicar.soc.rest_service.user.UserAccount;

@Service
public class GarageService {

	private static final double EARTH_RADIUS_KM = 6371.0088;
	private final GarageRepository garages;
	private final GarageVerificationClient verification;

	public GarageService(GarageRepository garages, GarageVerificationClient verification) {
		this.garages = garages;
		this.verification = verification;
	}

	@Transactional
	public GarageResponse apply(UserAccount account, String name, String address, String phone,
			double latitude, double longitude) {
		if (garages.findByAccount_Id(account.getId()).isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This account already has a garage application");
		}
		Garage garage = garages.save(new Garage(account, name.trim(), address.trim(),
				phone.trim(), latitude, longitude));
		verification.register(garage, GarageStatus.PENDING, "Application submitted");
		return GarageResponse.from(garage);
	}

	@Transactional(readOnly = true)
	public List<NearbyGarageResponse> nearby(double latitude, double longitude, double radiusKm) {
		// ponytail: distance-filter approved garages in memory; use a spatial index when the directory grows.
		return garages.findAllByStatus(GarageStatus.APPROVED).stream()
				.map(garage -> new NearbyGarageResponse(garage.getId(), garage.getName(), garage.getAddress(),
						garage.getPhone(), garage.getLatitude(), garage.getLongitude(),
						distanceKm(latitude, longitude, garage.getLatitude(), garage.getLongitude())))
				.filter(garage -> garage.distanceKm() <= radiusKm)
				.sorted(Comparator.comparingDouble(NearbyGarageResponse::distanceKm))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<GarageResponse> pending() {
		return garages.findAllByStatus(GarageStatus.PENDING).stream().map(GarageResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public Optional<GarageResponse> mine(UserAccount account) {
		return garages.findByAccount_Id(account.getId()).map(GarageResponse::from);
	}

	@Transactional
	public GarageResponse review(Long garageId, GarageStatus status) {
		Garage garage = garages.findById(garageId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Garage application not found"));
		if (garage.getStatus() != GarageStatus.PENDING
				|| (status != GarageStatus.APPROVED && status != GarageStatus.REJECTED)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending applications can be approved or rejected");
		}
		verification.update(garage, status, "Administrator review");
		garage.setStatus(status);
		return GarageResponse.from(garage);
	}

	private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
		double latDelta = Math.toRadians(lat2 - lat1);
		double lonDelta = Math.toRadians(lon2 - lon1);
		double a = Math.sin(latDelta / 2) * Math.sin(latDelta / 2)
				+ Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
				* Math.sin(lonDelta / 2) * Math.sin(lonDelta / 2);
		return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
	}

	public record NearbyGarageResponse(Long id, String name, String address, String phone,
			double latitude, double longitude, double distanceKm) {
	}
}
