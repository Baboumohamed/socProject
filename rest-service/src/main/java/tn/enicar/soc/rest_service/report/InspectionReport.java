package tn.enicar.soc.rest_service.report;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import tn.enicar.soc.rest_service.booking.InspectionTicket;
import tn.enicar.soc.rest_service.garage.Garage;
import tn.enicar.soc.rest_service.vehicle.Vehicle;

@Entity
@Table(name = "inspection_reports")
public class InspectionReport {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ticket_id", nullable = false, unique = true)
	private InspectionTicket ticket;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "garage_id", nullable = false)
	private Garage garage;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "vehicle_id", nullable = false)
	private Vehicle vehicle;

	@Column(length = 120)
	private String inspectorName;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private OverallVerdict overallVerdict;

	@Column(length = 2000)
	private String summary;

	@Column(length = 2000)
	private String defectsSummary;

	@Column(length = 2000)
	private String safetyConcerns;

	@Column(precision = 12, scale = 2)
	private BigDecimal estimatedRepairCost;

	@Column(length = 2000)
	private String recommendations;

	@Column(length = 64)
	private String pdfDocumentId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ReportStatus status = ReportStatus.DRAFT;

	private OffsetDateTime submittedAt;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	@Column(nullable = false)
	private OffsetDateTime updatedAt = OffsetDateTime.now();

	protected InspectionReport() {
	}

	public InspectionReport(InspectionTicket ticket, Garage garage, Vehicle vehicle, String inspectorName,
			OverallVerdict overallVerdict, String summary, String defectsSummary, String safetyConcerns,
			BigDecimal estimatedRepairCost, String recommendations) {
		this.ticket = ticket;
		this.garage = garage;
		this.vehicle = vehicle;
		this.inspectorName = inspectorName;
		this.overallVerdict = overallVerdict;
		this.summary = summary;
		this.defectsSummary = defectsSummary;
		this.safetyConcerns = safetyConcerns;
		this.estimatedRepairCost = estimatedRepairCost;
		this.recommendations = recommendations;
		this.status = ReportStatus.DRAFT;
		OffsetDateTime now = OffsetDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	public void updateDraft(String inspectorName, OverallVerdict overallVerdict, String summary,
			String defectsSummary, String safetyConcerns, BigDecimal estimatedRepairCost, String recommendations) {
		if (this.status == ReportStatus.SUBMITTED) {
			throw new IllegalStateException("Submitted reports are immutable; use amendments instead");
		}
		this.inspectorName = inspectorName;
		this.overallVerdict = overallVerdict;
		this.summary = summary;
		this.defectsSummary = defectsSummary;
		this.safetyConcerns = safetyConcerns;
		this.estimatedRepairCost = estimatedRepairCost;
		this.recommendations = recommendations;
		this.updatedAt = OffsetDateTime.now();
	}

	public void submit() {
		if (this.status == ReportStatus.SUBMITTED) {
			throw new IllegalStateException("Report is already submitted");
		}
		this.status = ReportStatus.SUBMITTED;
		OffsetDateTime now = OffsetDateTime.now();
		this.submittedAt = now;
		this.updatedAt = now;
	}

	public void applyAmendmentVerdict(OverallVerdict newVerdict) {
		if (newVerdict != null) {
			this.overallVerdict = newVerdict;
			this.updatedAt = OffsetDateTime.now();
		}
	}

	public void setPdfDocumentId(String pdfDocumentId) {
		this.pdfDocumentId = pdfDocumentId;
		this.updatedAt = OffsetDateTime.now();
	}

	public Long getId() { return id; }
	public InspectionTicket getTicket() { return ticket; }
	public Garage getGarage() { return garage; }
	public Vehicle getVehicle() { return vehicle; }
	public String getInspectorName() { return inspectorName; }
	public OverallVerdict getOverallVerdict() { return overallVerdict; }
	public String getSummary() { return summary; }
	public String getDefectsSummary() { return defectsSummary; }
	public String getSafetyConcerns() { return safetyConcerns; }
	public BigDecimal getEstimatedRepairCost() { return estimatedRepairCost; }
	public String getRecommendations() { return recommendations; }
	public String getPdfDocumentId() { return pdfDocumentId; }
	public ReportStatus getStatus() { return status; }
	public OffsetDateTime getSubmittedAt() { return submittedAt; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
	public OffsetDateTime getUpdatedAt() { return updatedAt; }
}

