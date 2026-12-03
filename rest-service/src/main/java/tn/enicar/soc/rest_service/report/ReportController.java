package tn.enicar.soc.rest_service.report;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tn.enicar.soc.rest_service.user.UserAccount;

@RestController
@RequestMapping("/api")
public class ReportController {

	private final ReportService reports;

	public ReportController(ReportService reports) {
		this.reports = reports;
	}

	@GetMapping("/reports/categories")
	public List<CategoryDto> categories() {
		return Arrays.stream(InspectionCategory.values())
				.map(c -> new CategoryDto(c.name(), c.getLabel()))
				.toList();
	}

	@PutMapping("/bookings/{ticketId}/report")
	@PreAuthorize("hasRole('GARAGE')")
	public ReportService.ReportResponse saveDraft(@AuthenticationPrincipal UserAccount garageAccount,
			@PathVariable Long ticketId, @Valid @RequestBody SaveReportRequest request) {
		List<ReportService.FindingInput> findingInputs = request.findings().stream()
				.map(f -> new ReportService.FindingInput(f.categoryCode(), f.conditionRating(),
						f.description(), f.observations(), f.recommendations(), f.photoDocId()))
				.toList();
		return reports.saveDraft(garageAccount, ticketId, new ReportService.ReportUpsertRequest(
				request.inspectorName(), request.overallVerdict(), request.summary(),
				request.defectsSummary(), request.safetyConcerns(), request.estimatedRepairCost(),
				request.recommendations(), findingInputs));
	}

	@PostMapping("/bookings/{ticketId}/report/submit")
	@PreAuthorize("hasRole('GARAGE')")
	public ReportService.ReportResponse submit(@AuthenticationPrincipal UserAccount garageAccount,
			@PathVariable Long ticketId) {
		return reports.submit(garageAccount, ticketId);
	}

	@GetMapping("/bookings/{ticketId}/report")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER', 'GARAGE', 'ADMIN')")
	public ReportService.ReportResponse getByTicket(@AuthenticationPrincipal UserAccount caller,
			@PathVariable Long ticketId) {
		return reports.getByTicket(caller, ticketId);
	}

	@PostMapping("/bookings/{ticketId}/report/amendments")
	@PreAuthorize("hasAnyRole('GARAGE', 'ADMIN')")
	public ReportService.ReportAmendmentDto amend(@AuthenticationPrincipal UserAccount actor,
			@PathVariable Long ticketId, @Valid @RequestBody AmendReportRequest request) {
		return reports.amend(actor, ticketId,
				new ReportService.AmendmentRequest(request.reason(), request.newVerdict(), request.changesSummary()));
	}

	@GetMapping("/bookings/{ticketId}/report/pdf")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER', 'GARAGE', 'ADMIN')")
	public ResponseEntity<byte[]> downloadPdf(@AuthenticationPrincipal UserAccount caller,
			@PathVariable Long ticketId) {
		byte[] pdf = reports.generatePdf(caller, ticketId);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_PDF);
		headers.setContentDisposition(ContentDisposition.attachment()
				.filename("inspection-report-" + ticketId + ".pdf")
				.build());
		return ResponseEntity.ok().headers(headers).body(pdf);
	}

	@GetMapping("/vehicles/{vehicleId}/reports")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER', 'ADMIN')")
	public List<ReportService.ReportResponse> vehicleReports(@AuthenticationPrincipal UserAccount caller,
			@PathVariable Long vehicleId) {
		return reports.listForVehicle(caller, vehicleId);
	}

	public record CategoryDto(String code, String label) {
	}

	public record FindingRequest(
			@NotBlank @Size(max = 40) String categoryCode,
			@NotNull ConditionRating conditionRating,
			@Size(max = 1000) String description,
			@Size(max = 1000) String observations,
			@Size(max = 1000) String recommendations,
			@Size(max = 64) String photoDocId) {
	}

	public record SaveReportRequest(
			@Size(max = 120) String inspectorName,
			@NotNull OverallVerdict overallVerdict,
			@Size(max = 2000) String summary,
			@Size(max = 2000) String defectsSummary,
			@Size(max = 2000) String safetyConcerns,
			@PositiveOrZero BigDecimal estimatedRepairCost,
			@Size(max = 2000) String recommendations,
			@NotEmpty @Valid List<FindingRequest> findings) {
	}

	public record AmendReportRequest(
			@NotBlank @Size(max = 1000) String reason,
			OverallVerdict newVerdict,
			@NotBlank @Size(max = 2000) String changesSummary) {
	}
}

