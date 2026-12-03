package tn.enicar.soc.rest_service.garage;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface GarageRepository extends JpaRepository<Garage, Long> {
	Optional<Garage> findByAccount_Id(Long accountId);
	List<Garage> findAllByStatus(GarageStatus status);
	Page<Garage> findAllByStatusOrderByIdDesc(GarageStatus status, Pageable pageable);
	Page<Garage> findAllByOrderByIdDesc(Pageable pageable);
	List<Garage> findAllByIdIn(Collection<Long> ids);
	long countByStatus(GarageStatus status);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select garage from Garage garage where garage.id = :id")
	Optional<Garage> findByIdForUpdate(@Param("id") Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select garage from Garage garage where garage.account.id = :accountId")
	Optional<Garage> findByAccountIdForUpdate(@Param("accountId") Long accountId);
}
