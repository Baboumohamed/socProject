package tn.enicar.soc.rest_service.catalog;

import java.math.BigDecimal;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class CatalogSeeder implements CommandLineRunner {

	private final InspectionPackageRepository packages;

	public CatalogSeeder(InspectionPackageRepository packages) {
		this.packages = packages;
	}

	@Override
	public void run(String... args) {
		// ponytail: fixed starter catalog until package administration is implemented.
		addIfMissing("BASIC", "Essential inspection", "Core safety, engine, tires, and visible condition checks.", "89.00", 60);
		addIfMissing("COMPREHENSIVE", "Comprehensive inspection", "Detailed mechanical, electrical, body, and roadworthiness assessment.", "149.00", 100);
	}

	private void addIfMissing(String code, String name, String description, String price, int minutes) {
		if (packages.findByCode(code).isEmpty()) {
			packages.save(new InspectionPackage(code, name, description, new BigDecimal(price), minutes));
		}
	}
}
