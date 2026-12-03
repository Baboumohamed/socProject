package tn.enicar.soc.rest_service.report;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InspectionFindingRepository extends JpaRepository<InspectionFinding, Long> {
	List<InspectionFinding> findAllByReport_IdOrderByIdAsc(Long reportId);
	void deleteAllByReport_Id(Long reportId);
	java.util.Optional<InspectionFinding> findFirstByPhotoDocId(String photoDocId);
}
