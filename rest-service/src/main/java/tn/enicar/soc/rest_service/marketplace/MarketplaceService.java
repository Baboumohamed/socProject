package tn.enicar.soc.rest_service.marketplace;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.enicar.soc.rest_service.user.UserAccount;
import tn.enicar.soc.rest_service.vehicle.Vehicle;
import tn.enicar.soc.rest_service.vehicle.VehicleRepository;

@Service
public class MarketplaceService {

	private final CarListingRepository listings;
	private final VehicleRepository vehicles;

	public MarketplaceService(CarListingRepository listings, VehicleRepository vehicles) {
		this.listings = listings;
		this.vehicles = vehicles;
	}

	@Transactional
	public ListingResponse create(UserAccount seller, Long vehicleId, BigDecimal askingPrice,
			String currency, String description) {
		Vehicle vehicle = vehicles.findById(vehicleId)
				.filter(item -> item.getOwner().getId().equals(seller.getId()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
		if (vehicle.getLatitude() == null || vehicle.getLongitude() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vehicle coordinates are required for a public listing");
		}
		if (listings.existsByVehicle_Id(vehicleId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This vehicle already has a listing");
		}
		return ListingResponse.from(listings.save(
				new CarListing(vehicle, askingPrice, currency.toUpperCase(Locale.ROOT), description.trim())));
	}

	@Transactional(readOnly = true)
	public List<ListingResponse> browse() {
		return listings.findAllByStatusOrderByCreatedAtDesc(ListingStatus.AVAILABLE).stream()
				.map(ListingResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<ListingResponse> sellerListings(UserAccount seller) {
		return listings.findAllByVehicle_Owner_IdOrderByCreatedAtDesc(seller.getId()).stream()
				.map(ListingResponse::from)
				.toList();
	}

	@Transactional
	public ListingResponse changeStatus(UserAccount seller, Long listingId, ListingStatus status) {
		CarListing listing = listings.findByIdAndVehicle_Owner_Id(listingId, seller.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
		if (listing.getStatus() == ListingStatus.SOLD || listing.getStatus() == ListingStatus.WITHDRAWN) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This listing is no longer active");
		}
		listing.setStatus(status);
		return ListingResponse.from(listing);
	}
}
