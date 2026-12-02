package tn.enicar.soc.rest_service.garage;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GarageRepository extends JpaRepository<Garage, Long> {
	Optional<Garage> findByAccount_Id(Long accountId);
	List<Garage> findAllByStatus(GarageStatus status);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select garage from Garage garage where garage.id = :id")
	Optional<Garage> findByIdForUpdate(@Param("id") Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select garage from Garage garage where garage.account.id = :accountId")
	Optional<Garage> findByAccountIdForUpdate(@Param("accountId") Long accountId);
}
