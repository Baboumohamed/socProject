package tn.enicar.soc.rest_service.marketplace;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/listings")
public class PublicListingController {

	private final MarketplaceService marketplace;
	private final ListingImageService listingImages;

	public PublicListingController(MarketplaceService marketplace, ListingImageService listingImages) {
		this.marketplace = marketplace;
		this.listingImages = listingImages;
	}

	@GetMapping
	public Page<MarketplaceService.PublicListingSummary> search(
			@RequestParam(required = false) String make,
			@RequestParam(required = false) String model,
			@RequestParam(required = false) String city,
			@RequestParam(required = false) String fuelType,
			@RequestParam(required = false) String transmission,
			@RequestParam(required = false) BigDecimal minPrice,
			@RequestParam(required = false) BigDecimal maxPrice,
			@RequestParam(required = false) Integer maxMileage,
			@RequestParam(required = false) Boolean accidentFree,
			Pageable pageable) {
		return marketplace.searchPublic(make, model, city, fuelType, transmission,
				minPrice, maxPrice, maxMileage, accidentFree, pageable);
	}

	@GetMapping("/{id:[0-9]+}")
	public MarketplaceService.PublicListingDetail detail(@PathVariable Long id) {
		return marketplace.getPublicDetail(id);
	}

	@GetMapping("/{id:[0-9]+}/images/{imageId:[0-9]+}")
	public ResponseEntity<byte[]> image(@PathVariable Long id, @PathVariable Long imageId) {
		var content = listingImages.loadPublic(id, imageId);
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(content.mimeType()))
				.cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic())
				.body(content.bytes());
	}
}

