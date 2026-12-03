package tn.enicar.soc.rest_service.catalog;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InspectionPackageRepository extends JpaRepository<InspectionPackage, Long> {
	List<InspectionPackage> findAllByActiveTrueOrderByPriceAsc();
	List<InspectionPackage> findAllByOrderByPriceAsc();
	Optional<InspectionPackage> findByCode(String code);
}
