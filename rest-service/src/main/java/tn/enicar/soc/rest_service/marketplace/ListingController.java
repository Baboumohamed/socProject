package tn.enicar.soc.rest_service.marketplace;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tn.enicar.soc.rest_service.user.UserAccount;

@RestController
@RequestMapping("/api/listings")
public class ListingController {

	private final MarketplaceService marketplace;
	private final ListingImageService listingImages;

	public ListingController(MarketplaceService marketplace, ListingImageService listingImages) {
		this.marketplace = marketplace;
		this.listingImages = listingImages;
	}

	@GetMapping
	public List<ListingResponse> browse() {
		return marketplace.browse();
	}

	@GetMapping("/search")
	public Page<ListingResponse> search(
			@RequestParam(required = false) String make,
			@RequestParam(required = false) String model,
			@RequestParam(required = false) String location,
			@RequestParam(required = false) String fuelType,
			@RequestParam(required = false) String transmission,
			@RequestParam(required = false) BigDecimal minPrice,
			@RequestParam(required = false) BigDecimal maxPrice,
			@RequestParam(required = false) Integer maxMileage,
			Pageable pageable) {
		return marketplace.search(make, model, location, fuelType, transmission, minPrice, maxPrice, maxMileage, pageable);
	}

	@GetMapping("/{id:[0-9]+}")
	public ListingResponse getById(@PathVariable Long id, @AuthenticationPrincipal UserAccount viewer) {
		return marketplace.getById(id, viewer);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public ListingResponse create(@AuthenticationPrincipal UserAccount seller,
			@Valid @RequestBody CreateListingRequest request) {
		return marketplace.create(seller, request.vehicleId(), request.askingPrice(),
				request.currency(), request.description(), request.title(), request.city(),
				request.contactPhone(), Boolean.TRUE.equals(request.showEmail()));
	}

	@PutMapping("/{id:[0-9]+}")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public ListingResponse update(@AuthenticationPrincipal UserAccount seller,
			@PathVariable Long id, @Valid @RequestBody UpdateListingRequest request) {
		return marketplace.update(seller, id, request.askingPrice(), request.currency(),
				request.description(), request.title(), request.city(), request.contactPhone(), request.showEmail());
	}

	@GetMapping("/mine")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public List<ListingResponse> mine(@AuthenticationPrincipal UserAccount seller) {
		return marketplace.sellerListings(seller);
	}

	@PatchMapping("/{id:[0-9]+}/status")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public ListingResponse status(@AuthenticationPrincipal UserAccount seller, @PathVariable Long id,
			@Valid @RequestBody UpdateListingStatus request) {
		return marketplace.changeStatus(seller, id, request.status());
	}

	@DeleteMapping("/{id:[0-9]+}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public void delete(@AuthenticationPrincipal UserAccount seller, @PathVariable Long id) {
		marketplace.delete(seller, id);
	}

	@PostMapping(value = "/{id:[0-9]+}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public MarketplaceService.PublicImageDto uploadImage(@AuthenticationPrincipal UserAccount seller,
			@PathVariable Long id,
			@RequestParam("file") MultipartFile file,
			@RequestParam(value = "main", defaultValue = "false") boolean main) {
		ListingImage saved = listingImages.upload(seller, id, file, main);
		return new MarketplaceService.PublicImageDto(saved.getId(),
				"/api/public/listings/" + id + "/images/" + saved.getId(), saved.isMain());
	}

	@PatchMapping("/{id:[0-9]+}/images/{imageId:[0-9]+}/main")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public Map<String, String> setMainImage(@AuthenticationPrincipal UserAccount seller,
			@PathVariable Long id, @PathVariable Long imageId) {
		listingImages.setMain(seller, id, imageId);
		return Map.of("status", "UPDATED");
	}

	@DeleteMapping("/{id:[0-9]+}/images/{imageId:[0-9]+}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public void deleteImage(@AuthenticationPrincipal UserAccount seller,
			@PathVariable Long id, @PathVariable Long imageId) {
		listingImages.delete(seller, id, imageId);
	}

	public record CreateListingRequest(
			@NotNull @Positive Long vehicleId,
			@NotNull @DecimalMin(value = "0.01") BigDecimal askingPrice,
			@NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
			@NotBlank @Size(max = 2000) String description,
			@Size(max = 160) String title,
			@Size(max = 120) String city,
			@Size(max = 40) String contactPhone,
			Boolean showEmail) {
	}

	public record UpdateListingRequest(
			@NotNull @DecimalMin(value = "0.01") BigDecimal askingPrice,
			@NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
			@NotBlank @Size(max = 2000) String description,
			@Size(max = 160) String title,
			@Size(max = 120) String city,
			@Size(max = 40) String contactPhone,
			Boolean showEmail) {
	}

	public record UpdateListingStatus(@NotNull ListingStatus status) {
	}
}
