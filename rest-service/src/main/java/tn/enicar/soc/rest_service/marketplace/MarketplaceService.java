package tn.enicar.soc.rest_service.marketplace;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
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

import tn.enicar.soc.rest_service.report.InspectionReport;
import tn.enicar.soc.rest_service.report.InspectionReportRepository;
import tn.enicar.soc.rest_service.report.ReportStatus;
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
	private final ListingImageRepository listingImages;
	private final PurchaseInquiryRepository inquiries;
	private final InspectionReportRepository reports;

	public MarketplaceService(CarListingRepository listings, VehicleRepository vehicles,
			VehicleImageRepository vehicleImages, ListingImageRepository listingImages,
			PurchaseInquiryRepository inquiries, InspectionReportRepository reports) {
		this.listings = listings;
		this.vehicles = vehicles;
		this.vehicleImages = vehicleImages;
		this.listingImages = listingImages;
		this.inquiries = inquiries;
		this.reports = reports;
	}

	@Transactional
	public ListingResponse create(UserAccount seller, Long vehicleId, BigDecimal askingPrice,
			String currency, String description) {
		return create(seller, vehicleId, askingPrice, currency, description, null, null, null, false);
	}

	@Transactional
	public ListingResponse create(UserAccount seller, Long vehicleId, BigDecimal askingPrice,
			String currency, String description, String title, String city, String contactPhone, boolean showEmail) {
		Vehicle vehicle = vehicles.findById(vehicleId)
				.filter(item -> item.getOwner().getId().equals(seller.getId()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
		if (vehicle.getLatitude() == null || vehicle.getLongitude() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vehicle coordinates are required for a public listing");
		}
		if (listings.existsByVehicle_Id(vehicleId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This vehicle already has a listing");
		}
		CarListing saved = listings.save(new CarListing(vehicle, askingPrice,
				currency.toUpperCase(Locale.ROOT), description.trim(),
				clean(title), clean(city), clean(contactPhone), showEmail));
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
				normalize(fuelType), normalize(transmission), minPrice, maxPrice, maxMileage, null, pageable);
		Map<Long, List<String>> photos = loadPhotos(page.getContent());
		return page.map(l -> ListingResponse.from(l, photos.getOrDefault(l.getVehicle().getId(), List.of())));
	}

	@Transactional(readOnly = true)
	public Page<PublicListingSummary> searchPublic(String make, String model, String city, String fuelType,
			String transmission, BigDecimal minPrice, BigDecimal maxPrice, Integer maxMileage,
			Boolean accidentFree, Pageable pageable) {
		Page<CarListing> page = listings.searchAvailable(
				normalize(make), normalize(model), normalize(city),
				normalize(fuelType), normalize(transmission), minPrice, maxPrice, maxMileage, accidentFree, pageable);
		List<CarListing> items = page.getContent();
		Map<Long, List<ListingImage>> imgMap = loadListingImages(items);
		return page.map(l -> {
			List<ListingImage> imgs = imgMap.getOrDefault(l.getId(), List.of());
			String mainUrl = imgs.isEmpty() ? null : "/api/public/listings/" + l.getId() + "/images/" + imgs.get(0).getId();
			Vehicle v = l.getVehicle();
			return new PublicListingSummary(l.getId(), v.getId(), l.resolvedTitle(), v.getMake(), v.getModel(),
					v.getManufacturingYear(), v.getMileage(), v.getFuelType(), v.getTransmission(),
					l.resolvedCity(), l.getAskingPrice(), l.getCurrency(), v.isAccidentFree(),
					mainUrl, l.getStatus(), l.getCreatedAt());
		});
	}

	@Transactional(readOnly = true)
	public PublicListingDetail getPublicDetail(Long id) {
		CarListing listing = listings.findById(id)
				.filter(l -> l.getStatus() == ListingStatus.AVAILABLE || l.getStatus() == ListingStatus.RESERVED)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
		Vehicle v = listing.getVehicle();
		UserAccount seller = listing.getSeller();
		String sellerName = (seller.getFullName() != null && !seller.getFullName().isBlank())
				? seller.getFullName() : "Private Seller";
		String contactEmail = listing.isShowEmail() ? seller.getEmail() : null;

		List<PublicImageDto> images = listingImages.findAllByListing_IdOrderByIsMainDescDisplayOrderAscIdAsc(id).stream()
				.map(img -> new PublicImageDto(img.getId(),
						"/api/public/listings/" + id + "/images/" + img.getId(), img.isMain()))
				.toList();

		List<InspectionReport> submitted = reports.findAllByVehicle_IdAndStatusOrderBySubmittedAtDesc(
				v.getId(), ReportStatus.SUBMITTED);
		boolean inspected = !submitted.isEmpty();
		Long latestTicketId = inspected ? submitted.get(0).getTicket().getId() : null;

		return new PublicListingDetail(
				listing.getId(), v.getId(), listing.resolvedTitle(), listing.getDescription(),
				v.getMake(), v.getModel(), v.getManufacturingYear(), v.getMileage(),
				v.getFuelType(), v.getTransmission(), v.getColor(), v.getOwnersCount(),
				v.isAccidentFree(), v.getAccidentDescription(), v.getConditionNotes(), v.getVin(),
				listing.resolvedCity(), v.getLatitude(), v.getLongitude(),
				listing.getAskingPrice(), listing.getCurrency(), listing.getStatus(), listing.getCreatedAt(),
				sellerName, listing.resolvedContactPhone(), contactEmail, listing.isShowEmail(),
				images, inspected, latestTicketId);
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
		return update(seller, listingId, askingPrice, currency, description, null, null, null, null);
	}

	@Transactional
	public ListingResponse update(UserAccount seller, Long listingId, BigDecimal askingPrice,
			String currency, String description, String title, String city, String contactPhone, Boolean showEmail) {
		CarListing listing = listings.findByIdAndVehicle_Owner_Id(listingId, seller.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
		if (listing.getStatus() == ListingStatus.SOLD || listing.getStatus() == ListingStatus.WITHDRAWN) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Closed listings cannot be edited");
		}
		listing.updateDetails(askingPrice, currency.toUpperCase(Locale.ROOT), description.trim(),
				title != null ? clean(title) : listing.getTitle(),
				city != null ? clean(city) : listing.getCity(),
				contactPhone != null ? clean(contactPhone) : listing.getContactPhone(),
				showEmail != null ? showEmail : listing.isShowEmail());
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
		List<ListingImage> imgs = listingImages.findAllByListing_IdOrderByIsMainDescDisplayOrderAscIdAsc(listing.getId());
		String mainUrl = imgs.isEmpty() ? null : "/api/public/listings/" + listing.getId() + "/images/" + imgs.get(0).getId();
		return ListingResponse.from(listing, docs, mainUrl);
	}

	private List<ListingResponse> mapWithPhotos(List<CarListing> items) {
		Map<Long, List<String>> photos = loadPhotos(items);
		Map<Long, List<ListingImage>> lImgs = loadListingImages(items);
		return items.stream()
				.map(l -> {
					List<ListingImage> imgs = lImgs.getOrDefault(l.getId(), List.of());
					String mainUrl = imgs.isEmpty() ? null : "/api/public/listings/" + l.getId() + "/images/" + imgs.get(0).getId();
					return ListingResponse.from(l, photos.getOrDefault(l.getVehicle().getId(), List.of()), mainUrl);
				})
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

	private Map<Long, List<ListingImage>> loadListingImages(List<CarListing> items) {
		if (items.isEmpty()) return Map.of();
		List<Long> ids = items.stream().map(CarListing::getId).toList();
		return listingImages.findAllByListing_IdInOrderByIsMainDescDisplayOrderAscIdAsc(ids).stream()
				.collect(Collectors.groupingBy(img -> img.getListing().getId()));
	}

	private static String normalize(String s) {
		return (s == null || s.isBlank()) ? "" : s.trim();
	}

	private static String clean(String s) {
		return (s == null || s.isBlank()) ? null : s.trim();
	}

	public record PublicImageDto(Long id, String url, boolean main) {}

	public record PublicListingSummary(
			Long id, Long vehicleId, String title, String make, String model, int year,
			int mileage, String fuelType, String transmission, String city,
			BigDecimal askingPrice, String currency, boolean accidentFree,
			String mainImageUrl, ListingStatus status, OffsetDateTime createdAt) {}

	public record PublicListingDetail(
			Long id, Long vehicleId, String title, String description,
			String make, String model, int year, int mileage,
			String fuelType, String transmission, String color, int ownersCount,
			boolean accidentFree, String accidentDescription, String conditionNotes, String vin,
			String city, double latitude, double longitude,
			BigDecimal askingPrice, String currency, ListingStatus status, OffsetDateTime createdAt,
			String sellerName, String contactPhone, String contactEmail, boolean showEmail,
			List<PublicImageDto> images, boolean inspectedByAutoInspect, Long latestReportTicketId) {}
}
