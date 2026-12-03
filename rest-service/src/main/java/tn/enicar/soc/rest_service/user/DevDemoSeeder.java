package tn.enicar.soc.rest_service.user;

import java.math.BigDecimal;
import java.time.LocalTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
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
	private final GarageRepository garages;
	private final GarageAvailabilityScheduleRepository schedules;

	public DevDemoSeeder(UserAccountRepository users, PasswordEncoder passwordEncoder,
			VehicleRepository vehicles, CarListingRepository listings,
			GarageRepository garages, GarageAvailabilityScheduleRepository schedules) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.vehicles = vehicles;
		this.listings = listings;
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

		if (vehicles.findAllByOwner_IdOrderByIdDesc(buyer.getId()).isEmpty()) {
			vehicles.save(new Vehicle(buyer, "Volkswagen", "Golf 8", 2022, "215-TN-4021",
					"WVWZZZCDZNW012345", 32000, "Petrol", "Automatic", "La Marsa, Tunis",
					36.8782, 10.3247, "Buyer personal vehicle"));
		}

		if (vehicles.findAllByOwner_IdOrderByIdDesc(seller.getId()).isEmpty()) {
			Vehicle v1 = vehicles.save(new Vehicle(seller, "Toyota", "Corolla Hybrid", 2021, "209-TN-8812",
					"SB1Z93BE00E123456", 48000, "Hybrid", "Automatic", "Lac 2, Tunis",
					36.8422, 10.2678, "Full dealer service history"));
			Vehicle v2 = vehicles.save(new Vehicle(seller, "Peugeot", "3008 GT", 2020, "198-TN-3104",
					"VF3MCYHZJLS123456", 64000, "Diesel", "Automatic", "Ariana, Tunis",
					36.8625, 10.1956, "Panoramic sunroof, new tires"));

			listings.save(new CarListing(v1, new BigDecimal("74500.00"), "TND",
					"Well-maintained Corolla Hybrid ready for independent pre-purchase inspection."));
			listings.save(new CarListing(v2, new BigDecimal("82000.00"), "TND",
					"Clean Peugeot 3008 GT, single owner, open to buyer inspection at any certified garage."));
		}
	}

	private UserAccount ensureUser(String email, String rawPassword, UserRole role, String name, String phone) {
		return users.findByEmail(email)
				.orElseGet(() -> users.save(new UserAccount(email, passwordEncoder.encode(rawPassword), role, name, phone)));
	}
}

