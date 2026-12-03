package tn.enicar.soc.rest_service.report;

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
import jakarta.persistence.Table;

@Entity
@Table(name = "inspection_findings")
public class InspectionFinding {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "report_id", nullable = false)
	private InspectionReport report;

	@Column(nullable = false, length = 40)
	private String categoryCode;

	@Column(nullable = false, length = 120)
	private String categoryLabel;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ConditionRating conditionRating;

	@Column(length = 1000)
	private String description;

	@Column(length = 1000)
	private String observations;

	@Column(length = 1000)
	private String recommendations;

	@Column(length = 64)
	private String photoDocId;

	protected InspectionFinding() {
	}

	public InspectionFinding(InspectionReport report, InspectionCategory category, ConditionRating conditionRating,
			String description, String observations, String recommendations, String photoDocId) {
		this.report = report;
		this.categoryCode = category.name();
		this.categoryLabel = category.getLabel();
		this.conditionRating = conditionRating;
		this.description = description;
		this.observations = observations;
		this.recommendations = recommendations;
		this.photoDocId = photoDocId;
	}

	public Long getId() { return id; }
	public InspectionReport getReport() { return report; }
	public String getCategoryCode() { return categoryCode; }
	public String getCategoryLabel() { return categoryLabel; }
	public ConditionRating getConditionRating() { return conditionRating; }
	public String getDescription() { return description; }
	public String getObservations() { return observations; }
	public String getRecommendations() { return recommendations; }
	public String getPhotoDocId() { return photoDocId; }
}

