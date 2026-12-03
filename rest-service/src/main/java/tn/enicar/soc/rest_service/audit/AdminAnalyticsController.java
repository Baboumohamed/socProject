package tn.enicar.soc.rest_service.audit;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tn.enicar.soc.rest_service.booking.InspectionTicketRepository;
import tn.enicar.soc.rest_service.booking.TicketStatus;
import tn.enicar.soc.rest_service.garage.GarageRepository;
import tn.enicar.soc.rest_service.garage.GarageStatus;
import tn.enicar.soc.rest_service.marketplace.CarListingRepository;
import tn.enicar.soc.rest_service.marketplace.ListingStatus;
import tn.enicar.soc.rest_service.report.InspectionReportRepository;
import tn.enicar.soc.rest_service.report.OverallVerdict;
import tn.enicar.soc.rest_service.report.ReportStatus;
import tn.enicar.soc.rest_service.review.ReviewRepository;
import tn.enicar.soc.rest_service.user.UserAccountRepository;
import tn.enicar.soc.rest_service.user.UserRole;
import tn.enicar.soc.rest_service.vehicle.VehicleRepository;

@RestController
@RequestMapping("/api/admin/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAnalyticsController {

	private final UserAccountRepository users;
	private final GarageRepository garages;
	private final VehicleRepository vehicles;
	private final CarListingRepository listings;
	private final InspectionTicketRepository tickets;
	private final InspectionReportRepository reports;
	private final ReviewRepository reviews;

	public AdminAnalyticsController(UserAccountRepository users, GarageRepository garages,
			VehicleRepository vehicles, CarListingRepository listings,
			InspectionTicketRepository tickets, InspectionReportRepository reports,
			ReviewRepository reviews) {
		this.users = users;
		this.garages = garages;
		this.vehicles = vehicles;
		this.listings = listings;
		this.tickets = tickets;
		this.reports = reports;
		this.reviews = reviews;
	}

	@GetMapping
	@Transactional(readOnly = true)
	public AnalyticsResponse overview() {
		Map<String, Long> usersByRole = new LinkedHashMap<>();
		for (UserRole role : UserRole.values()) {
			usersByRole.put(role.name(), users.countByRole(role));
		}

		Map<String, Long> garagesByStatus = new java.util.LinkedHashMap<>();
		for (GarageStatus s : GarageStatus.values()) {
			garagesByStatus.put(s.name(), garages.countByStatus(s));
		}

		Map<String, Long> listingsByStatus = new java.util.LinkedHashMap<>();
		for (ListingStatus s : ListingStatus.values()) {
			listingsByStatus.put(s.name(), listings.countByStatus(s));
		}

		Map<String, Long> bookingsByStatus = new java.util.LinkedHashMap<>();
		for (TicketStatus s : TicketStatus.values()) {
			bookingsByStatus.put(s.name(), tickets.countByStatus(s));
		}

		Map<String, Long> reportsByVerdict = new java.util.LinkedHashMap<>();
		for (OverallVerdict v : OverallVerdict.values()) {
			reportsByVerdict.put(v.name(), reports.countByStatusAndOverallVerdict(ReportStatus.SUBMITTED, v));
		}

		Double avgRating = reviews.averageRatingAll();
		return new AnalyticsResponse(
				users.count(),
				usersByRole,
				garages.count(),
				garagesByStatus,
				vehicles.count(),
				listings.count(),
				listingsByStatus,
				tickets.count(),
				bookingsByStatus,
				reports.countByStatus(ReportStatus.SUBMITTED),
				reportsByVerdict,
				reviews.count(),
				avgRating == null ? 0.0 : Math.round(avgRating * 100.0) / 100.0);
	}

	public record AnalyticsResponse(
			long totalUsers,
			Map<String, Long> usersByRole,
			long totalGarages,
			Map<String, Long> garagesByStatus,
			long totalVehicles,
			long totalListings,
			Map<String, Long> listingsByStatus,
			long totalBookings,
			Map<String, Long> bookingsByStatus,
			long submittedReports,
			Map<String, Long> reportsByVerdict,
			long totalReviews,
			double averageRating) {
	}
}
