package tn.enicar.soc.rest_service.garage;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.enicar.soc.rest_service.audit.AuditLogService;
import tn.enicar.soc.rest_service.booking.GarageSlotLock;
import tn.enicar.soc.rest_service.booking.GarageSlotLockRepository;
import tn.enicar.soc.rest_service.booking.InspectionTicket;
import tn.enicar.soc.rest_service.booking.InspectionTicketRepository;
import tn.enicar.soc.rest_service.booking.TicketStatus;
import tn.enicar.soc.rest_service.catalog.InspectionPackage;
import tn.enicar.soc.rest_service.catalog.InspectionPackageRepository;
import tn.enicar.soc.rest_service.review.ReviewRepository;
import tn.enicar.soc.rest_service.user.UserAccount;

@Service
public class GarageService {

	private static final double EARTH_RADIUS_KM = 6371.0088;
	private static final Set<TicketStatus> BLOCKING_STATUSES = Set.of(
			TicketStatus.CREATED, TicketStatus.PENDING_SELLER_CONFIRMATION,
			TicketStatus.PENDING_ASSIGNMENT, TicketStatus.ASSIGNED,
			TicketStatus.ACCEPTED, TicketStatus.SCHEDULED, TicketStatus.IN_PROGRESS);

	private final GarageRepository garages;
	private final GarageDocumentRepository garageDocuments;
	private final GarageAvailabilityScheduleRepository schedules;
	private final GarageAvailabilityExceptionRepository exceptions;
	private final GarageSlotLockRepository slotLocks;
	private final InspectionTicketRepository tickets;
	private final InspectionPackageRepository packages;
	private final ReviewRepository reviews;
	private final GarageVerificationClient verification;
	private final AuditLogService audit;

	public GarageService(GarageRepository garages, GarageDocumentRepository garageDocuments,
			GarageAvailabilityScheduleRepository schedules, GarageAvailabilityExceptionRepository exceptions,
			GarageSlotLockRepository slotLocks, InspectionTicketRepository tickets,
			InspectionPackageRepository packages, ReviewRepository reviews,
			GarageVerificationClient verification, AuditLogService audit) {
		this.garages = garages;
		this.garageDocuments = garageDocuments;
		this.schedules = schedules;
		this.exceptions = exceptions;
		this.slotLocks = slotLocks;
		this.tickets = tickets;
		this.packages = packages;
		this.reviews = reviews;
		this.verification = verification;
		this.audit = audit;
	}

	@Transactional
	public GarageResponse apply(UserAccount account, String name, String address, String phone,
			double latitude, double longitude, String businessRegNumber, String servicesOffered,
			String equipmentInfo, String workingHours) {
		if (garages.findByAccount_Id(account.getId()).isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This account already has a garage application");
		}
		Garage garage = garages.save(new Garage(account, name.trim(), address.trim(),
				phone.trim(), latitude, longitude,
				clean(businessRegNumber), clean(servicesOffered), clean(equipmentInfo), clean(workingHours)));
		verification.register(garage, GarageStatus.PENDING, "Application submitted");
		audit.record(account, "GARAGE_APPLIED", "Garage", garage.getId(), garage.getName());
		return enrich(garage);
	}

