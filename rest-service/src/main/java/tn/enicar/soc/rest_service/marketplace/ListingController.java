package tn.enicar.soc.rest_service.marketplace;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import tn.enicar.soc.rest_service.user.UserAccount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/listings")
public class ListingController {

	private final MarketplaceService marketplace;

	public ListingController(MarketplaceService marketplace) {
		this.marketplace = marketplace;
	}

	@GetMapping
	public List<ListingResponse> browse() {
		return marketplace.browse();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('SELLER')")
	public ListingResponse create(@AuthenticationPrincipal UserAccount seller,
			@Valid @RequestBody CreateListingRequest request) {
		return marketplace.create(seller, request.vehicleId(), request.askingPrice(),
				request.currency(), request.description());
	}

	@GetMapping("/mine")
	@PreAuthorize("hasRole('SELLER')")
	public List<ListingResponse> mine(@AuthenticationPrincipal UserAccount seller) {
		return marketplace.sellerListings(seller);
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("hasRole('SELLER')")
	public ListingResponse status(@AuthenticationPrincipal UserAccount seller, @PathVariable Long id,
			@Valid @RequestBody UpdateListingStatus request) {
		return marketplace.changeStatus(seller, id, request.status());
	}

	public record CreateListingRequest(
			@NotNull @Positive Long vehicleId,
			@NotNull @DecimalMin(value = "0.01") BigDecimal askingPrice,
			@NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
			@NotBlank @Size(max = 2000) String description) {
	}

	public record UpdateListingStatus(@NotNull ListingStatus status) {
	}
}
