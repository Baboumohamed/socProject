package tn.enicar.soc.rest_service.catalog;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/packages")
public class InspectionPackageController {

	private final InspectionPackageRepository packages;

	public InspectionPackageController(InspectionPackageRepository packages) {
		this.packages = packages;
	}

	@GetMapping
	public List<PackageResponse> list() {
		return packages.findAllByOrderByPriceAsc().stream()
				.map(item -> new PackageResponse(item.getId(), item.getCode(), item.getName(),
						item.getDescription(), item.getPrice(), item.getEstimatedMinutes()))
				.toList();
	}

	public record PackageResponse(Long id, String code, String name, String description,
			BigDecimal price, int estimatedMinutes) {
	}
}
