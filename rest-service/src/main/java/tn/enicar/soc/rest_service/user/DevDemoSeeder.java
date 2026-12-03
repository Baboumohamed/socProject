package tn.enicar.soc.rest_service.user;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import tn.enicar.soc.rest_service.garage.Garage;
import tn.enicar.soc.rest_service.garage.GarageAvailabilitySchedule;
import tn.enicar.soc.rest_service.garage.GarageAvailabilityScheduleRepository;
import tn.enicar.soc.rest_service.garage.GarageRepository;
import tn.enicar.soc.rest_service.garage.GarageStatus;
import tn.enicar.soc.rest_service.marketplace.CarListing;
import tn.enicar.soc.rest_service.marketplace.CarListingRepository;
import tn.enicar.soc.rest_service.marketplace.ListingImage;
import tn.enicar.soc.rest_service.marketplace.ListingImageRepository;
import tn.enicar.soc.rest_service.marketplace.ListingImageService;
import tn.enicar.soc.rest_service.marketplace.ListingStatus;
import tn.enicar.soc.rest_service.vehicle.Vehicle;
import tn.enicar.soc.rest_service.vehicle.VehicleRepository;

@Component
@Profile("dev")
@Order(20)
public class DevDemoSeeder implements CommandLineRunner {

	private final UserAccountRepository users;
	private final PasswordEncoder passwordEncoder;
	private final VehicleRepository vehicles;
	private final CarListingRepository listings;
	private final ListingImageRepository listingImages;
	private final ListingImageService listingImageService;
	private final GarageRepository garages;
	private final GarageAvailabilityScheduleRepository schedules;

