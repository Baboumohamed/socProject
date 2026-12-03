package tn.enicar.soc.rest_service.marketplace;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.enicar.soc.rest_service.user.UserAccount;
import tn.enicar.soc.rest_service.vehicle.Vehicle;
import tn.enicar.soc.rest_service.vehicle.VehicleImage;
import tn.enicar.soc.rest_service.vehicle.VehicleImageRepository;
import tn.enicar.soc.rest_service.vehicle.VehicleRepository;

@Service
public class MarketplaceService {

	private final CarListingRepository listings;
	private final VehicleRepository vehicles;
	private final VehicleImageRepository vehicleImages;
	private final PurchaseInquiryRepository inquiries;

	public MarketplaceService(CarListingRepository listings, VehicleRepository vehicles,
			VehicleImageRepository vehicleImages, PurchaseInquiryRepository inquiries) {
		this.listings = listings;
		this.vehicles = vehicles;
		this.vehicleImages = vehicleImages;
		this.inquiries = inquiries;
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
		CarListing saved = listings.save(
				new CarListing(vehicle, askingPrice, currency.toUpperCase(Locale.ROOT), description.trim()));
		return toResponse(saved);
	}

	@Transactional(readOnly = true)
	public List<ListingResponse> browse() {
		return mapWithPhotos(listings.findAllByStatusOrderByCreatedAtDesc(ListingStatus.AVAILABLE));
	}

	@Transactional(readOnly = true)
	public Page<ListingResponse> search(String make, String model, String location, String fuelType,
			String transmission, BigDecimal minPrice, BigDecimal maxPrice, Integer maxMileage, Pageable pageable) {
		Page<CarListing> page = listings.searchAvailable(
				normalize(make), normalize(model), normalize(location),
				normalize(fuelType), normalize(transmission), minPrice, maxPrice, maxMileage, pageable);
		Map<Long, List<String>> photos = loadPhotos(page.getContent());
		return page.map(l -> ListingResponse.from(l, photos.getOrDefault(l.getVehicle().getId(), List.of())));
	}

	@Transactional(readOnly = true)
	public ListingResponse getById(Long id, UserAccount viewer) {
		CarListing listing = listings.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
		boolean isOwner = viewer != null && listing.getSeller().getId().equals(viewer.getId());
		boolean isAdmin = viewer != null && viewer.getRole().name().equals("ADMIN");
		if (listing.getStatus() != ListingStatus.AVAILABLE && !isOwner && !isAdmin) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found");
		}
		return toResponse(listing);
	}

	@Transactional(readOnly = true)
	public List<ListingResponse> sellerListings(UserAccount seller) {
		return mapWithPhotos(listings.findAllByVehicle_Owner_IdOrderByCreatedAtDesc(seller.getId()));
	}

	@Transactional
	public ListingResponse update(UserAccount seller, Long listingId, BigDecimal askingPrice,
			String currency, String description) {
		CarListing listing = listings.findByIdAndVehicle_Owner_Id(listingId, seller.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
		if (listing.getStatus() == ListingStatus.SOLD || listing.getStatus() == ListingStatus.WITHDRAWN) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Closed listings cannot be edited");
		}
		listing.updateDetails(askingPrice, currency.toUpperCase(Locale.ROOT), description.trim());
		return toResponse(listing);
	}

	@Transactional
	public ListingResponse changeStatus(UserAccount seller, Long listingId, ListingStatus status) {
		CarListing listing = listings.findByIdAndVehicle_Owner_Id(listingId, seller.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
		if (listing.getStatus() == ListingStatus.SOLD || listing.getStatus() == ListingStatus.WITHDRAWN) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This listing is no longer active");
		}
		listing.setStatus(status);
		return toResponse(listing);
	}

	@Transactional
	public void delete(UserAccount seller, Long listingId) {
		CarListing listing = listings.findByIdAndVehicle_Owner_Id(listingId, seller.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
		if (listing.getStatus() == ListingStatus.SOLD) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Sold listings cannot be removed");
		}
		if (!inquiries.findAllByListing_Vehicle_Owner_IdOrderByCreatedAtDesc(seller.getId()).stream()
				.filter(i -> i.getListing().getId().equals(listingId)).toList().isEmpty()) {
			listing.setStatus(ListingStatus.WITHDRAWN);
			return;
		}
		listings.delete(listing);
	}

	private ListingResponse toResponse(CarListing listing) {
		List<String> docs = vehicleImages.findAllByVehicle_IdOrderByDisplayOrderAscIdAsc(listing.getVehicle().getId())
				.stream().map(VehicleImage::getDocumentId).toList();
		return ListingResponse.from(listing, docs);
	}

	private List<ListingResponse> mapWithPhotos(List<CarListing> items) {
		Map<Long, List<String>> photos = loadPhotos(items);
		return items.stream()
				.map(l -> ListingResponse.from(l, photos.getOrDefault(l.getVehicle().getId(), List.of())))
				.toList();
	}

	private Map<Long, List<String>> loadPhotos(List<CarListing> items) {
		if (items.isEmpty()) return Map.of();
		List<Long> vehicleIds = items.stream().map(l -> l.getVehicle().getId()).distinct().toList();
		return vehicleImages.findAllByVehicle_IdInOrderByDisplayOrderAscIdAsc(vehicleIds).stream()
				.collect(Collectors.groupingBy(
						img -> img.getVehicle().getId(),
						Collectors.mapping(VehicleImage::getDocumentId, Collectors.toList())));
	}

	private static String normalize(String s) {
		return (s == null || s.isBlank()) ? null : s.trim();
	}
}
