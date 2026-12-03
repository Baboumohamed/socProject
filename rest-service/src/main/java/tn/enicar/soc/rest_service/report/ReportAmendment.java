package tn.enicar.soc.rest_service.report;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import tn.enicar.soc.rest_service.user.UserAccount;

@Entity
@Table(name = "report_amendments")
public class ReportAmendment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "report_id", nullable = false)
	private InspectionReport report;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "amended_by_id", nullable = false)
	private UserAccount amendedBy;

	@Column(nullable = false, length = 1000)
	private String reason;

	@Column(length = 30)
	private String previousVerdict;

	@Column(length = 30)
	private String newVerdict;

	@Column(nullable = false, length = 2000)
	private String changesSummary;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	protected ReportAmendment() {
	}

	public ReportAmendment(InspectionReport report, UserAccount amendedBy, String reason,
			String previousVerdict, String newVerdict, String changesSummary) {
		this.report = report;
		this.amendedBy = amendedBy;
		this.reason = reason;
		this.previousVerdict = previousVerdict;
		this.newVerdict = newVerdict;
		this.changesSummary = changesSummary;
		this.createdAt = OffsetDateTime.now();
	}

	public Long getId() { return id; }
	public InspectionReport getReport() { return report; }
	public UserAccount getAmendedBy() { return amendedBy; }
	public String getReason() { return reason; }
	public String getPreviousVerdict() { return previousVerdict; }
	public String getNewVerdict() { return newVerdict; }
	public String getChangesSummary() { return changesSummary; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
}

