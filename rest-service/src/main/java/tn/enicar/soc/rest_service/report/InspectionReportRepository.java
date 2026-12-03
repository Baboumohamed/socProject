package tn.enicar.soc.rest_service.report;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InspectionReportRepository extends JpaRepository<InspectionReport, Long> {
	Optional<InspectionReport> findByTicket_Id(Long ticketId);
	List<InspectionReport> findAllByTicket_IdIn(Collection<Long> ticketIds);
	List<InspectionReport> findAllByVehicle_IdAndStatusOrderBySubmittedAtDesc(Long vehicleId, ReportStatus status);
	long countByStatus(ReportStatus status);
	long countByStatusAndOverallVerdict(ReportStatus status, OverallVerdict verdict);
	Optional<InspectionReport> findFirstByPdfDocumentId(String pdfDocumentId);
}