	@Transactional
	public GarageResponse updateProfile(UserAccount account, String name, String address, String phone,
			double latitude, double longitude, String businessRegNumber, String servicesOffered,
			String equipmentInfo, String workingHours) {
		Garage garage = garages.findByAccount_Id(account.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Garage profile not found"));
		garage.updateProfile(name.trim(), address.trim(), phone.trim(), latitude, longitude,
				clean(businessRegNumber), clean(servicesOffered), clean(equipmentInfo), clean(workingHours));
		audit.record(account, "GARAGE_UPDATED", "Garage", garage.getId(), "Updated profile");
		return enrich(garage);
	}

	@Transactional
	public GarageResponse.GarageDocumentDto addDocument(UserAccount account, String documentId, String docType) {
		Garage garage = garages.findByAccount_Id(account.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Garage profile not found"));
		String cleanDocId = documentId.trim();
		if (garageDocuments.existsByGarage_IdAndDocumentId(garage.getId(), cleanDocId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Document already attached");
		}
		GarageDocument saved = garageDocuments.save(new GarageDocument(garage, cleanDocId, docType.trim()));
		return new GarageResponse.GarageDocumentDto(saved.getDocumentId(), saved.getDocType());
	}

	@Transactional
	public void removeDocument(UserAccount account, String documentId) {
		Garage garage = garages.findByAccount_Id(account.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Garage profile not found"));
		GarageDocument doc = garageDocuments.findByGarage_IdAndDocumentId(garage.getId(), documentId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
		garageDocuments.delete(doc);
	}

	@Transactional(readOnly = true)
	public List<ScheduleSlotDto> getSchedule(UserAccount account) {
		Garage garage = garages.findByAccount_Id(account.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Garage profile not found"));
		return schedules.findAllByGarage_IdOrderByDayOfWeekAsc(garage.getId()).stream()
				.map(s -> new ScheduleSlotDto(s.getDayOfWeek(), s.getStartTime(), s.getEndTime(),
						s.getSlotDurationMinutes(), s.isActive()))
				.toList();
	}

	@Transactional
	public List<ScheduleSlotDto> replaceSchedule(UserAccount account, List<ScheduleSlotDto> items) {
		Garage garage = garages.findByAccount_Id(account.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Garage profile not found"));
		for (ScheduleSlotDto item : items) {
			if (!item.endTime().isAfter(item.startTime())) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Schedule endTime must be after startTime");
			}
			GarageAvailabilitySchedule row = schedules.findByGarage_IdAndDayOfWeek(garage.getId(), item.dayOfWeek())
					.orElse(null);
			if (row == null) {
				schedules.save(new GarageAvailabilitySchedule(garage, item.dayOfWeek(), item.startTime(),
						item.endTime(), item.slotDurationMinutes(), item.active()));
			} else {
				row.update(item.startTime(), item.endTime(), item.slotDurationMinutes(), item.active());
			}
		}
		return getSchedule(account);
	}

	@Transactional(readOnly = true)
	public List<ExceptionDto> getExceptions(UserAccount account) {
		Garage garage = garages.findByAccount_Id(account.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Garage profile not found"));
		return exceptions.findAllByGarage_IdOrderByExceptionDateAsc(garage.getId()).stream()
				.map(ExceptionDto::from)
				.toList();
	}

	@Transactional
	public ExceptionDto addException(UserAccount account, LocalDate date, boolean closed,
			LocalTime startTime, LocalTime endTime, String reason) {
		Garage garage = garages.findByAccount_Id(account.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Garage profile not found"));
		if (exceptions.findByGarage_IdAndExceptionDate(garage.getId(), date).isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "An availability exception already exists for that date");
		}
		if (!closed && (startTime == null || endTime == null || !endTime.isAfter(startTime))) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Open override requires valid start and end times");
		}
		GarageAvailabilityException saved = exceptions.save(
				new GarageAvailabilityException(garage, date, closed, startTime, endTime, clean(reason)));
		return ExceptionDto.from(saved);
	}

	@Transactional
	public void deleteException(UserAccount account, Long exceptionId) {
		Garage garage = garages.findByAccount_Id(account.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Garage profile not found"));
		GarageAvailabilityException item = exceptions.findByIdAndGarage_Id(exceptionId, garage.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Availability exception not found"));
		exceptions.delete(item);
	}

	@Transactional(readOnly = true)
	public List<AvailableSlotDto> getAvailableSlots(Long garageId, LocalDate date, Long packageId) {
		Garage garage = garages.findById(garageId)
				.filter(g -> g.getStatus() == GarageStatus.APPROVED)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Verified garage not found"));
		int durationMinutes = 60;
		if (packageId != null) {
			InspectionPackage pkg = packages.findById(packageId)
					.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection package not found"));
			durationMinutes = pkg.getEstimatedMinutes();
		}

		Optional<GarageAvailabilityException> ex = exceptions.findByGarage_IdAndExceptionDate(garageId, date);
		if (ex.isPresent() && ex.get().isClosed()) {
			return List.of();
		}

		LocalTime windowStart;
		LocalTime windowEnd;
		int stepMinutes = 60;

		if (ex.isPresent() && ex.get().getStartTime() != null && ex.get().getEndTime() != null) {
			windowStart = ex.get().getStartTime();
			windowEnd = ex.get().getEndTime();
		} else {
			List<GarageAvailabilitySchedule> allSchedules = schedules.findAllByGarage_IdOrderByDayOfWeekAsc(garageId);
			if (allSchedules.isEmpty()) {
				if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
					return List.of();
				}
				windowStart = LocalTime.of(8, 0);
				windowEnd = LocalTime.of(17, 0);
			} else {
				short dow = (short) date.getDayOfWeek().getValue();
				Optional<GarageAvailabilitySchedule> daySchedule = allSchedules.stream()
						.filter(s -> s.getDayOfWeek() == dow && s.isActive())
						.findFirst();
				if (daySchedule.isEmpty()) {
					return List.of();
				}
				windowStart = daySchedule.get().getStartTime();
				windowEnd = daySchedule.get().getEndTime();
				stepMinutes = Math.max(15, daySchedule.get().getSlotDurationMinutes());
			}
		}

		OffsetDateTime dayStart = date.atStartOfDay().atOffset(ZoneOffset.UTC);
		OffsetDateTime dayEnd = date.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC);
		Set<OffsetDateTime> lockedBuckets = slotLocks
				.findAllById_GarageIdAndId_SlotBucketBetween(garageId, dayStart, dayEnd).stream()
				.map(lock -> lock.getId().getSlotBucket())
				.collect(Collectors.toSet());
		List<InspectionTicket> activeTickets = tickets.findAllByGarage_IdAndStatusIn(garageId, BLOCKING_STATUSES);

		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		List<AvailableSlotDto> slots = new ArrayList<>();
		LocalTime cursor = windowStart;
		while (!cursor.plusMinutes(durationMinutes).isAfter(windowEnd)) {
			OffsetDateTime slotStart = date.atTime(cursor).atOffset(ZoneOffset.UTC);
			OffsetDateTime slotEnd = slotStart.plusMinutes(durationMinutes);
			boolean inFuture = slotStart.isAfter(now);
			boolean lockConflict = hasBucketOverlap(lockedBuckets, slotStart, slotEnd);
			boolean ticketConflict = activeTickets.stream().anyMatch(t -> {
				OffsetDateTime tStart = t.getPreferredAt();
				OffsetDateTime tEnd = tStart.plusMinutes(t.getInspectionPackage().getEstimatedMinutes());
				return slotStart.isBefore(tEnd) && tStart.isBefore(slotEnd);
			});
			slots.add(new AvailableSlotDto(slotStart, slotEnd, inFuture && !lockConflict && !ticketConflict));
			cursor = cursor.plusMinutes(stepMinutes);
		}
		return slots;
	}

	@Transactional(readOnly = true)
	public List<NearbyGarageResponse> nearby(double latitude, double longitude, double radiusKm) {
		List<Garage> approved = garages.findAllByStatus(GarageStatus.APPROVED);
		Map<Long, double[]> ratingMap = loadRatingSummaries(approved);
		return approved.stream()
				.map(garage -> {
					double[] stats = ratingMap.getOrDefault(garage.getId(), new double[] { 0.0, 0.0 });
					return new NearbyGarageResponse(garage.getId(), garage.getName(), garage.getAddress(),
							garage.getPhone(), garage.getLatitude(), garage.getLongitude(),
							distanceKm(latitude, longitude, garage.getLatitude(), garage.getLongitude()),
							garage.getServicesOffered(), stats[1] > 0 ? stats[0] : null, (long) stats[1]);
				})
				.filter(garage -> garage.distanceKm() <= radiusKm)
				.sorted(Comparator.comparingDouble(NearbyGarageResponse::distanceKm))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<GarageResponse> listAll(GarageStatus status) {
		List<Garage> list = status == null ? garages.findAll() : garages.findAllByStatus(status);
		return list.stream().map(this::enrich).toList();
	}

	@Transactional(readOnly = true)
	public List<GarageResponse> pending() {
		return garages.findAllByStatus(GarageStatus.PENDING).stream().map(this::enrich).toList();
	}

	@Transactional(readOnly = true)
	public Optional<GarageResponse> mine(UserAccount account) {
		return garages.findByAccount_Id(account.getId()).map(this::enrich);
	}

	@Transactional
	public GarageResponse review(UserAccount admin, Long garageId, GarageStatus status, String reviewNotes) {
		Garage garage = garages.findById(garageId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Garage application not found"));
		GarageStatus current = garage.getStatus();
		boolean validTransition = (current == GarageStatus.PENDING && (status == GarageStatus.APPROVED || status == GarageStatus.REJECTED))
				|| (current == GarageStatus.APPROVED && status == GarageStatus.SUSPENDED)
				|| (current == GarageStatus.SUSPENDED && status == GarageStatus.APPROVED);
		if (!validTransition) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Invalid garage status transition from " + current + " to " + status);
		}
		String notes = clean(reviewNotes) != null ? clean(reviewNotes) : "Administrator review";
		verification.update(garage, status, notes);
		garage.setStatus(status, notes);
		audit.record(admin, "GARAGE_" + status.name(), "Garage", garage.getId(), notes);
		return enrich(garage);
	}

	private GarageResponse enrich(Garage garage) {
		List<GarageDocument> docs = garageDocuments.findAllByGarage_IdOrderByIdAsc(garage.getId());
		List<Object[]> rows = reviews.summaryForGarage(garage.getId());
		Object[] summary = rows.isEmpty() ? null : rows.get(0);
		Double avg = summary != null && summary[0] != null ? ((Number) summary[0]).doubleValue() : null;
		long count = summary != null && summary[1] != null ? ((Number) summary[1]).longValue() : 0L;
		return GarageResponse.from(garage, docs, avg, count);
	}

	private Map<Long, double[]> loadRatingSummaries(List<Garage> list) {
		if (list.isEmpty()) return Map.of();
		List<Long> ids = list.stream().map(Garage::getId).toList();
		Map<Long, double[]> map = new HashMap<>();
		for (Object[] row : reviews.summaryForGarages(ids)) {
			Long id = ((Number) row[0]).longValue();
			double avg = row[1] != null ? ((Number) row[1]).doubleValue() : 0.0;
			double count = row[2] != null ? ((Number) row[2]).doubleValue() : 0.0;
			map.put(id, new double[] { avg, count });
		}
		return map;
	}

	private static boolean hasBucketOverlap(Set<OffsetDateTime> lockedBuckets, OffsetDateTime start, OffsetDateTime end) {
		OffsetDateTime cursor = truncateTo30Min(start);
		while (cursor.isBefore(end)) {
			if (lockedBuckets.contains(cursor)) {
				return true;
			}
			cursor = cursor.plusMinutes(30);
		}
		return false;
	}

	public static OffsetDateTime truncateTo30Min(OffsetDateTime dt) {
		OffsetDateTime utc = dt.withOffsetSameInstant(ZoneOffset.UTC);
		int minuteBucket = (utc.getMinute() / 30) * 30;
		return utc.withMinute(minuteBucket).withSecond(0).withNano(0);
	}

	private static String clean(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

	private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
		double latDelta = Math.toRadians(lat2 - lat1);
		double lonDelta = Math.toRadians(lon2 - lon1);
		double a = Math.sin(latDelta / 2) * Math.sin(latDelta / 2)
				+ Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
				* Math.sin(lonDelta / 2) * Math.sin(lonDelta / 2);
		return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
	}

	public record NearbyGarageResponse(Long id, String name, String address, String phone,
			double latitude, double longitude, double distanceKm, String servicesOffered,
			Double averageRating, Long reviewCount) {
	}

	public record ScheduleSlotDto(short dayOfWeek, LocalTime startTime, LocalTime endTime,
			int slotDurationMinutes, boolean active) {
	}

	public record ExceptionDto(Long id, LocalDate exceptionDate, boolean closed,
			LocalTime startTime, LocalTime endTime, String reason) {
		static ExceptionDto from(GarageAvailabilityException ex) {
			return new ExceptionDto(ex.getId(), ex.getExceptionDate(), ex.isClosed(),
					ex.getStartTime(), ex.getEndTime(), ex.getReason());
		}
	}

	public record AvailableSlotDto(OffsetDateTime start, OffsetDateTime end, boolean available) {
	}
}