	public DevDemoSeeder(UserAccountRepository users, PasswordEncoder passwordEncoder,
			VehicleRepository vehicles, CarListingRepository listings,
			ListingImageRepository listingImages, ListingImageService listingImageService,
			GarageRepository garages, GarageAvailabilityScheduleRepository schedules) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.vehicles = vehicles;
		this.listings = listings;
		this.listingImages = listingImages;
		this.listingImageService = listingImageService;
		this.garages = garages;
		this.schedules = schedules;
	}

	@Override
	@Transactional
	public void run(String... args) {
		UserAccount buyer = ensureUser("buyer@autoinspect.tn", "AutoInspect2026!", UserRole.BUYER,
				"Amine Ben Salah", "+216 20 111 222");
		UserAccount seller = ensureUser("seller@autoinspect.tn", "AutoInspect2026!", UserRole.SELLER,
				"Sonia Trabelsi", "+216 22 333 444");
		UserAccount garageAcc = ensureUser("garage@autoinspect.tn", "AutoInspect2026!", UserRole.GARAGE,
				"Carthage Auto Diagnostics", "+216 71 555 666");

		if (garages.findByAccount_Id(garageAcc.getId()).isEmpty()) {
			Garage g = new Garage(garageAcc, "Carthage Auto Diagnostics",
					"14 Avenue Habib Bourguiba, Tunis", "+216 71 555 666",
					36.8065, 10.1815, "TN-REG-2026-001",
					"Pre-purchase diagnostics, OBD-II, brake & chassis test",
					"Bosch KTS 590, 4-post lift, paint thickness gauge",
					"Mon-Sat 08:00-17:00");
			g.setStatus(GarageStatus.APPROVED, "Seeded dev demo garage");
			g = garages.save(g);
			for (short day = 1; day <= 6; day++) {
				schedules.save(new GarageAvailabilitySchedule(g, day,
						LocalTime.of(8, 0), LocalTime.of(17, 0), 60, true));
			}
		}

		normalizeAndSeedGarages();

		if (vehicles.findAllByOwner_IdOrderByIdDesc(buyer.getId()).isEmpty()) {
			vehicles.save(new Vehicle(buyer, "Volkswagen", "Golf 8", 2022, "215-TN-4021",
					"WVWZZZCDZNW012345", 32000, "Petrol", "Automatic", "La Marsa, Tunis",
					36.8782, 10.3247, "Buyer personal vehicle", "Silver", 1, true, null, "Garage kept"));
		}

		seedListing(seller, "234-TN-2080", "Peugeot", "208 Allure", 2023, "VR3UPHMHMNT123456",
				24000, "Petrol", "Automatic", "El Menzah, Tunis", 36.8467, 10.1728,
				"Yellow Faro", 1, true, null, "10-inch touchscreen, LED headlights, full Peugeot service log.",
				"2023 Peugeot 208 Allure — First Owner", "56000.00",
				"Clean city hatchback with low mileage and complete maintenance records.",
				true);

		seedListing(seller, "209-TN-8812", "Toyota", "Corolla Hybrid", 2021, "SB1Z93BE00E123456",
				48000, "Hybrid", "Automatic", "Lac 2, Tunis", 36.8422, 10.2678,
				"Pearl White", 1, true, null, "Full Toyota dealer service stamps, tires at 80%.",
				"2021 Toyota Corolla Hybrid — First Owner", "74500.00",
				"Well-maintained Corolla Hybrid ready for independent pre-purchase inspection.",
				true);

		seedListing(seller, "198-TN-3104", "Peugeot", "3008 GT", 2020, "VF3MCYHZJLS123456",
				64000, "Diesel", "Automatic", "Ariana, Tunis", 36.8625, 10.1956,
				"Metallic Grey", 2, false, "Minor rear bumper repaint after parking scrape in 2023; zero chassis damage.",
				"Panoramic sunroof, new timing belt.",
				"2020 Peugeot 3008 GT Panoramic", "82000.00",
				"Clean Peugeot 3008 GT, serviced on time, open to inspection at any certified garage.",
				false);

		seedListing(seller, "221-TN-5509", "Hyundai", "i20 Highline", 2022, "NLHBM51CAKZ123456",
				29000, "Petrol", "Manual", "Sousse", 35.8256, 10.6084,
				"Ocean Blue", 1, true, null, "Apple CarPlay, rear camera, spotless interior.",
				"2022 Hyundai i20 — Low Mileage", "46500.00",
				"Ideal city hatchback with low mileage and complete service booklet.",
				true);

		seedListing(seller, "187-TN-7741", "Renault", "Clio 5 Intens", 2019, "VF1RJA00563123456",
				89000, "Petrol", "Manual", "Sfax", 34.7406, 10.7603,
				"Flame Red", 2, false, "Left front fender replaced in 2022 after low-speed curb impact.",
				"Fresh clutch and brake pads.",
				"2019 Renault Clio 5 Intens", "38900.00",
				"Economical Clio 5, mechanically sound, transparent history disclosed.",
				false);

		seedListing(seller, "228-TN-9012", "Kia", "Sportage GT-Line", 2023, "U5YPH813DPL123456",
				19500, "Hybrid", "Automatic", "La Marsa, Tunis", 36.8782, 10.3247,
				"Graphite Black", 1, true, null, "Factory warranty remaining until 2028.",
				"2023 Kia Sportage GT-Line Hybrid", "129000.00",
				"Near-new SUV with full ADAS suite, ready for buyer verification.",
				true);

		for (CarListing listing : listings.findAll()) {
			if (isSmokeTestListing(listing)) {
				if (listing.getStatus() != ListingStatus.SOLD) {
					listing.setStatus(ListingStatus.SOLD);
					listings.save(listing);
				}
				continue;
			}
			syncSeedImages(listing);
		}
	}

	private void seedListing(UserAccount seller, String reg, String make, String model, int year, String vin,
			int mileage, String fuel, String transmission, String city, double lat, double lon,
			String color, int owners, boolean accidentFree, String accidentDesc, String conditionNotes,
			String title, String price, String description, boolean showEmail) {
		Vehicle v = vehicles.findAllByOwner_IdOrderByIdDesc(seller.getId()).stream()
				.filter(item -> reg.equalsIgnoreCase(item.getRegistrationNumber()))
				.findFirst()
				.orElseGet(() -> vehicles.save(new Vehicle(seller, make, model, year, reg, vin,
						mileage, fuel, transmission, city, lat, lon, conditionNotes,
						color, owners, accidentFree, accidentDesc, conditionNotes)));

		listings.findAllByVehicle_Owner_IdOrderByCreatedAtDesc(seller.getId()).stream()
				.filter(l -> l.getVehicle().getId().equals(v.getId()))
				.findFirst()
				.orElseGet(() -> listings.save(new CarListing(v, new BigDecimal(price), "TND",
						description, title, city, seller.getPhone(), showEmail)));
	}

	private void syncSeedImages(CarListing listing) {
		Vehicle v = listing.getVehicle();
		String slug = resolveSeedSlug(v);
		if (slug == null) {
			return;
		}
		if (!new ClassPathResource("seed-images/" + slug + "/1.jpg").exists()) {
			return;
		}
		String seedPrefix = "seed-" + slug + "-";
		List<ListingImage> current = listingImages.findAllByListing_IdOrderByIsMainDescDisplayOrderAscIdAsc(listing.getId());
		boolean alreadySeeded = current.size() == 3
				&& current.stream().allMatch(img -> img.getFileName() != null && img.getFileName().startsWith(seedPrefix));
		if (alreadySeeded) {
			return;
		}
		listingImageService.deleteAllForListing(listing.getId());
		for (int i = 1; i <= 3; i++) {
			ClassPathResource resource = new ClassPathResource("seed-images/" + slug + "/" + i + ".jpg");
			if (!resource.exists()) {
				continue;
			}
			try (InputStream in = resource.getInputStream()) {
				listingImageService.storeBytes(listing, seedPrefix + i + ".jpg", in.readAllBytes(), i == 1);
			} catch (IOException ex) {
				throw new IllegalStateException("Failed to load seed image " + slug + "/" + i + ".jpg", ex);
			}
		}
	}

	private static boolean isSmokeTestListing(CarListing listing) {
		String desc = listing.getDescription();
		String title = listing.getTitle();
		return (desc != null && desc.toLowerCase().contains("smoke test listing"))
				|| (title != null && title.toLowerCase().contains("smoke test listing"));
	}

	private static String resolveSeedSlug(Vehicle v) {
		if (v == null || v.getMake() == null || v.getModel() == null) {
			return null;
		}
		String m = v.getMake().trim().toLowerCase();
		String mod = v.getModel().trim().toLowerCase();
		if (m.contains("peugeot") && mod.contains("208")) {
			return "peugeot-208";
		}
		if (m.contains("peugeot") && mod.contains("3008")) {
			return "peugeot-3008";
		}
		if (m.contains("toyota") && (mod.contains("corolla hybrid")
				|| (mod.contains("corolla") && "hybrid".equalsIgnoreCase(v.getFuelType())))) {
			return "toyota-corolla-hybrid";
		}
		if (m.contains("kia") && mod.contains("sportage")) {
			return "kia-sportage";
		}
		if (m.contains("renault") && (mod.contains("clio 5") || mod.contains("clio v"))) {
			return "renault-clio-5";
		}
		if (m.contains("hyundai") && mod.contains("i20")) {
			return "hyundai-i20";
		}
		return null;
	}

	private static final Pattern TIMESTAMP_NAME = Pattern.compile(".*\\b\\d{9,}\\b.*");

	private record DemoGarageSpec(String email, String name, String address, String phone,
			double latitude, double longitude, String regNumber,
			String servicesOffered, String equipmentInfo, String workingHours) {
	}

	private static final List<DemoGarageSpec> DEMO_GARAGES = List.of(
			new DemoGarageSpec("garage-marsa@autoinspect.tn", "Marsa Auto Expertise",
					"42 Avenue Habib Bourguiba, La Marsa, Tunis", "+216 71 742 310",
					36.8782, 10.3247, "TN-REG-2026-002",
					"Hybrid & electric vehicle diagnostics, battery health check, road test",
					"Autel MaxiSys Ultra, EV high-voltage tester, digital alignment rack",
					"Mon-Sat 08:00-17:30"),
			new DemoGarageSpec("garage-ariana@autoinspect.tn", "Ennasr Diagnostic Center",
					"18 Avenue Hédi Nouira, Ennasr 2, Ariana", "+216 70 819 420",
					36.8625, 10.1650, "TN-REG-2026-003",
					"Full 13-point mechanical inspection, compression test, suspension bench",
					"Launch X431 Pro, Maha shock & brake tester, borescope camera",
					"Mon-Fri 08:00-18:00, Sat 08:30-13:30"),
			new DemoGarageSpec("garage-megrine@autoinspect.tn", "Atelier Mégrine Contrôle",
					"7 Rue de l'Industrie, Mégrine, Ben Arous", "+216 71 432 890",
					36.7689, 10.2356, "TN-REG-2026-004",
					"Chassis & bodywork thickness audit, diesel injection test, exhaust analysis",
					"Elcometer 456 paint gauge, Bosch diesel test bench, 2-post hydraulic lift",
					"Mon-Sat 07:30-16:30"),
			new DemoGarageSpec("garage-manouba@autoinspect.tn", "Manouba Auto Check",
					"25 Avenue de l'Indépendance, La Manouba", "+216 70 604 515",
					36.8080, 10.0972, "TN-REG-2026-005",
					"Pre-purchase transmission & clutch check, ABS/airbag scan, underbody inspection",
					"Snap-on Zeus scanner, digital caliper brake gauge, pit inspection line",
					"Mon-Sat 08:00-17:00"),
			new DemoGarageSpec("garage-hammamlif@autoinspect.tn", "Cap Bon Auto Contrôle",
					"91 Avenue de la République, Hammam-Lif, Ben Arous", "+216 71 291 640",
					36.7308, 10.3278, "TN-REG-2026-006",
					"Cooling & AC leak test, gearbox oil check, steering geometry audit",
					"Texa Axone Nemo, ultrasonic leak detector, Hunter 3D wheel aligner",
					"Mon-Sat 08:00-17:00"),
			new DemoGarageSpec("garage-bizerte@autoinspect.tn", "Bizerte Nord Expertise Auto",
					"12 Boulevard Hassan Nouri, Bizerte", "+216 72 438 190",
					37.2746, 9.8739, "TN-REG-2026-007",
					"Corrosion & coastal chassis audit, OBD-II scan, brake fluid test",
					"Bosch ESI[tronic], digital paint meter, brake roller tester",
					"Mon-Sat 08:00-17:00"),
			new DemoGarageSpec("garage-nabeul@autoinspect.tn", "Nabeul Médina Diagnostics",
					"33 Avenue Habib Thameur, Nabeul", "+216 72 285 730",
					36.4561, 10.7376, "TN-REG-2026-008",
					"Pre-purchase engine & turbo check, suspension diagnostic, battery test",
					"Launch PAD VII, compression tester, digital OBD-II interface",
					"Mon-Sat 08:00-17:00"),
			new DemoGarageSpec("garage-sousse@autoinspect.tn", "Sousse Sahel Auto Lab",
					"58 Boulevard Yasser Arafat, Sahloul, Sousse", "+216 73 364 920",
					35.8256, 10.5920, "TN-REG-2026-009",
					"Full electronic fault scan, paint depth mapping, drivetrain verification",
					"Autel MS909, 4-post lift, electronic suspension bench",
					"Mon-Sat 08:00-17:30"),
			new DemoGarageSpec("garage-sfax@autoinspect.tn", "Sfax Sud Contrôle Technique",
					"104 Route de Gabès Km 2, Sfax", "+216 74 452 180",
					34.7318, 10.7445, "TN-REG-2026-010",
					"High-mileage & commercial inspection, diesel common-rail check, axle audit",
					"Bosch KTS 560, smoke opacity meter, hydraulic play detector",
					"Mon-Sat 07:30-16:30"));

	private void normalizeAndSeedGarages() {
		List<Garage> all = garages.findAll().stream()
				.sorted(Comparator.comparing(Garage::getId))
				.toList();
		Set<String> usedNames = new HashSet<>();
		for (Garage existing : all) {
			if (!isSmokeOrTimestampGarage(existing.getName())) {
				usedNames.add(existing.getName().trim().toLowerCase(Locale.ROOT));
			}
		}

		int overflowCounter = 1;
		for (Garage existing : all) {
			if (!isSmokeOrTimestampGarage(existing.getName())) {
				continue;
			}
			DemoGarageSpec spec = nextUnusedGarageSpec(usedNames);
			if (spec == null) {
				String fallbackName = "Centre Auto Tunisie " + overflowCounter;
				while (usedNames.contains(fallbackName.toLowerCase(Locale.ROOT))) {
					overflowCounter++;
					fallbackName = "Centre Auto Tunisie " + overflowCounter;
				}
				spec = new DemoGarageSpec(
						existing.getAccount().getEmail(),
						fallbackName,
						"Zone Industrielle Charguia " + overflowCounter + ", Tunis",
						String.format("+216 71 80%04d", 1000 + overflowCounter),
						36.8420 + (overflowCounter * 0.004),
						10.2050 + (overflowCounter * 0.004),
						String.format("TN-REG-2026-%03d", 10 + overflowCounter),
						"Pre-purchase mechanical & electronic inspection, brake and suspension audit",
						"Multibrand OBD-II diagnostic station, 2-post lift, paint depth gauge",
						"Mon-Sat 08:00-17:00");
				overflowCounter++;
			}
			existing.updateProfile(spec.name(), spec.address(), spec.phone(),
					spec.latitude(), spec.longitude(), spec.regNumber(),
					spec.servicesOffered(), spec.equipmentInfo(), spec.workingHours());
			if ("Smoke GARAGE".equalsIgnoreCase(existing.getAccount().getFullName())) {
				existing.getAccount().updateProfile(spec.name(), spec.phone());
			}
			garages.save(existing);
			usedNames.add(spec.name().toLowerCase(Locale.ROOT));
		}

		garages.flush();
		long approvedCount = garages.countByStatus(GarageStatus.APPROVED);
		for (DemoGarageSpec spec : DEMO_GARAGES) {
			if (approvedCount >= 5) {
				break;
			}
			if (usedNames.contains(spec.name().toLowerCase(Locale.ROOT))) {
				continue;
			}
			UserAccount acc = ensureUser(spec.email(), "AutoInspect2026!", UserRole.GARAGE,
					spec.name(), spec.phone());
			if (garages.findByAccount_Id(acc.getId()).isPresent()) {
				continue;
			}
			Garage g = new Garage(acc, spec.name(), spec.address(), spec.phone(),
					spec.latitude(), spec.longitude(), spec.regNumber(),
					spec.servicesOffered(), spec.equipmentInfo(), spec.workingHours());
			g.setStatus(GarageStatus.APPROVED, "Seeded dev demo garage");
			g = garages.save(g);
			for (short day = 1; day <= 6; day++) {
				schedules.save(new GarageAvailabilitySchedule(g, day,
						LocalTime.of(8, 0), LocalTime.of(17, 0), 60, true));
			}
			usedNames.add(spec.name().toLowerCase(Locale.ROOT));
			approvedCount++;
		}
	}

	private static DemoGarageSpec nextUnusedGarageSpec(Set<String> usedNames) {
		for (DemoGarageSpec spec : DEMO_GARAGES) {
			if (!usedNames.contains(spec.name().toLowerCase(Locale.ROOT))) {
				return spec;
			}
		}
		return null;
	}

	private static boolean isSmokeOrTimestampGarage(String name) {
		if (name == null || name.isBlank()) {
			return true;
		}
		String lower = name.trim().toLowerCase(Locale.ROOT);
		return lower.contains("smoke garage") || TIMESTAMP_NAME.matcher(name).matches();
	}

	private UserAccount ensureUser(String email, String rawPassword, UserRole role, String name, String phone) {
		return users.findByEmail(email)
				.orElseGet(() -> users.save(new UserAccount(email, passwordEncoder.encode(rawPassword), role, name, phone)));
	}
}
