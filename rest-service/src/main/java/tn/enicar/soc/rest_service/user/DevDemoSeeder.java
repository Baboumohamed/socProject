package tn.enicar.soc.rest_service.user;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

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
import tn.enicar.soc.rest_service.marketplace.ListingImageRepository;
import tn.enicar.soc.rest_service.marketplace.ListingImageService;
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

		if (vehicles.findAllByOwner_IdOrderByIdDesc(buyer.getId()).isEmpty()) {
			vehicles.save(new Vehicle(buyer, "Volkswagen", "Golf 8", 2022, "215-TN-4021",
					"WVWZZZCDZNW012345", 32000, "Petrol", "Automatic", "La Marsa, Tunis",
					36.8782, 10.3247, "Buyer personal vehicle", "Silver", 1, true, null, "Garage kept"));
		}

		seedListing(seller, "209-TN-8812", "Toyota", "Corolla Hybrid", 2021, "SB1Z93BE00E123456",
				48000, "Hybrid", "Automatic", "Lac 2, Tunis", 36.8422, 10.2678,
				"Pearl White", 1, true, null, "Full Toyota dealer service stamps, tires at 80%.",
				"2021 Toyota Corolla Hybrid — First Owner", "74500.00",
				"Well-maintained Corolla Hybrid ready for independent pre-purchase inspection.",
				true, 45, 92, 130);

		seedListing(seller, "198-TN-3104", "Peugeot", "3008 GT", 2020, "VF3MCYHZJLS123456",
				64000, "Diesel", "Automatic", "Ariana, Tunis", 36.8625, 10.1956,
				"Metallic Grey", 2, false, "Minor rear bumper repaint after parking scrape in 2023; zero chassis damage.",
				"Panoramic sunroof, new timing belt.",
				"2020 Peugeot 3008 GT Panoramic", "82000.00",
				"Clean Peugeot 3008 GT, serviced on time, open to inspection at any certified garage.",
				false, 80, 105, 72);

		seedListing(seller, "221-TN-5509", "Hyundai", "i20 Highline", 2022, "NLHBM51CAKZ123456",
				29000, "Petrol", "Manual", "Sousse", 35.8256, 10.6084,
				"Ocean Blue", 1, true, null, "Apple CarPlay, rear camera, spotless interior.",
				"2022 Hyundai i20 — Low Mileage", "46500.00",
				"Ideal city hatchback with low mileage and complete service booklet.",
				true, 36, 110, 165);

		seedListing(seller, "187-TN-7741", "Renault", "Clio 5 Intens", 2019, "VF1RJA00563123456",
				89000, "Petrol", "Manual", "Sfax", 34.7406, 10.7603,
				"Flame Red", 2, false, "Left front fender replaced in 2022 after low-speed curb impact.",
				"Fresh clutch and brake pads.",
				"2019 Renault Clio 5 Intens", "38900.00",
				"Economical Clio 5, mechanically sound, transparent history disclosed.",
				false, 155, 55, 58);

		seedListing(seller, "228-TN-9012", "Kia", "Sportage GT-Line", 2023, "U5YPH813DPL123456",
				19500, "Hybrid", "Automatic", "La Marsa, Tunis", 36.8782, 10.3247,
				"Graphite Black", 1, true, null, "Factory warranty remaining until 2028.",
				"2023 Kia Sportage GT-Line Hybrid", "129000.00",
				"Near-new SUV with full ADAS suite, ready for buyer verification.",
				true, 48, 56, 60);
	}

	private void seedListing(UserAccount seller, String reg, String make, String model, int year, String vin,
			int mileage, String fuel, String transmission, String city, double lat, double lon,
			String color, int owners, boolean accidentFree, String accidentDesc, String conditionNotes,
			String title, String price, String description, boolean showEmail, int r, int g, int b) {
		Vehicle v = vehicles.findAllByOwner_IdOrderByIdDesc(seller.getId()).stream()
				.filter(item -> reg.equalsIgnoreCase(item.getRegistrationNumber()))
				.findFirst()
				.orElseGet(() -> vehicles.save(new Vehicle(seller, make, model, year, reg, vin,
						mileage, fuel, transmission, city, lat, lon, conditionNotes,
						color, owners, accidentFree, accidentDesc, conditionNotes)));

		CarListing listing = listings.findAllByVehicle_Owner_IdOrderByCreatedAtDesc(seller.getId()).stream()
				.filter(l -> l.getVehicle().getId().equals(v.getId()))
				.findFirst()
				.orElseGet(() -> listings.save(new CarListing(v, new BigDecimal(price), "TND",
						description, title, city, seller.getPhone(), showEmail)));

		var existingImgs = listingImages.findAllByListing_IdOrderByIsMainDescDisplayOrderAscIdAsc(listing.getId());
		if (existingImgs.isEmpty()) {
			listingImageService.storeBytes(listing, "front.png", createPng(180, 110, r, g, b), true);
			listingImageService.storeBytes(listing, "side.png", createPng(180, 110, Math.min(255, r + 35), Math.min(255, g + 35), Math.min(255, b + 35)), false);
			listingImageService.storeBytes(listing, "interior.png", createPng(180, 110, Math.max(20, r - 25), Math.max(20, g - 25), Math.max(20, b - 25)), false);
		} else {
			for (int i = 0; i < existingImgs.size(); i++) {
				int delta = i == 0 ? 0 : (i == 1 ? 35 : -25);
				listingImageService.ensureBytesOnDisk(existingImgs.get(i),
						createPng(180, 110, Math.max(20, Math.min(255, r + delta)),
								Math.max(20, Math.min(255, g + delta)),
								Math.max(20, Math.min(255, b + delta))));
			}
		}
	}

	private UserAccount ensureUser(String email, String rawPassword, UserRole role, String name, String phone) {
		return users.findByEmail(email)
				.orElseGet(() -> users.save(new UserAccount(email, passwordEncoder.encode(rawPassword), role, name, phone)));
	}

	private static byte[] createPng(int w, int h, int r, int g, int b) {
		try {
			ByteArrayOutputStream raw = new ByteArrayOutputStream();
			for (int y = 0; y < h; y++) {
				raw.write(0); // filter type 0
				for (int x = 0; x < w; x++) {
					boolean stripe = (x + y) % 24 < 6;
					raw.write(stripe ? Math.min(255, r + 25) : r);
					raw.write(stripe ? Math.min(255, g + 25) : g);
					raw.write(stripe ? Math.min(255, b + 25) : b);
				}
			}
			ByteArrayOutputStream compressed = new ByteArrayOutputStream();
			try (DeflaterOutputStream def = new DeflaterOutputStream(compressed)) {
				def.write(raw.toByteArray());
			}
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			out.write(new byte[] { (byte) 137, 80, 78, 71, 13, 10, 26, 10 });
			ByteArrayOutputStream ihdr = new ByteArrayOutputStream();
			DataOutputStream dos = new DataOutputStream(ihdr);
			dos.writeInt(w);
			dos.writeInt(h);
			dos.writeByte(8);
			dos.writeByte(2); // RGB
			dos.writeByte(0);
			dos.writeByte(0);
			dos.writeByte(0);
			writeChunk(out, "IHDR", ihdr.toByteArray());
			writeChunk(out, "IDAT", compressed.toByteArray());
			writeChunk(out, "IEND", new byte[0]);
			return out.toByteArray();
		} catch (Exception ex) {
			throw new IllegalStateException("PNG generation failed", ex);
		}
	}

	private static void writeChunk(ByteArrayOutputStream out, String type, byte[] data) throws Exception {
		DataOutputStream dos = new DataOutputStream(out);
		dos.writeInt(data.length);
		byte[] typeBytes = type.getBytes("US-ASCII");
		dos.write(typeBytes);
		dos.write(data);
		CRC32 crc = new CRC32();
		crc.update(typeBytes);
		crc.update(data);
		dos.writeInt((int) crc.getValue());
	}
}
