package tn.enicar.soc.rest_service.report;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportAmendmentRepository extends JpaRepository<ReportAmendment, Long> {
	List<ReportAmendment> findAllByReport_IdOrderByCreatedAtAsc(Long reportId);
}

